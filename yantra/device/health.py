import json
from abc import ABC, abstractmethod
from typing import Dict, Optional
from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState
from yantra.engine.db import get_connection
from yantra.autonomy.model import ExecutionClass
from datetime import datetime, timezone
import json

class HealthFreshnessPolicy:
    """Configurable freshness thresholds (in seconds) based on execution class."""
    def __init__(self, minimal_sec: int = 300, medium_sec: int = 60, heavy_sec: int = 15):
        self.thresholds = {
            ExecutionClass.MINIMAL: minimal_sec,
            ExecutionClass.MEDIUM: medium_sec,
            ExecutionClass.HEAVY: heavy_sec
        }

    def is_fresh(self, snapshot: DeviceHealthSnapshot, execution_class: ExecutionClass) -> bool:
        if not snapshot.timestamp_iso:
            return True # Assume fresh if missing for backward compat / simulation
            
        try:
            # We assume ISO format with UTC Z or offset
            snap_time = datetime.fromisoformat(snapshot.timestamp_iso.replace('Z', '+00:00'))
            now = datetime.now(timezone.utc)
            age_sec = (now - snap_time).total_seconds()
            return age_sec <= self.thresholds.get(execution_class, 60)
        except ValueError:
            return False

class DeviceHealthProvider(ABC):
    @abstractmethod
    def get_health(self, device_id: str) -> DeviceHealthSnapshot:
        pass
        
class VirtualDeviceHealthProvider(DeviceHealthProvider):
    """
    Phase 8 Simulation Provider for deterministic health states without requiring psutil.
    """
    def __init__(self):
        # Allow tests to override health dynamically
        self.mock_health_overrides: Dict[str, DeviceHealthSnapshot] = {}
        
    def set_mock_health(self, device_id: str, snapshot: DeviceHealthSnapshot):
        self.mock_health_overrides[device_id] = snapshot

    def get_health(self, device_id: str) -> DeviceHealthSnapshot:
        if device_id in self.mock_health_overrides:
            snap = self.mock_health_overrides[device_id]
            self._persist_snapshot(snap)
            return snap
            
        # Default Baseline Assumptions for Simulation
        if "laptop" in device_id.lower():
            # Laptop is assumed constrained in our test bed
            snap = DeviceHealthSnapshot(device_id, DeviceHealthState.CONSTRAINED, 85, 1.5, 100, False, True, True)
        elif "phone" in device_id.lower():
            # Phone is healthy
            snap = DeviceHealthSnapshot(device_id, DeviceHealthState.HEALTHY, 20, 8.0, 90, False, False, True)
        elif "tablet" in device_id.lower():
            # Tablet is degraded
            snap = DeviceHealthSnapshot(device_id, DeviceHealthState.DEGRADED, 60, 2.0, 40, True, False, True)
        else:
            snap = DeviceHealthSnapshot(device_id, DeviceHealthState.UNAVAILABLE, 0, 0, 0, False, False, False)
            
        self._persist_snapshot(snap)
        return snap
        
    def _persist_snapshot(self, snapshot: DeviceHealthSnapshot):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute('''
            INSERT INTO device_health_snapshots (device_id, health_state, snapshot_json)
            VALUES (?, ?, ?)
        ''', (snapshot.device_id, snapshot.state.value, json.dumps({
            "cpu": snapshot.cpu_utilization,
            "ram": snapshot.memory_available_gb,
            "bat": snapshot.battery_percentage,
            "therm": snapshot.thermal_warning
        })))
        conn.commit()
        conn.close()
