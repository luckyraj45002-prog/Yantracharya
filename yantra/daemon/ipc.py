import threading
import json
import secrets
import hmac
import hashlib
from typing import Callable
from yantra.comm.transport import LocalSocketTransport, TransportError

class DaemonProtocol:
    SUBMIT_TASK = "SUBMIT_TASK"
    CANCEL_TASK = "CANCEL_TASK"
    STATUS = "STATUS"
    GLOBAL_STOP = "GLOBAL_STOP"
    
    RESPONSE = "RESPONSE"
    ERROR = "ERROR"

def sign_message(secret: bytes, payload: dict) -> str:
    msg_str = json.dumps(payload, sort_keys=True)
    return hmac.new(secret, msg_str.encode('utf-8'), hashlib.sha256).hexdigest()

class DaemonEndpoint:
    """Server for the Daemon to receive CLI commands."""
    def __init__(self, host="127.0.0.1", port=9998, secret: bytes = b""):
        self.transport = LocalSocketTransport(host=host, port=port)
        self.secret = secret
        self.callback = None
        self._thread = None
        
    def start(self, callback: Callable[[dict], dict]):
        self.callback = callback
        self._thread = threading.Thread(target=self.transport.host_server, args=(self._handle_message,), daemon=True)
        self._thread.start()
        
    def stop(self):
        self.transport.stop()
        if self._thread:
            self._thread.join(timeout=2.0)
            
    def _handle_message(self, msg: dict) -> dict:
        try:
            signature = msg.get("signature")
            payload = msg.get("payload", {})
            if not signature or signature != sign_message(self.secret, payload):
                return {"type": DaemonProtocol.ERROR, "payload": {"error": "Authentication failed"}}
                
            return self.callback(payload)
        except Exception as e:
            return {"type": DaemonProtocol.ERROR, "payload": {"error": str(e)}}

class DaemonClient:
    """Client for CLI to send commands to the Daemon."""
    def __init__(self, host="127.0.0.1", port=9998, secret: bytes = b""):
        self.transport = LocalSocketTransport(host=host, port=port)
        self.secret = secret
        
    def connect(self):
        self.transport.connect()
        
    def disconnect(self):
        self.transport.stop()
        
    def send_request(self, msg_type: str, data: dict, timeout=5.0) -> dict:
        payload = {"type": msg_type, "data": data}
        signature = sign_message(self.secret, payload)
        message = {"signature": signature, "payload": payload}
        self.transport.send(message)
        return self.transport.receive(timeout=timeout)
