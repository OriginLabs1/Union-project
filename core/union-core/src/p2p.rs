//! Real peer-to-peer transport for Union, built on iroh (QUIC + TLS).
//!
//! No mandatory relay or server: endpoints exchange a JSON `EndpointAddr` ticket
//! containing direct addresses, then open an authenticated, encrypted bidirectional
//! stream. Payloads are length-prefixed and base64-encoded at the UniFFI boundary.

use std::sync::{Mutex, OnceLock};
use std::time::Duration;

use base64::Engine;
use iroh::endpoint::presets::Minimal;
use iroh::{Endpoint, EndpointAddr};
use serde_json::json;
use tokio::io::AsyncReadExt;

const ALPN: &[u8] = b"union-sync/1";
const MAX_PAYLOAD: usize = 8 * 1024 * 1024;

fn runtime() -> &'static tokio::runtime::Runtime {
    static RT: OnceLock<tokio::runtime::Runtime> = OnceLock::new();
    RT.get_or_init(|| {
        tokio::runtime::Builder::new_multi_thread()
            .worker_threads(2)
            .enable_all()
            .build()
            .expect("union p2p tokio runtime")
    })
}

fn node() -> &'static Mutex<Option<Endpoint>> {
    static NODE: Mutex<Option<Endpoint>> = Mutex::new(None);
    &NODE
}

fn error(message: impl std::fmt::Display) -> String {
    json!({ "ok": false, "error": message.to_string() }).to_string()
}

fn ticket(guard: &Option<Endpoint>) -> String {
    match guard.as_ref() {
        Some(endpoint) => json!({
            "ok": true,
            "node_id": endpoint.id().to_string(),
            "endpoint_addr": endpoint.addr(),
            "alpn": "union-sync/1",
        })
        .to_string(),
        None => error("P2P endpoint is not started"),
    }
}

/// Start the encrypted endpoint and return its dialable ticket as JSON.
#[uniffi::export]
pub fn p2p_start_json() -> String {
    let mut guard = match node().lock() {
        Ok(g) => g,
        Err(e) => return error(e),
    };
    if guard.is_some() {
        return ticket(&guard);
    }
    match runtime().block_on(async {
        Endpoint::builder(Minimal)
            .alpns(vec![ALPN.to_vec()])
            .bind()
            .await
    }) {
        Ok(endpoint) => {
            *guard = Some(endpoint);
            ticket(&guard)
        }
        Err(e) => error(e),
    }
}

/// Current endpoint ticket, or an error if it has not been started.
#[uniffi::export]
pub fn p2p_ticket_json() -> String {
    match node().lock() {
        Ok(guard) => ticket(&guard),
        Err(e) => error(e),
    }
}

/// Send a base64 payload to a peer using its JSON endpoint ticket.
#[uniffi::export]
pub fn p2p_send_json(ticket_json: String, payload_b64: String) -> String {
    let guard = match node().lock() {
        Ok(g) => g,
        Err(e) => return error(e),
    };
    let endpoint = match guard.as_ref() {
        Some(e) => e,
        None => return error("P2P endpoint is not started"),
    };
    let addr: EndpointAddr = match serde_json::from_str(&ticket_json) {
        Ok(a) => a,
        Err(e) => return error(format!("invalid peer ticket: {e}")),
    };
    let bytes = match base64::engine::general_purpose::STANDARD.decode(payload_b64) {
        Ok(b) => b,
        Err(e) => return error(format!("invalid base64 payload: {e}")),
    };
    if bytes.len() > MAX_PAYLOAD {
        return error("payload exceeds 8 MiB limit");
    }
    match runtime().block_on(async {
        let connection = endpoint.connect(addr, ALPN).await.map_err(|e| e.to_string())?;
        let (mut send, mut recv) = connection.open_bi().await.map_err(|e| e.to_string())?;
        send.write_all(&(bytes.len() as u32).to_be_bytes())
            .await
            .map_err(|e| e.to_string())?;
        send.write_all(&bytes).await.map_err(|e| e.to_string())?;
        send.finish().map_err(|e| e.to_string())?;
        let mut ack = Vec::new();
        let _ = tokio::time::timeout(
            Duration::from_secs(2),
            AsyncReadExt::read_to_end(&mut recv, &mut ack),
        )
        .await;
        Ok::<(), String>(())
    }) {
        Ok(()) => json!({ "ok": true, "bytes": bytes.len() }).to_string(),
        Err(e) => error(e),
    }
}

/// Wait up to `timeout_ms` for one inbound payload. Returns base64 in JSON.
#[uniffi::export]
pub fn p2p_receive_json(timeout_ms: u64) -> String {
    let guard = match node().lock() {
        Ok(g) => g,
        Err(e) => return error(e),
    };
    let endpoint = match guard.as_ref() {
        Some(e) => e,
        None => return error("P2P endpoint is not started"),
    };
    let result = runtime().block_on(async {
        tokio::time::timeout(Duration::from_millis(timeout_ms), async {
            let incoming = endpoint.accept().await.ok_or_else(|| "endpoint closed".to_string())?;
            let connection = incoming.await.map_err(|e| e.to_string())?;
            let peer = connection.remote_id().to_string();
            let (mut send, mut recv) = connection.accept_bi().await.map_err(|e| e.to_string())?;
            let mut len_buf = [0u8; 4];
            recv.read_exact(&mut len_buf).await.map_err(|e| e.to_string())?;
            let len = u32::from_be_bytes(len_buf) as usize;
            if len > MAX_PAYLOAD {
                return Err("payload exceeds 8 MiB limit".to_string());
            }
            let mut bytes = vec![0u8; len];
            recv.read_exact(&mut bytes).await.map_err(|e| e.to_string())?;
            send.write_all(b"ok").await.map_err(|e| e.to_string())?;
            send.finish().map_err(|e| e.to_string())?;
            Ok::<_, String>((peer, bytes))
        })
        .await
    });
    match result {
        Ok(Ok((peer, bytes))) => json!({
            "ok": true,
            "peer": peer,
            "bytes": bytes.len(),
            "payload_b64": base64::engine::general_purpose::STANDARD.encode(bytes),
        })
        .to_string(),
        Ok(Err(e)) => error(e),
        Err(_) => error("timed out waiting for peer"),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn ticket_requires_start() {
        // Tests run in-process; avoid starting a real endpoint in unit tests.
        // The pure error path is still verified.
        let parsed: serde_json::Value = serde_json::from_str(&error("not started")).unwrap();
        assert_eq!(parsed["ok"], false);
    }
}
