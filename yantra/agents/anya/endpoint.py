from yantra.comm.dispatcher import Dispatcher
from yantra.comm.protocol import MessageType
from yantra.comm.auth import HMACAuthenticator, ReplayProtector
from yantra.core.identity import AgentIdentity, AgentContext
from yantra.core.android_permissions import AndroidDeviceState, MockAndroidPermissionProvider
from yantra.agents.anya.core import AnyaIdentity
from yantra.agents.anya.capabilities import (
    CallingAdapter, MessagingAdapter, NotificationAdapter, 
    AppHandoffAdapter, TaskSyncAdapter
)
from yantra.core.android_permissions import CapabilityCategory

class CapabilityRouter:
    def __init__(self, device_state: AndroidDeviceState, permission_engine):
        self.device_state = device_state
        self.permission_engine = permission_engine
        
               # Register adapters
        perm_provider = MockAndroidPermissionProvider()
        for perm in device_state.permissions:
            perm_provider.grant(device_state.device_id, perm)

        self.adapters = {
            CapabilityCategory.CALLING: CallingAdapter(device_state.device_id, perm_provider),
            CapabilityCategory.MESSAGING: MessagingAdapter(device_state.device_id, perm_provider),
            CapabilityCategory.NOTIFICATIONS: NotificationAdapter(device_state.device_id, perm_provider),
            CapabilityCategory.APP_HANDOFF: AppHandoffAdapter(device_state.device_id, perm_provider),
            CapabilityCategory.TASK_SYNC: TaskSyncAdapter(device_state.device_id, perm_provider),
            CapabilityCategory.PHONE_STATUS: TaskSyncAdapter(device_state.device_id, perm_provider), # fallback for simple status
        }

        
        # Build lookup from capability declarations
        self.declarations = {
            decl.capability_id: decl for decl in AnyaIdentity.get_supported_capabilities()
        }

    def handle(self, msg: dict) -> dict:
        payload = msg.get("payload", {})
        capability_id = payload.get("capability_id")
        
        if not capability_id or capability_id not in self.declarations:
            raise ValueError(f"Unknown or missing capability: {capability_id}")
            
        decl = self.declarations[capability_id]
        
        # 1. Android Permission Check
        if decl.required_android_permission:
            if not self.device_state.has_permission(decl.required_android_permission):
                raise ValueError(f"Missing required Android permission: {decl.required_android_permission}")
                
        # 2. Yantracharya Confirmation / Permission Engine Check
        if decl.requires_confirmation:
            # Construct a pseudo-tool name for the permission engine
            from yantra.core.permissions import PermissionLevel
            action_description = f"anya_{capability_id.lower()} with args {payload}"
            # Check Yantracharya permission boundaries
            # The permission engine will block or prompt for confirmation based on policy
            if not self.permission_engine.check_permission(PermissionLevel.EXTERNAL_ACCESS, action_description):
                raise ValueError(f"Action denied by Permission Engine for {capability_id}")
                
        # 3. Route to Adapter
        adapter = self.adapters.get(capability_id)
        if not adapter:
            raise ValueError(f"No adapter implemented for capability: {capability_id}")
            
        return adapter.execute(payload)

class AnyaEndpoint:
    def __init__(self, transport, shared_secret: bytes, device_state: AndroidDeviceState, permission_engine):
        self.transport = transport
        self.authenticator = HMACAuthenticator(shared_secret)
        self.replay_protector = ReplayProtector()
        self.router = CapabilityRouter(device_state, permission_engine)
        
        allowed_capabilities = {
            AgentIdentity.LUCKY.name: [
                MessageType.HELLO,
                MessageType.ACTION_REQUEST,
                MessageType.STOP
            ]
        }
        
        self.dispatcher = Dispatcher(
            self.authenticator,
            self.replay_protector,
            AgentIdentity.ANYA,
            allowed_capabilities
        )
        
        self.dispatcher.register_handler(MessageType.HELLO, self._handle_hello)
        self.dispatcher.register_handler(MessageType.ACTION_REQUEST, self._handle_action)
        
    def _handle_hello(self, msg):
        return {"response": "Hello from Anya!"}
        
    def _handle_action(self, msg):
        return self.router.handle(msg)

    def start(self):
        def _handle_incoming(msg):
            response = self.dispatcher.dispatch(msg)
            return self.authenticator.sign_message(response)
            
        self.transport.host_server(_handle_incoming)
