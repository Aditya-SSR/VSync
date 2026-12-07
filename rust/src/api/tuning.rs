//! Runtime knobs and a small flight recorder for the scraper.
//!
//! The app sets the knobs (`configure`) from its Technical settings; every new
//! client reads them when it is built, and the request helpers read them on each
//! call. Nothing here ever holds credentials, cookies, page bodies or call
//! arguments: the recorder keeps only the *name* of a bridge method, how long it
//! took, how many bytes came back and the error *type*.

use std::collections::VecDeque;
use std::sync::atomic::{AtomicBool, AtomicU32, AtomicU64, Ordering::Relaxed};
use std::sync::Mutex;
use std::time::{Duration, SystemTime, UNIX_EPOCH};

use serde_json::{json, Value};

use crate::api::vtop::vtop_errors::VtopError;

static REQUEST_TIMEOUT_S: AtomicU32 = AtomicU32::new(45);
static CONNECT_TIMEOUT_S: AtomicU32 = AtomicU32::new(15);
static READ_RETRIES: AtomicU32 = AtomicU32::new(1);
static PARALLEL: AtomicBool = AtomicBool::new(true);

/// Debug builds only: where `capture` drops page bodies (never set in a release build).
static CAPTURE_DIR: Mutex<Option<String>> = Mutex::new(None);

static HTTP_REQUESTS: AtomicU64 = AtomicU64::new(0);
static HTTP_RETRIES: AtomicU64 = AtomicU64::new(0);
static CALLS: AtomicU64 = AtomicU64::new(0);
static CALL_FAILURES: AtomicU64 = AtomicU64::new(0);
static BYTES_IN: AtomicU64 = AtomicU64::new(0);

const RING: usize = 80;

struct Entry {
    at_ms: u64,
    method: String,
    took_ms: u64,
    bytes: usize,
    /// `None` on success, else the error type name.
    error: Option<String>,
}

static LOG: Mutex<VecDeque<Entry>> = Mutex::new(VecDeque::new());

fn now_ms() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

pub fn request_timeout() -> Duration {
    Duration::from_secs(REQUEST_TIMEOUT_S.load(Relaxed) as u64)
}

pub fn connect_timeout() -> Duration {
    Duration::from_secs(CONNECT_TIMEOUT_S.load(Relaxed) as u64)
}

/// How many extra tries a *read* gets after a transient failure.
pub fn read_retries() -> u32 {
    READ_RETRIES.load(Relaxed)
}

/// Whether `all_data` may run its independent page loads at the same time.
pub fn parallel_fetches() -> bool {
    PARALLEL.load(Relaxed)
}

/// Applies a JSON object of settings. Unknown keys are ignored and every value
/// is clamped, so a bad value from the app can never produce a dead client.
///
/// Keys: `requestTimeoutSecs` (10..=120), `connectTimeoutSecs` (5..=60),
/// `readRetries` (0..=3), `parallelFetches` (bool).
pub fn configure(json: &str) -> Result<(), String> {
    let v: Value = serde_json::from_str(json).map_err(|e| e.to_string())?;
    let num = |k: &str| v.get(k).and_then(Value::as_u64);
    if let Some(n) = num("requestTimeoutSecs") {
        REQUEST_TIMEOUT_S.store(n.clamp(10, 120) as u32, Relaxed);
    }
    if let Some(n) = num("connectTimeoutSecs") {
        CONNECT_TIMEOUT_S.store(n.clamp(5, 60) as u32, Relaxed);
    }
    if let Some(n) = num("readRetries") {
        READ_RETRIES.store(n.clamp(0, 3) as u32, Relaxed);
    }
    if let Some(b) = v.get("parallelFetches").and_then(Value::as_bool) {
        PARALLEL.store(b, Relaxed);
    }
    // Only a debug build of the app ever sends this key: it is how page layouts get checked against the parsers.
    if let Some(d) = v.get("captureDir").and_then(Value::as_str) {
        if let Ok(mut g) = CAPTURE_DIR.lock() {
            *g = if d.is_empty() { None } else { Some(d.to_string()) };
        }
    }
    Ok(())
}

/// True only while the debug capture folder is set (a debug build of the app).
pub fn capture_enabled() -> bool {
    CAPTURE_DIR.lock().map(|g| g.is_some()).unwrap_or(false)
}

/// Saves a read-only page body as `<dir>/<name>.html` when the debug capture folder is set; otherwise does nothing.
pub fn capture(name: &str, body: &str) {
    let dir = match CAPTURE_DIR.lock() { Ok(g) => g.clone(), Err(_) => None };
    if let Some(d) = dir {
        let safe: String = name.chars().filter(|c| c.is_ascii_alphanumeric() || *c == '_' || *c == '-').collect();
        let _ = std::fs::create_dir_all(&d);
        let _ = std::fs::write(std::path::Path::new(&d).join(format!("{safe}.html")), body);
    }
}

