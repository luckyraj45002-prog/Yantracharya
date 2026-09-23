from enum import Enum

class AgentIdentity(Enum):
    LUCKY = "Lucky (Desktop)"
    ANYA = "Anya (Mobile)"

class AgentContext:
    def __init__(self, identity: AgentIdentity):
        self.identity = identity
