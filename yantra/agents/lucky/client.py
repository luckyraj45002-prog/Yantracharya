from yantra.comm.protocol import Protocol, MessageType
from yantra.comm.auth import HMACAuthenticator, ReplayProtector, AuthenticationError
from yantra.core.identity import AgentIdentity

class LuckyCommunicationClient:
    def __init__(self, transport, shared_secret: bytes):
        self.transport = transport
        self.authenticator = HMACAuthenticator(shared_secret)
        self.replay_protector = ReplayProtector()
        self.identity = AgentIdentity.LUCKY
        self.receiver = AgentIdentity.ANYA
        
    def connect(self):
        self.transport.connect()
        
    def disconnect(self):
        self.transport.stop()
        
    def send_request(self, msg_type: str, payload: dict) -> dict:
        # Create message
        msg = Protocol.create_message(
            sender_id=self.identity.name,
            receiver_id=self.receiver.name,
            msg_type=msg_type,
            payload=payload
        )
        
        # Sign it
        signed_msg = self.authenticator.sign_message(msg)
        
        # Send
        self.transport.send(signed_msg)
        
        # Wait for authenticated response
        resp = self.transport.receive()
        
        # Authenticate response
        self.authenticator.verify_message(resp)
        self.replay_protector.check_and_record(resp)
        
        # Validate correlation
        if resp.get("request_id") != msg["message_id"]:
            raise AuthenticationError("Response does not correlate to request ID")
            
        if resp.get("sender_id") != self.receiver.name:
            raise AuthenticationError("Response sender identity spoofed")
            
        return resp
