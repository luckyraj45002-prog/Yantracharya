#!/usr/bin/env python3
"""
Launcher script for Lucky's Secure Laptop-Side LAN Service (Phase 12a / 12b).
Discovers local private Wi-Fi IPv4 address, manages HMAC shared secret in .env,
and hosts both the fast discovery/health HTTP endpoint and the P12a HMAC-SHA256 protocol.
"""

import argparse
import os
import secrets
import sys

# Ensure repository root is in sys.path
_REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
if _REPO_ROOT not in sys.path:
    sys.path.insert(0, _REPO_ROOT)

from yantra.comm.server import (
    LuckyLANServer,
    get_local_private_ip,
    load_lan_shared_secret,
    DEFAULT_PORT,
    ENV_LUCKY_LAN_HMAC_SECRET,
    ENV_LUCKY_LAN_SECRET,
    ENV_YANTRA_LAN_SECRET,
)


def ensure_hmac_secret(env_path: str) -> str:
    """
    Ensures a valid HMAC secret exists in .env. If not present, generates a 64-char
    cryptographic hex secret and appends it to .env.
    """
    secret = None
    if os.path.exists(env_path):
        with open(env_path, "r", encoding="utf-8") as f:
            for raw_line in f:
                line = raw_line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                k, _, v = line.partition("=")
                key = k.strip()
                if key in (ENV_LUCKY_LAN_HMAC_SECRET, ENV_LUCKY_LAN_SECRET, ENV_YANTRA_LAN_SECRET):
                    clean_v = v.strip().strip('"').strip("'")
                    if len(clean_v) >= 16:
                        secret = clean_v
                        break

    if not secret:
        # Generate new 32-byte cryptographic secret (64 hex characters)
        new_secret = secrets.token_hex(32)
        with open(env_path, "a", encoding="utf-8") as f:
            f.write(f"\n# Lucky LAN Secure Shared Secret (Phase 12a/12b)\n{ENV_LUCKY_LAN_HMAC_SECRET}={new_secret}\n")
        secret = new_secret

    return secret


def main():
    parser = argparse.ArgumentParser(
        description="Lucky Secure Laptop LAN Service (Phase 12a/12b)",
        epilog="Security Notice: Binds strictly to your private Wi-Fi LAN IP or loopback. Never binds to 0.0.0.0.",
    )
    parser.add_argument("--host", default=None, help="Host IP to bind (defaults to local Wi-Fi private IP)")
    parser.add_argument("--port", type=int, default=DEFAULT_PORT, help=f"Port (default: {DEFAULT_PORT})")
    parser.add_argument("--loopback-only", action="store_true", help="Bind to 127.0.0.1 instead of private LAN IP")
    parser.add_argument("--show-pairing", action="store_true", help="Display shared secret in terminal for manual pairing")
    parser.add_argument("--test-mode", action="store_true", help="Allow test/mock secret (FOR UNIT TESTING ONLY)")

    args = parser.parse_args()

    env_file = os.path.join(_REPO_ROOT, ".env")
    secret_str = ensure_hmac_secret(env_file)
    secret_bytes = secret_str.encode("utf-8")

    # Determine bind IP
    if args.loopback_only:
        bind_ip = "127.0.0.1"
        lan_mode = False
    elif args.host:
        bind_ip = args.host
        lan_mode = (bind_ip != "127.0.0.1")
    else:
        local_ip = get_local_private_ip()
        if local_ip:
            bind_ip = local_ip
            lan_mode = True
        else:
            bind_ip = "127.0.0.1"
            lan_mode = False

    try:
        server = LuckyLANServer(
            host=bind_ip,
            port=args.port,
            shared_secret=secret_bytes,
            lan_mode=lan_mode,
            allow_test_secret=args.test_mode,
        )
    except Exception as e:
        print(f"[ERROR] Failed to initialize Lucky LAN server: {e}")
        sys.exit(1)

    print("====================================================================")
    print("   ⚡ YANTRACAHARYA — LUCKY SECURE LAPTOP LAN SERVICE (P12a/P12b)    ")
    print("====================================================================")
    print(f"  Status       : ONLINE & LISTENING")
    print(f"  Bind Address : {server.host}")
    print(f"  TCP Port     : {server.port}")
    print(f"  Mode         : {'Private Wi-Fi LAN' if server.lan_mode else 'Loopback (Local Only)'}")
    print(f"  Discovery URL: http://{server.host}:{server.port}/health")
    print(f"  Protocol     : HMAC-SHA256 Replay-Protected Socket / HTTP")
    print(f"  Secret       : {'[REDACTED] (use --show-pairing to display)' if not args.show_pairing else secret_str}")
    print("--------------------------------------------------------------------")
    print("  ANYA ANDROID PAIRING INSTRUCTIONS:")
    print("  1. Open Anya on your Android phone (connected to same Wi-Fi).")
    print("  2. In Profile -> Device Status -> Tap 'Lucky LAN Pairing'.")
    print("  3. Tap 'Auto-Discover Laptop on Wi-Fi' (or enter IP and Secret).")
    if args.show_pairing:
        print(f"     IP    : {server.host}")
        print(f"     Port  : {server.port}")
        print(f"     Secret: {secret_str}")
    print("====================================================================")
    print("Press Ctrl+C to stop.")

    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nShutting down Lucky LAN service gracefully...")
    finally:
        server.stop()
        print("Lucky LAN service stopped.")


if __name__ == "__main__":
    main()
