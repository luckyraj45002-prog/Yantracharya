import datetime
from yantra.device.providers import RealDeviceHealthProvider
from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState, DeviceSource

class MockRealAndroidProvider(RealDeviceHealthProvider):
    def __init__(self, device_id: str = "real_phone_01"):
        self.device_id = device_id
        
    def get_real_health(self) -> DeviceHealthSnapshot:
        timestamp_iso = datetime.datetime.now(datetime.timezone.utc).isoformat()
        return DeviceHealthSnapshot(
            device_id=self.device_id,
            state=DeviceHealthState.HEALTHY,
            cpu_utilization=15, 
            memory_available_gb=4.5,
            battery_percentage=85,
            thermal_warning=False,
            is_charging=False,
            is_connected=True,
            source=DeviceSource.MOCK_PROVIDER,
            timestamp_iso=timestamp_iso
        )

class MockRealTabletProvider(RealDeviceHealthProvider):
    def __init__(self, device_id: str = "real_tablet_01"):
        self.device_id = device_id
        
    def get_real_health(self) -> DeviceHealthSnapshot:
        timestamp_iso = datetime.datetime.now(datetime.timezone.utc).isoformat()
        return DeviceHealthSnapshot(
            device_id=self.device_id,
            state=DeviceHealthState.HEALTHY,
            cpu_utilization=10, 
            memory_available_gb=3.0,
            battery_percentage=60,
            thermal_warning=False,
            is_charging=True,
            is_connected=True,
            source=DeviceSource.MOCK_PROVIDER,
            timestamp_iso=timestamp_iso
        )