/// Whether a failure is worth another try: the request probably never reached
/// VTOP, or VTOP's front door hiccuped. Never true for a TLS or auth problem.
pub fn is_transient(e: &VtopError) -> bool {
    matches!(
        e,
        VtopError::NetworkError | VtopError::TimeoutError | VtopError::DnsError
    )
}

/// A gateway hiccup rather than an answer.
pub fn is_gateway_status(code: u16) -> bool {
    matches!(code, 502 | 503 | 504)
}

pub fn note_request() {
    HTTP_REQUESTS.fetch_add(1, Relaxed);
}

/// Sleeps before retry number `attempt` (1-based): 350 ms, 700 ms, ... plus a
/// little jitter so several callers do not retry in lock step.
pub async fn backoff(attempt: u32) {
    HTTP_RETRIES.fetch_add(1, Relaxed);
    let jitter = (SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.subsec_nanos())
        .unwrap_or(0)
        % 150) as u64;
    tokio::time::sleep(Duration::from_millis(350 * attempt as u64 + jitter)).await;
}

/// Records one finished bridge call.
pub fn record_call(method: &str, took: Duration, bytes: usize, error: Option<&str>) {
    CALLS.fetch_add(1, Relaxed);
    BYTES_IN.fetch_add(bytes as u64, Relaxed);
    if error.is_some() {
        CALL_FAILURES.fetch_add(1, Relaxed);
    }
    let mut log = LOG.lock().unwrap_or_else(|e| e.into_inner());
    if log.len() >= RING {
        log.pop_front();
    }
    log.push_back(Entry {
        at_ms: now_ms(),
        method: method.to_string(),
        took_ms: took.as_millis() as u64,
        bytes,
        error: error.map(str::to_string),
    });
}

/// The knobs, the counters and the most recent calls (newest last).
pub fn diagnostics_json() -> String {
    let log = LOG.lock().unwrap_or_else(|e| e.into_inner());
    let recent: Vec<Value> = log
        .iter()
        .map(|e| {
            json!({
                "at": e.at_ms, "method": e.method, "ms": e.took_ms,
                "bytes": e.bytes, "error": e.error,
            })
        })
        .collect();
    json!({
        "engine": env!("CARGO_PKG_VERSION"),
        "settings": {
            "requestTimeoutSecs": REQUEST_TIMEOUT_S.load(Relaxed),
            "connectTimeoutSecs": CONNECT_TIMEOUT_S.load(Relaxed),
            "readRetries": READ_RETRIES.load(Relaxed),
            "parallelFetches": PARALLEL.load(Relaxed),
        },
        "totals": {
            "calls": CALLS.load(Relaxed),
            "failures": CALL_FAILURES.load(Relaxed),
            "httpRequests": HTTP_REQUESTS.load(Relaxed),
            "httpRetries": HTTP_RETRIES.load(Relaxed),
            "bytesIn": BYTES_IN.load(Relaxed),
        },
        "recent": recent,
    })
    .to_string()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn values_are_clamped() {
        configure(r#"{"requestTimeoutSecs":1,"connectTimeoutSecs":999,"readRetries":50}"#).unwrap();
        assert_eq!(request_timeout(), Duration::from_secs(10));
        assert_eq!(connect_timeout(), Duration::from_secs(60));
        assert_eq!(read_retries(), 3);
        configure(r#"{"requestTimeoutSecs":45,"connectTimeoutSecs":15,"readRetries":1}"#).unwrap();
    }

    #[test]
    fn bad_json_is_an_error_not_a_panic() {
        assert!(configure("not json").is_err());
    }

    #[test]
    fn only_connection_level_failures_are_transient() {
        assert!(is_transient(&VtopError::NetworkError));
        assert!(is_transient(&VtopError::TimeoutError));
        assert!(!is_transient(&VtopError::SslError));
        assert!(!is_transient(&VtopError::SessionExpired));
        assert!(!is_transient(&VtopError::InvalidCredentials));
        assert!(is_gateway_status(503));
        assert!(!is_gateway_status(404));
    }

    #[test]
    fn the_recorder_keeps_names_only_and_is_bounded() {
        for i in 0..200 {
            record_call("attendance", Duration::from_millis(i), 10, None);
        }
        let v: Value = serde_json::from_str(&diagnostics_json()).unwrap();
        assert_eq!(v["recent"].as_array().unwrap().len(), RING);
    }
}
