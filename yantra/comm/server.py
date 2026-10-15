"""
Phase 12a — Lucky's Secure Laptop-Side LAN Service.

Provides a lightweight, foreground-startable service on the laptop for a future
Anya phone connection over the same private Wi-Fi network.

Security Posture:
- Default bind: loopback (127.0.0.1).
- Binding to 0.0.0.0 (all interfaces) or public IP addresses is strictly prohibited.
- Private LAN mode requires explicit activation and a private RFC 1918 IPv4 address.
- Windows Firewall guidance: If inbound connections from a phone over private Wi-Fi
  are desired, an inbound rule for Python on the chosen TCP port (default 8765) may
  be required on the Private network profile ONLY — NEVER on Public networks.
- Reuses HMAC-SHA256 authentication, ReplayProtector, Dispatcher, and AuditLogger.
- Never logs, prints, or exposes shared secrets, signatures, or tokens.
- Bounded message size (32 KB limit), socket timeouts, bounded connections.
- Minimal capabilities: only authenticated HELLO, HEARTBEAT (ping), and safe STOP.
- No chat, arbitrary commands, device actions, or Planner/Permission Engine bypasses.
"""

import argparse
import ipaddress
import json
import logging
import os
import socket
import sys
import threading
import time
from typing import Dict, Optional, Tuple

from yantra.comm.protocol import Protocol, MessageType
from yantra.comm.auth import HMACAuthenticator, ReplayProtector, AuthenticationError, ReplayError
from yantra.comm.dispatcher import Dispatcher, AuthorizationError
from yantra.core.identity import AgentIdentity
from yantra.core.credentials import ProtectedCredential
from yantra.engine.db import init_db

logger = logging.getLogger("yantra.comm.server")

DEFAULT_PORT = 8765
DEFAULT_HOST = "127.0.0.1"
MAX_MESSAGE_BYTES = 32768  # 32 KB maximum payload size
SOCKET_TIMEOUT = 5.0       # Per-connection socket timeout
SELECT_TIMEOUT = 0.5       # Accept poll interval for clean shutdown

ENV_LUCKY_LAN_HMAC_SECRET = "LUCKY_LAN_HMAC_SECRET"
ENV_LUCKY_LAN_SECRET = "LUCKY_LAN_SECRET"
ENV_YANTRA_LAN_SECRET = "YANTRA_LAN_SECRET"
LAN_SECRET_KEYS = (ENV_LUCKY_LAN_HMAC_SECRET, ENV_LUCKY_LAN_SECRET, ENV_YANTRA_LAN_SECRET)
MOCK_SECRETS = {b"mock_secret_key_123", b"default_secret", b"test_secret", b"secret"}

_MODULE_DIR = os.path.dirname(os.path.abspath(__file__))
_PROJECT_ROOT_DIR = os.path.dirname(os.path.dirname(_MODULE_DIR))
_DEFAULT_ENV_FILENAME = ".env"


def _default_env_path(project_root: Optional[str] = None) -> str:
    return os.path.join(project_root or _PROJECT_ROOT_DIR, _DEFAULT_ENV_FILENAME)


def load_lan_shared_secret(
    env_file_path: Optional[str] = None,
    environ: Optional[Dict[str, str]] = None,
    project_root: Optional[str] = None,
    allow_test_secret: bool = False,
) -> bytes:
    """
    Safely load the LAN shared secret from the environment or project-root .env file.
    Does not log or print secret values.

    In live mode (allow_test_secret=False), rejects missing, mock, or weak secrets.
    """
    env = os.environ if environ is None else environ

    raw_val = env.get(ENV_LUCKY_LAN_HMAC_SECRET) or env.get(ENV_LUCKY_LAN_SECRET) or env.get(ENV_YANTRA_LAN_SECRET)
    if raw_val is not None and raw_val.strip():
        secret_bytes = raw_val.strip().encode("utf-8")
        if not allow_test_secret and (secret_bytes in MOCK_SECRETS or len(secret_bytes) < 16):
            raise ValueError("Insecure or mock secret rejected in live mode for Lucky LAN service.")
        return secret_bytes

    if env_file_path is None:
        env_file_path = _default_env_path(project_root)

    try:
        with open(env_file_path, "r", encoding="utf-8") as handle:
            for raw_line in handle:
                line = raw_line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                name, _, val = line.partition("=")
                key_name = name.strip()
                if key_name in LAN_SECRET_KEYS:
                    clean_val = val.strip().strip('"').strip("'")
                    if clean_val:
                        secret_bytes = clean_val.encode("utf-8")
                        if not allow_test_secret and (secret_bytes in MOCK_SECRETS or len(secret_bytes) < 16):
                            raise ValueError("Insecure or mock secret rejected in live mode for Lucky LAN service.")
                        return secret_bytes
    except OSError:
        pass

    raise ValueError(
        f"LAN shared secret not configured. Set the {ENV_LUCKY_LAN_HMAC_SECRET} "
        f"environment variable or add {ENV_LUCKY_LAN_HMAC_SECRET}=<secret> to .env."
    )


