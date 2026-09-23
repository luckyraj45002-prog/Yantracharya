from abc import ABC, abstractmethod
from typing import Optional
from yantra.device.model import DeviceHealthSnapshot, DeviceCapabilityProfile, YantraDevice

class RealDeviceHealthProvider(ABC):
    @abstractmethod
    def get_real_health(self) -> Optional[DeviceHealthSnapshot]:
        pass

class RealDeviceCapabilityProvider(ABC):
    @abstractmethod
    def get_capabilities(self) -> DeviceCapabilityProfile:
        pass

class RealDeviceProvider(ABC):
    """
    Combines health, capability, and connection abstractions for a real physical device.
    """
    @property
    @abstractmethod
    def health_provider(self) -> RealDeviceHealthProvider:
        pass
        
    @property
    @abstractmethod
    def capability_provider(self) -> RealDeviceCapabilityProvider:
        pass
        
    @abstractmethod
    def identify(self) -> YantraDevice:
        """Fetch the physical device's explicit identity."""
        pass
