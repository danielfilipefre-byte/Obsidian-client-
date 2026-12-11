mod auth;
mod manifest;

use serde::Serialize;

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct RuntimeInfo {
    version: &'static str,
    platform: &'static str,
}

#[tauri::command]
fn runtime_info() -> RuntimeInfo {
    RuntimeInfo {
        version: env!("CARGO_PKG_VERSION"),
        platform: std::env::consts::OS,
    }
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .plugin(tauri_plugin_opener::init())
        .manage(auth::AuthState::default())
        .invoke_handler(tauri::generate_handler![
            runtime_info,
            auth::begin_device_login,
            auth::poll_device_login,
            auth::cancel_device_login,
            auth::saved_account,
            auth::sign_out,
            manifest::get_release_catalog,
            manifest::get_version_details,
        ])
        .run(tauri::generate_context!())
        .expect("failed to run Obsidian Client launcher");
}