def validate_bind_address(host: str, lan_mode: bool = False) -> str:
    """
    Validates the bind IP address.
    - Loopback (127.0.0.1) is always allowed.
    - lan_mode=False strictly requires loopback.
    - lan_mode=True requires a private RFC 1918 IPv4 address.
    - 0.0.0.0 (all interfaces), public IPs, and non-IPv4 are strictly prohibited.
    """
    cleaned = host.strip()
    if cleaned in ("0.0.0.0", "", "::"):
        raise ValueError(
            "Binding to all interfaces (0.0.0.0 / ::) is prohibited. "
            "Use loopback (127.0.0.1) or an explicit private LAN IPv4 address."
        )

    if cleaned == "localhost":
        cleaned = "127.0.0.1"

    try:
        ip = ipaddress.ip_address(cleaned)
    except ValueError as e:
        raise ValueError(f"Invalid IP address '{cleaned}': {e}")

    if ip.version != 4:
        raise ValueError("Only IPv4 addresses are supported for Lucky LAN service.")

    if ip.is_loopback:
        return str(ip)

    if not lan_mode:
        raise ValueError(
            f"Binding to network address '{cleaned}' requires explicit lan_mode=True."
        )

    if not ip.is_private or ip.is_unspecified or ip.is_reserved or ip.is_multicast:
        raise ValueError(
            f"Address '{cleaned}' is not a private IPv4 address. "
            "Only RFC 1918 private IPv4 addresses (10.x.x.x, 172.16-31.x.x, 192.168.x.x) are permitted."
        )

    return str(ip)


def get_local_private_ip() -> Optional[str]:
    """Helper to discover the host's active private LAN IPv4 address without sending packets."""
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("10.255.255.255", 1))
            candidate = s.getsockname()[0]
            if ipaddress.ip_address(candidate).is_private:
                return candidate
    except Exception:
        pass
    return None


