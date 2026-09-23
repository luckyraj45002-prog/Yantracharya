import json
import time
import uuid

class MessageType:
    HELLO = "HELLO"
    PAIR_REQUEST = "PAIR_REQUEST"
    PAIR_RESPONSE = "PAIR_RESPONSE"
    AUTHENTICATION = "AUTHENTICATION"
    HEARTBEAT = "HEARTBEAT"
    TASK_REQUEST = "TASK_REQUEST"
    TASK_STATUS = "TASK_STATUS"
    ACTION_REQUEST = "ACTION_REQUEST"
    ACTION_RESULT = "ACTION_RESULT"
    APPROVAL_REQUEST = "APPROVAL_REQUEST"
    APPROVAL_RESULT = "APPROVAL_RESULT"
    ERROR = "ERROR"
    STOP = "STOP"
    ACK = "ACK"

class Protocol:
    VERSION = "1.0"
    
    @staticmethod
    def create_message(sender_id: str, receiver_id: str, msg_type: str, payload: dict, request_id: str = None) -> dict:
        return {
            "protocol_version": Protocol.VERSION,
            "message_id": str(uuid.uuid4()),
            "sender_id": sender_id,
            "receiver_id": receiver_id,
            "message_type": msg_type,
            "timestamp": time.time(),
            "request_id": request_id,
            "payload": payload,
            # signature & nonce added during auth step
        }
        
    @staticmethod
    def canonical_serialize(message: dict) -> bytes:
        """
        Creates a canonical JSON representation for HMAC signing.
        Excludes the 'signature' field itself.
        """
        msg_copy = message.copy()
        msg_copy.pop("signature", None)
        # sort_keys and lack of whitespace ensures canonical format across platforms
        return json.dumps(msg_copy, separators=(',', ':'), sort_keys=True).encode('utf-8')

    @staticmethod
    def validate_schema(message: dict):
        required_fields = ["protocol_version", "message_id", "sender_id", "receiver_id", "message_type", "timestamp", "payload"]
        for field in required_fields:
            if field not in message:
                raise ValueError(f"Message missing required field: {field}")
                
        if message["protocol_version"] != Protocol.VERSION:
            raise ValueError(f"Unsupported protocol version: {message['protocol_version']}")
