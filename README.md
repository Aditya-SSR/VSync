<div align="center">
  <h3>V-Sync</h3>
  <p>A VTOP companion for VITAP students.</p>
  <p><b>Native Android: Kotlin + Jetpack Compose, with a Rust scraper.</b></p>
</div>

---

> **VSync 2.0 is the current version, and it is native Kotlin.** It replaces the old Flutter app, which is
> archived at [Aditya-SSR/V-Sync](https://github.com/Aditya-SSR/V-Sync) and no longer supported.

## What it does

VTOP is a portal built for desktop browsers. V-Sync puts the parts students
actually check every day on their phone, in an app that opens instantly and
works from a cache.

- **Four tabs** — For You, Timetable, Academics, Account
- **Offline-first** — your timetable, attendance and calendar are saved on the
  phone, so they paint immediately and only reach for VTOP when the answer may
  have changed
- **No web view** for anything VTOP exposes as data
- **Automatic OTP** — VSync can read the login code VTOP emails you and enter it for you

## Features

### For You

Today at a glance: a swipeable card for each of today's classes (the one on now
shows how far into it you are), your overall attendance, how many classes are
done, the mess menu for the day, and your own countdowns.

### Attendance

Percentage per course, with the arithmetic that actually matters: how many
classes you can skip, or how many you must attend to stay above 75%.

Each course opens to a day-wise calendar — attended days ringed green, missed
ones red — and a count of how many classes are left before the next FAT,
computed from the academic calendar and your timetable. A skip planner works out
what a trip would cost you.

### Timetable

Your weekly classes, per day, with today's highlighted. Open a class to see its
venue, faculty and the attendance for that course, coloured green, orange or red.

### Academic calendar

VTOP's semester calendar as a month grid: closures, exams, no-instructional
days and your own countdowns, each colour-coded.

### Academics

Marks, grades, exam schedule, faculty info, biometric log, payments, capstone
attendance, outing submissions and history, digital assignment uploads, a GPA
planner and a CGPA improver, and a web view for anything else.

### Mess menu

Add your hostel's monthly `.xlsx` menu and see Breakfast, Lunch, Snacks and
Dinner for any day, with the usual timings.

### Automatic OTP

VTOP emails a code when you sign in from a network it doesn't know, and the code
is no longer just six digits: it can be any mix of letters, digits and symbols.
Turn on Automatic OTP and VSync reads that email from your own Gmail, on the
phone, and fills the code in. It uses a Google app password you create, only
reads mail from `noreply.sdc@vitap.ac.in`, and only while a code is awaited. The
address and app password are encrypted on the phone and are never sent anywhere.
If anything goes wrong you can always type the code yourself.

### Account

Profiles (more than one account), credential management, and appearance: Auto
(Rose in light mode, Cobalt in dark mode), Mono and seven colour themes, light,
dark or system, pure black for OLED, text size and alternate app icons. Toggles
choose which cards appear on each tab.

## Built with

Kotlin and Jetpack Compose (Material 3 Expressive), with a Rust scraper
([`rust/`](rust/), `lib_vtop`) reached through a thin JNI layer. The scraper owns
one authenticated VTOP session and returns typed JSON; the app never parses HTML.

- Language and UI — Kotlin, Jetpack Compose, Material 3 Expressive
- Scraper — Rust, over JNI
- Data — kotlinx.serialization, saved on the device
- Design — Instrument Sans for text, Inter for small details

## Layout

```
app/          Android app (Kotlin, Compose). Package com.minimallabs.vsync
  src/main/kotlin/com/minimallabs/vsync/
    bridge/   Native.kt: the JNI calls into Rust, VtopClient, VtopError
    core/     App state, VTOP session (single-flight login, OTP), storage, errors, files, notifications
    data/     Models (match the Rust JSON) and on-device storage
    feature/  One folder per screen group (auth, timetable, academics, calendar, mess, skip, gpa, outing, ...)
    ui/       Theme, shared widgets, pickers
  src/test/   JVM unit tests (skip planner, session/OTP, parsing helpers, demo dataset)
rust/         lib_vtop: the VTOP scraper (HTTP + HTML parsers). Plain Rust, no app framework.
rust-bridge/  vsync_bridge: a thin JNI layer over lib_vtop, built into libvsync_bridge.so
build-rust.sh Builds the .so for Android into app/src/main/jniLibs
```

## How Kotlin talks to Rust

`rust-bridge` exposes three JNI functions to `bridge/Native.kt`:

- `newClient(username, password, userAgent)` → a handle to one VTOP session held in Rust
- `call(handle, method, argsJson, payload)` → runs one scraper call by name (`"attendance"`, `"login_otp"`, ...)
- `freeClient(handle)`

Replies are bytes: first byte `0` = UTF-8 text/JSON, `1` = raw file bytes, `2` = an error as JSON
(`type`, `message`, `debug`). Scraper panics are caught and returned as errors. Calls run on one shared
Tokio runtime; a per-session lock keeps one request at a time on a session. Kotlin decodes the JSON
with kotlinx.serialization.

Only `core/Session.kt` may log in: VTOP emails an OTP for every credentials POST from an unknown network,
so concurrent callers join the login already running.

## Look

Minimal, iOS-inspired, monochrome first. Instrument Sans for headings and text,
Inter for small details. Liquid glass comes from [Kyant's Backdrop](https://github.com/Kyant0/AndroidLiquidGlass)
(`io.github.kyant0:backdrop`); it needs Android 12+ and can be turned off in Account > Appearance.
`ui/Glass.kt` is the only place that decides glass versus a plain surface.

## Building

Needs the Android SDK (compileSdk 37) + NDK (29.x), Rust with the Android targets, and JDK 17+.
Toolchain: Android Gradle Plugin 9.2, Gradle 9.4, Kotlin 2.4, Compose BOM 2026.09.

```bash
rustup target add aarch64-linux-android x86_64-linux-android armv7-linux-androideabi
./build-rust.sh            # arm64 phones (./build-rust.sh all for every ABI, x86_64 for the emulator)
./gradlew :app:assembleDebug
```

The debug build installs as `com.minimallabs.vsync.dev`, beside the Play release. Release builds are
signed with the upload key from `signing/key.properties`, which is not in the repo; without it a release
build falls back to the debug key.

```bash
./gradlew :app:assembleRelease      # APK
./gradlew :app:bundleRelease        # Play bundle (.aab)
```

## Demo mode

A bundled dataset serves the whole app without touching VTOP, for review and
screenshots:

```
username: 25VSYNC
password: dgklynx
```

It runs from `app/src/main/assets/demo/`.

## Tests

```bash
./gradlew :app:testDebugUnitTest
cargo test --manifest-path rust/Cargo.toml --lib --tests --no-fail-fast
```

Use `--lib --tests` and not plain `cargo test`: the doctests call live VTOP and
will fail offline. `rust/tests/calendar_fixture_test.rs` needs two captured HTML
pages that are not in the repo and fails without them.

## Licence

The scraper (`rust/`) is Apache-2.0, see `rust/LICENSE`.
