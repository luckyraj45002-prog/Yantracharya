from yantra.comm.protocol import Protocol, MessageType
from yantra.comm.auth import AuthenticationError, ReplayError
from yantra.core.audit import AuditLogger
from yantra.core.identity import AgentContext

class AuthorizationError(Exception):
    pass

class Dispatcher:
    def __init__(self, authenticator, replay_protector, my_identity, allowed_capabilities):
        self.authenticator = authenticator
        self.replay_protector = replay_protector
        self.my_identity = my_identity
        self.allowed_capabilities = allowed_capabilities # dict: sender_id -> list of allowed MessageTypes
        self.handlers = {} # dict: MessageType -> func
        self._stop_requested = False
        
        # Register built-in STOP handler
        self.register_handler(MessageType.STOP, self._handle_stop)
        
    def register_handler(self, msg_type: str, handler_func):
        self.handlers[msg_type] = handler_func
        
    def dispatch(self, raw_message: dict) -> dict:
        """
        Receives raw JSON, authenticates, validates, checks capability, and routes to handler.
        Returns a structured response dict to send back.
        """
        try:
            # 1. Schema Validation
            Protocol.validate_schema(raw_message)
            
            # 2. Identity Check
            sender_id = raw_message["sender_id"]
            if raw_message["receiver_id"] != self.my_identity.name:
                raise AuthorizationError("Message not intended for this endpoint")
                
            # 3. Authentication
            self.authenticator.verify_message(raw_message)
            
            # 4. Replay Check
            self.replay_protector.check_and_record(raw_message)
            
            # 5. Capability Check
            msg_type = raw_message["message_type"]
            allowed_for_sender = self.allowed_capabilities.get(sender_id, [])
            if msg_type not in allowed_for_sender:
                raise AuthorizationError(f"Sender {sender_id} not authorized for capability {msg_type}")
                
            # 6. STOP Check
            if self._stop_requested and msg_type != MessageType.STOP:
                raise AuthorizationError("System is STOPPED. Refusing new actions.")

            # 7. Dispatch to handler
            if msg_type not in self.handlers:
                raise ValueError(f"No handler registered for {msg_type}")
                
            handler_result = self.handlers[msg_type](raw_message)
            
            # Audit Success
            AuditLogger.log_action(
                AgentContext(self.my_identity), "comm_dispatch", msg_type, "SUCCESS", f"From {sender_id}"
            )
            
            return Protocol.create_message(
                sender_id=self.my_identity.name,
                receiver_id=sender_id,
                msg_type=MessageType.ACTION_RESULT if msg_type == MessageType.ACTION_REQUEST else MessageType.ACK,
                payload={"status": "success", "data": handler_result},
                request_id=raw_message["message_id"]
            )
            
        except (AuthenticationError, ReplayError, AuthorizationError, ValueError) as e:
            # Audit Failure
            AuditLogger.log_action(
                AgentContext(self.my_identity), "comm_dispatch", raw_message.get("message_type", "UNKNOWN"), "FAILED", str(e)
            )
            return Protocol.create_message(
                sender_id=self.my_identity.name,
                receiver_id=raw_message.get("sender_id", "UNKNOWN"),
                msg_type=MessageType.ERROR,
                payload={"error": str(e)},
                request_id=raw_message.get("message_id")
            )
            
    def _handle_stop(self, message):
        self._stop_requested = True
        return {"status": "System halted securely"}
