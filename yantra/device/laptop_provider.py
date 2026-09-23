import ctypes
import os
import datetime
from yantra.device.providers import RealDeviceHealthProvider
from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState, DeviceSource

class MEMORYSTATUSEX(ctypes.Structure):
    _fields_ = [
        ("dwLength", ctypes.c_ulong),
        ("dwMemoryLoad", ctypes.c_ulong),
        ("ullTotalPhys", ctypes.c_ulonglong),
        ("ullAvailPhys", ctypes.c_ulonglong),
        ("ullTotalPageFile", ctypes.c_ulonglong),
        ("ullAvailPageFile", ctypes.c_ulonglong),
        ("ullTotalVirtual", ctypes.c_ulonglong),
        ("ullAvailVirtual", ctypes.c_ulonglong),
        ("sullAvailExtendedVirtual", ctypes.c_ulonglong),
    ]

class RealLaptopHealthProvider(RealDeviceHealthProvider):
    def __init__(self, device_id: str = "real_laptop_01"):
        self.device_id = device_id
        
    def _get_available_memory_gb(self) -> float:
        if os.name == 'nt':
            stat = MEMORYSTATUSEX()
            stat.dwLength = ctypes.sizeof(MEMORYSTATUSEX)
            ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(stat))
            return stat.ullAvailPhys / (1024 ** 3)
        return 0.0 # UNAVAILABLE

    def get_real_health(self) -> DeviceHealthSnapshot:
        mem_gb = self._get_available_memory_gb()
        
        # Determine state based on available RAM (heuristic)
        if mem_gb < 1.0:
            state = DeviceHealthState.CONSTRAINED
        elif mem_gb < 2.0:
            state = DeviceHealthState.DEGRADED
        else:
            state = DeviceHealthState.HEALTHY
            
        timestamp_iso = datetime.datetime.now(datetime.timezone.utc).isoformat()
        
        return DeviceHealthSnapshot(
            device_id=self.device_id,
            state=state,
            cpu_utilization=0, # UNAVAILABLE reliably without psutil
            memory_available_gb=round(mem_gb, 2),
            battery_percentage=100, # UNAVAILABLE reliably without external libs
            thermal_warning=False, # UNAVAILABLE
            is_charging=True,
            is_connected=True,
            source=DeviceSource.REAL_LAPTOP,
            timestamp_iso=timestamp_iso
        )