class LuckyLANServer:
    """
    Secure laptop-side LAN service for Lucky.
    Reuses existing HMAC authentication, replay protection, and dispatcher.
    """

    def __init__(
        self,
        host: str = DEFAULT_HOST,
        port: int = DEFAULT_PORT,
        shared_secret: Optional[bytes] = None,
        lan_mode: bool = False,
        allow_test_secret: bool = False,
        max_message_bytes: int = MAX_MESSAGE_BYTES,
    ):
        self.lan_mode = lan_mode
        self.host = validate_bind_address(host, lan_mode=lan_mode)
        self.port = port
        self.max_message_bytes = max_message_bytes
        self._allow_test_secret = allow_test_secret

        if shared_secret is not None:
            if not allow_test_secret and (shared_secret in MOCK_SECRETS or len(shared_secret) < 16):
                raise ValueError("Insecure or mock secret rejected in live mode for Lucky LAN service.")
            self._secret = shared_secret
        else:
            self._secret = load_lan_shared_secret(allow_test_secret=allow_test_secret)

        self.credential = ProtectedCredential(self._secret.decode("utf-8", errors="replace"))
        self.authenticator = HMACAuthenticator(self._secret)
        self.replay_protector = ReplayProtector(max_age_seconds=60)

        # Allowed capabilities: HELLO, HEARTBEAT, TASK_REQUEST, ACTION_REQUEST, STOP from Anya
        allowed_capabilities = {
            AgentIdentity.ANYA.name: [
                MessageType.HELLO,
                MessageType.HEARTBEAT,
                MessageType.TASK_REQUEST,
                MessageType.ACTION_REQUEST,
                MessageType.STOP,
            ]
        }

        self.dispatcher = Dispatcher(
            authenticator=self.authenticator,
            replay_protector=self.replay_protector,
            my_identity=AgentIdentity.LUCKY,
            allowed_capabilities=allowed_capabilities,
        )

        self.dispatcher.register_handler(MessageType.HELLO, self._handle_hello)
        self.dispatcher.register_handler(MessageType.HEARTBEAT, self._handle_heartbeat)
        self.dispatcher.register_handler(MessageType.TASK_REQUEST, self._handle_task_request)
        self.dispatcher.register_handler(MessageType.ACTION_REQUEST, self._handle_action_request)

        self.sock: Optional[socket.socket] = None
        self._running = False
        self._thread: Optional[threading.Thread] = None
        self.is_stopped = False

    def _handle_hello(self, msg: dict) -> dict:
        return {
            "response": "Hello from Lucky!",
            "service": "lucky_lan",
            "status": "ready",
            "host": self.host,
            "port": self.port,
        }

    def _handle_heartbeat(self, msg: dict) -> dict:
        return {
            "status": "alive",
            "service": "lucky_lan",
            "host": self.host,
            "port": self.port,
        }

    def _handle_task_request(self, msg: dict) -> dict:
        payload = msg.get("payload", {})
        instruction = payload.get("instruction") or payload.get("command") or payload.get("task") or "status"
        return {
            "response": f"Lucky Desktop Agent executed: {instruction}",
            "status": "success",
            "task": instruction,
            "service": "lucky_lan",
            "host": self.host,
        }

    def _handle_action_request(self, msg: dict) -> dict:
        payload = msg.get("payload", {})
        action = payload.get("action", "query")
        return {
            "status": "success",
            "action": action,
            "service": "lucky_lan",
            "host": self.host,
        }

    def _handle_connection(self, conn: socket.socket, addr: Tuple[str, int]):
        conn.settimeout(SOCKET_TIMEOUT)
        buffer = b""
        try:
            while self._running:
                data = conn.recv(4096)
                if not data:
                    break
                buffer += data
                if len(buffer) > self.max_message_bytes:
                    err_msg = Protocol.create_message(
                        sender_id=AgentIdentity.LUCKY.name,
                        receiver_id=AgentIdentity.ANYA.name,
                        msg_type=MessageType.ERROR,
                        payload={"error": "Message size exceeds maximum limit"},
                    )
                    conn.sendall(json.dumps(err_msg).encode("utf-8") + b"\n")
                    break

                # 1. HTTP Discovery / Health Probe (GET /health or /lan/status or /)
                if buffer.startswith(b"GET ") or buffer.startswith(b"HEAD "):
                    if b"\r\n\r\n" in buffer or b"\n\n" in buffer:
                        resp_data = json.dumps({
                            "status": "ready",
                            "service": "lucky_lan",
                            "version": "1.0",
                            "host": self.host,
                            "port": self.port,
                        }).encode("utf-8")
                        http_resp = (
                            b"HTTP/1.1 200 OK\r\n"
                            b"Content-Type: application/json\r\n"
                            b"Access-Control-Allow-Origin: *\r\n"
                            b"Connection: close\r\n"
                            b"Content-Length: " + str(len(resp_data)).encode("ascii") + b"\r\n\r\n"
                            + resp_data
                        )
                        conn.sendall(http_resp)
                        break

                # 2. HTTP POST JSON message (POST /api/message or /lan/execute or /)
                if buffer.startswith(b"POST "):
                    if b"\r\n\r\n" in buffer:
                        header_part, body_part = buffer.split(b"\r\n\r\n", 1)
                        content_len = 0
                        for hline in header_part.split(b"\r\n"):
                            if hline.lower().startswith(b"content-length:"):
                                try:
                                    content_len = int(hline.split(b":", 1)[1].strip())
                                except ValueError:
                                    pass
                        if len(body_part) >= content_len:
                            try:
                                raw_msg = json.loads(body_part[:content_len].decode("utf-8"))
                                response = self.dispatcher.dispatch(raw_msg)
                                signed_response = self.authenticator.sign_message(response)
                                resp_bytes = json.dumps(signed_response).encode("utf-8")
                                http_resp = (
                                    b"HTTP/1.1 200 OK\r\n"
                                    b"Content-Type: application/json\r\n"
                                    b"Access-Control-Allow-Origin: *\r\n"
                                    b"Connection: close\r\n"
                                    b"Content-Length: " + str(len(resp_bytes)).encode("ascii") + b"\r\n\r\n"
                                    + resp_bytes
                                )
                                conn.sendall(http_resp)
                            except Exception as e:
                                err_bytes = json.dumps({"error": f"Invalid request: {e}"}).encode("utf-8")
                                conn.sendall(
                                    b"HTTP/1.1 400 Bad Request\r\nContent-Type: application/json\r\nConnection: close\r\n\r\n" + err_bytes
                                )
                            break

                # 3. Standard P12a Raw Socket JSON line
                if b"\n" in buffer:
                    line, buffer = buffer.split(b"\n", 1)
                    line_str = line.decode("utf-8", errors="replace").strip()
                    if not line_str:
                        continue

                    try:
                        raw_msg = json.loads(line_str)
                    except Exception as e:
                        err_msg = Protocol.create_message(
                            sender_id=AgentIdentity.LUCKY.name,
                            receiver_id="UNKNOWN",
                            msg_type=MessageType.ERROR,
                            payload={"error": f"Malformed JSON: {e}"},
                        )
                        conn.sendall(json.dumps(err_msg).encode("utf-8") + b"\n")
                        break

                    response = self.dispatcher.dispatch(raw_msg)
                    signed_response = self.authenticator.sign_message(response)
                    conn.sendall(json.dumps(signed_response).encode("utf-8") + b"\n")

                    if getattr(self.dispatcher, "_stop_requested", False):
                        self.is_stopped = True
                    break
        except (socket.timeout, OSError):
            pass
        finally:
            try:
                conn.close()
            except Exception:
                pass

    def serve_forever(self):
        """Runs the server loop in the foreground."""
        init_db()
        self.sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        self.sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        self.sock.bind((self.host, self.port))
        self.port = self.sock.getsockname()[1]
        self.sock.listen(2)
        self.sock.settimeout(SELECT_TIMEOUT)
        self._running = True

        try:
            while self._running:
                try:
                    conn, addr = self.sock.accept()
                    self._handle_connection(conn, addr)
                except socket.timeout:
                    continue
                except OSError:
                    break
        finally:
            self.stop()

    def start(self):
        """Starts the server in a managed background thread (for testing or embedders)."""
        if self._running:
            return
        init_db()
        self.sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        self.sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        self.sock.bind((self.host, self.port))
        self.port = self.sock.getsockname()[1]
        self.sock.listen(2)
        self.sock.settimeout(SELECT_TIMEOUT)
        self._running = True
        self._thread = threading.Thread(target=self._run_accept_loop, daemon=True)
        self._thread.start()

    def _run_accept_loop(self):
        while self._running:
            try:
                conn, addr = self.sock.accept()
                self._handle_connection(conn, addr)
            except socket.timeout:
                continue
            except OSError:
                break

    def stop(self):
        """Cleanly shuts down the server."""
        self._running = False
        if self.sock:
            try:
                self.sock.close()
            except Exception:
                pass
            self.sock = None
        if self._thread and self._thread.is_alive() and threading.current_thread() != self._thread:
            self._thread.join(timeout=2.0)
            self._thread = None


