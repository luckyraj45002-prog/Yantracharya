from enum import Enum
from dataclasses import dataclass, field
from typing import Dict, Any, Optional
from yantra.core.credentials import ProtectedCredential

class DeviceHealthState(Enum):
    HEALTHY = "HEALTHY"
    DEGRADED = "DEGRADED"
    CONSTRAINED = "CONSTRAINED"
    UNAVAILABLE = "UNAVAILABLE"

class DeviceTrustState(Enum):
    DISCOVERED = "DISCOVERED"
    PENDING_APPROVAL = "PENDING_APPROVAL"
    APPROVED = "APPROVED"
    REVOKED = "REVOKED"
    DISCONNECTED = "DISCONNECTED"
    BLOCKED = "BLOCKED"
    ERROR = "ERROR"

class DeviceSource(Enum):
    SIMULATED = "SIMULATED"
    REAL_LAPTOP = "REAL_LAPTOP"
    REAL_ANDROID = "REAL_ANDROID"
    MOCK_PROVIDER = "MOCK_PROVIDER"

@dataclass
class DeviceCapabilityProfile:
    has_gpu: bool = False
    has_npu: bool = False
    memory_gb: int = 4
    can_voice: bool = False
    can_phone: bool = False

@dataclass
class DeviceHealthSnapshot:
    device_id: str
    state: DeviceHealthState
    cpu_utilization: int
    memory_available_gb: float
    battery_percentage: int
    thermal_warning: bool
    is_charging: bool
    is_connected: bool
    source: DeviceSource = DeviceSource.SIMULATED
    timestamp_iso: Optional[str] = None

@dataclass
class YantraDevice:
    device_id: str
    name: str
    role: str
    device_type: str
    is_simulated: bool
    capabilities: DeviceCapabilityProfile
    trust_state: DeviceTrustState = DeviceTrustState.DISCOVERED
    protocol_version: str = "1.0"
    pairing_key: Optional[ProtectedCredential] = None 
    last_snapshot: Optional[DeviceHealthSnapshot] = None
