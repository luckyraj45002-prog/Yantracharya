import unittest
from datetime import datetime, timezone, timedelta
from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState, DeviceSource, DeviceCapabilityProfile, YantraDevice, DeviceTrustState
from yantra.device.health import HealthFreshnessPolicy
from yantra.device.router import ResourceRouter
from yantra.autonomy.model import ResourceProfile, ExecutionClass
from yantra.device.registry import DeviceRegistry
from yantra.core.credentials import ProtectedCredential
from yantra.engine.db import init_db

class MockHealthProvider:
    def __init__(self):
        self.healths = {}
    def get_health(self, device_id):
        from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState
        if device_id in self.healths:
            return self.healths[device_id]
        return DeviceHealthSnapshot(
            device_id=device_id, state=DeviceHealthState.UNAVAILABLE, cpu_utilization=0, 
            memory_available_gb=0, battery_percentage=0, thermal_warning=False,
            is_charging=False, is_connected=False,
            timestamp_iso="2026-01-01T00:00:00"
        )

class TestRealProviders(unittest.TestCase):
    def setUp(self):
        init_db()
        self.registry = DeviceRegistry()
        self.health_provider = MockHealthProvider()
        self.freshness = HealthFreshnessPolicy(minimal_sec=300, medium_sec=60, heavy_sec=15)
        self.router = ResourceRouter(self.registry, self.health_provider, self.freshness)
        
        # Setup a real device in the registry
        caps = DeviceCapabilityProfile(memory_gb=8, has_gpu=True)
        self.registry.register_device("real_test_01", "Test Real", "EXECUTOR", "PHONE", False, caps)

    def test_freshness_by_execution_class(self):
        # 30 seconds ago
        stale_time = (datetime.now(timezone.utc) - timedelta(seconds=30)).isoformat()
        snap = DeviceHealthSnapshot(
            device_id="real_test_01", state=DeviceHealthState.HEALTHY, cpu_utilization=10, 
            memory_available_gb=4.0, battery_percentage=100, thermal_warning=False,
            is_charging=True, is_connected=True, source=DeviceSource.REAL_ANDROID,
            timestamp_iso=stale_time
        )
        
        # Fresh for MINIMAL (300s limit)
        self.assertTrue(self.freshness.is_fresh(snap, ExecutionClass.MINIMAL))
        # Fresh for MEDIUM (60s limit)
        self.assertTrue(self.freshness.is_fresh(snap, ExecutionClass.MEDIUM))
        # Stale for HEAVY (15s limit)
        self.assertFalse(self.freshness.is_fresh(snap, ExecutionClass.HEAVY))

    def test_stale_heavy_device_rejection(self):
        self.registry.approve("real_test_01")
        stale_time = (datetime.now(timezone.utc) - timedelta(seconds=30)).isoformat()
        snap = DeviceHealthSnapshot(
            device_id="real_test_01", state=DeviceHealthState.HEALTHY, cpu_utilization=10, 
            memory_available_gb=4.0, battery_percentage=100, thermal_warning=False,
            is_charging=True, is_connected=True, source=DeviceSource.REAL_ANDROID,
            timestamp_iso=stale_time
        )
        self.health_provider.healths["real_test_01"] = snap
        
        profile = ResourceProfile(execution_class=ExecutionClass.HEAVY, cpu_level=1, memory_level=1, gpu_required=True, npu_required=False, network_required=False, storage_required=False, estimated_runtime_sec=0)
        
        # Should be rejected because it's stale for HEAVY
        rec = self.router.recommend_device(profile)
        self.assertIsNone(rec)

    def test_protected_credential_handling_and_redaction(self):
        cred = ProtectedCredential("super_secret_key")
        self.assertEqual(cred.get_raw_secret_unsafe(), "super_secret_key")
        
        # Ensure it's redacted in standard output
        self.assertIn("<REDACTED_CREDENTIAL>", str(cred))
        self.assertIn("<REDACTED_CREDENTIAL>", repr(cred))
        
        # Test serialization doesn't leak
        self.assertNotIn("super_secret_key", str(cred.to_dict()))

    def test_simulated_vs_real_trust_isolation(self):
        # real_test_01 is DISCOVERED, shouldn't be routed
        snap = DeviceHealthSnapshot(
            device_id="real_test_01", state=DeviceHealthState.HEALTHY, cpu_utilization=10, 
            memory_available_gb=4.0, battery_percentage=100, thermal_warning=False,
            is_charging=True, is_connected=True, source=DeviceSource.REAL_ANDROID,
            timestamp_iso=datetime.now(timezone.utc).isoformat()
        )
        self.health_provider.healths["real_test_01"] = snap
        
        profile = ResourceProfile(execution_class=ExecutionClass.MINIMAL, cpu_level=1, memory_level=1, gpu_required=False, npu_required=False, network_required=False, storage_required=False, estimated_runtime_sec=0)
        rec = self.router.recommend_device(profile)
        self.assertIsNone(rec) # Rejected due to DISCOVERED trust state
        
        # Approve it
        self.registry.approve("real_test_01")
        rec = self.router.recommend_device(profile)
        self.assertEqual(rec.device_id, "real_test_01")
        
    def test_revoked_device(self):
        self.registry.approve("real_test_01")
        self.registry.revoke("real_test_01")
        
        snap = DeviceHealthSnapshot(
            device_id="real_test_01", state=DeviceHealthState.HEALTHY, cpu_utilization=10, 
            memory_available_gb=4.0, battery_percentage=100, thermal_warning=False,
            is_charging=True, is_connected=True, source=DeviceSource.REAL_ANDROID,
            timestamp_iso=datetime.now(timezone.utc).isoformat()
        )
        self.health_provider.healths["real_test_01"] = snap
        
        profile = ResourceProfile(execution_class=ExecutionClass.MINIMAL, cpu_level=1, memory_level=1, gpu_required=False, npu_required=False, network_required=False, storage_required=False, estimated_runtime_sec=0)
        rec = self.router.recommend_device(profile)
        self.assertIsNone(rec) # Revoked devices cannot execute
        
if __name__ == '__main__':
    unittest.main()