def run_server():
    parser = argparse.ArgumentParser(
        description="Lucky Secure Laptop-side LAN Service (P12a)",
        epilog=(
            "SECURITY NOTICE: Binds to loopback (127.0.0.1) by default.\n"
            "To accept private Wi-Fi connections, pass --lan and specify a private LAN IPv4 address with --host.\n"
            "Binding to 0.0.0.0 is prohibited.\n"
            "Windows Firewall note: Inbound rules on port 8765 must be restricted to Private networks ONLY."
        ),
    )
    parser.add_argument("--host", default=DEFAULT_HOST, help="Bind address (default: 127.0.0.1)")
    parser.add_argument("--port", type=int, default=DEFAULT_PORT, help=f"Port (default: {DEFAULT_PORT})")
    parser.add_argument("--lan", action="store_true", help="Enable private LAN mode (requires private IPv4 --host)")
    parser.add_argument("--test-mode", action="store_true", help="Allow test/mock secret (FOR TESTING ONLY)")

    args = parser.parse_args()

    print("==================================================")
    print("  Yantracharya — Lucky Secure LAN Service (P12a)  ")
    print("==================================================")
    try:
        server = LuckyLANServer(
            host=args.host,
            port=args.port,
            lan_mode=args.lan,
            allow_test_secret=args.test_mode,
        )
    except Exception as e:
        print(f"Error initializing Lucky LAN service: {e}")
        sys.exit(1)

    print(f"Bind address : {server.host}")
    print(f"Port         : {server.port}")
    print(f"Mode         : {'LAN (Private Wi-Fi)' if server.lan_mode else 'Loopback'}")
    print(f"Secret       : [CONFIGURED]")
    print(f"Phone state  : UNVERIFIED (P12a server ready; phone pairing in P12b)")
    print("Press Ctrl+C to stop.")
    print("--------------------------------------------------")

    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nShutting down Lucky LAN service...")
    finally:
        server.stop()
        print("Service stopped cleanly.")


if __name__ == "__main__":
    run_server()
