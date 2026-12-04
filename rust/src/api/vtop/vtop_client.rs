pub use super::session_manager::SessionManager;
#[allow(unused_imports)]
pub use super::types::*;
pub use super::vtop_config::VtopConfig;
pub use super::vtop_errors::VtopError;
pub use super::vtop_errors::VtopResult;
// Jar is re-exported for callers that reuse the session cookies.
#[allow(unused_imports)]
pub use reqwest::cookie::Jar;
use reqwest::Client;

pub struct VtopClient {
    pub(crate) client: Client,
    pub(crate) config: VtopConfig,
    pub(crate) session: SessionManager,
    pub(crate) current_page: Option<String>,
    pub(crate) username: String,
    pub(crate) password: String,
    pub(crate) captcha_data: Option<String>,
}

impl VtopClient {
    /// A second handle on the SAME signed-in session (shared HTTP pool and cookie jar,
    /// copy of the CSRF token), so independent page loads can run at the same time.
    pub(crate) fn fork(&self) -> VtopClient {
        VtopClient {
            client: self.client.clone(),
            config: self.config.clone(),
            session: self.session.clone(),
            current_page: self.current_page.clone(),
            username: self.username.clone(),
            password: self.password.clone(),
            captcha_data: self.captcha_data.clone(),
        }
    }
}
