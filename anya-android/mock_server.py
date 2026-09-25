import sys
import os
import logging
from pathlib import Path

# Add repo root to path
sys.path.append(str(Path(__file__).parent.parent.resolve()))

from yantra.agents.anya.endpoint import AnyaEndpoint
from yantra.comm.transport import LocalSocketTransport
from yantra.core.android_permissions import AndroidDeviceState
from yantra.core.permissions import PermissionEngine
from yantra.core.confirmation import AutoRejectConfirmationProvider

logging.basicConfig(level=logging.INFO)

def run_mock_server():
    transport = LocalSocketTransport(host="127.0.0.1", port=9999)
    shared_secret = b"mock_secret_key_123"
    
    device_state = AndroidDeviceState("test_device", [])
    permission_engine = PermissionEngine(AutoRejectConfirmationProvider())
    
    endpoint = AnyaEndpoint(
        transport=transport,
        shared_secret=shared_secret,
        device_state=device_state,
        permission_engine=permission_engine
    )
    
    logging.info("Starting Anya mock server on 127.0.0.1:9999...")
    try:
        endpoint.start()
        # Keep alive
        import time
        while True:
            time.sleep(1)
    except KeyboardInterrupt:
        logging.info("Shutting down mock server.")
    finally:
        transport.stop()

if __name__ == "__main__":
    run_mock_server()
