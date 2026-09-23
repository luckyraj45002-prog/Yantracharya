import unittest
from yantra.device.registry import DeviceRegistry
from yantra.device.health import VirtualDeviceHealthProvider
from yantra.device.router import ResourceRouter
from yantra.device.model import DeviceHealthSnapshot, DeviceHealthState
from yantra.engine.db import init_db
from yantra.autonomy.model import AutonomousTask, AutonomousTaskPolicy, AutonomyLevel, NetworkPolicy, TaskLimits
from yantra.device.estimator import ResourceEstimator

class TestDeviceRouter(unittest.TestCase):
    def setUp(self):
        init_db()
        self.registry = DeviceRegistry()
        self.health = VirtualDeviceHealthProvider()
        self.router = ResourceRouter(self.registry, self.health)
        
    def _create_mock_task(self, caps) -> AutonomousTask:
        limits = TaskLimits()
        policy = AutonomousTaskPolicy(
            level=AutonomyLevel.SCHEDULED_SAFE,
            network=NetworkPolicy.LOCAL_ONLY,
            allowed_workspace=".",
            allowed_tools=[],
            allowed_capabilities=caps,
            limits=limits
        )
        return AutonomousTask(task_id=1, name="Test", description="", policy=policy)

    def test_minimal_task_routing(self):
        # Minimal tasks don't require heavy compute
        task = self._create_mock_task([])
        profile = ResourceEstimator.estimate(task)
        
        # Phone has 12GB RAM, Tablet has 6GB RAM, Laptop has 8GB RAM
        self.health.set_mock_health("sim_phone_01", DeviceHealthSnapshot("sim_phone_01", DeviceHealthState.HEALTHY, 20, 8.0, 90, False, False, True))
        self.health.set_mock_health("sim_laptop_01", DeviceHealthSnapshot("sim_laptop_01", DeviceHealthState.HEALTHY, 20, 4.0, 90, False, False, True))
        self.health.set_mock_health("sim_tablet_01", DeviceHealthSnapshot("sim_tablet_01", DeviceHealthState.HEALTHY, 20, 4.0, 90, False, False, True))
        
        rec = self.router.recommend_device(profile)
        self.assertIsNotNone(rec)
        # Tablet has 6GB RAM, which is the smallest healthy device, so it should be picked for a MINIMAL task.
        self.assertEqual(rec.device_id, "sim_tablet_01")

    def test_heavy_task_routing(self):
        # Heavy tasks demand GPU or heavy_compute
        task = self._create_mock_task(["heavy_compute", "image_generation"])
        profile = ResourceEstimator.estimate(task)
        
        # Laptop doesn't have GPU. Phone does.
        rec = self.router.recommend_device(profile)
        self.assertIsNotNone(rec)
        self.assertEqual(rec.device_id, "sim_phone_01")
        
    def test_degraded_device_routing(self):
        task = self._create_mock_task(["heavy_compute", "image_generation"])
        profile = ResourceEstimator.estimate(task)
        
        # Make phone thermally degraded and constrained
        self.health.set_mock_health("sim_phone_01", DeviceHealthSnapshot("sim_phone_01", DeviceHealthState.CONSTRAINED, 100, 0.1, 10, True, False, True))
        
        # Make tablet degraded but NO thermal warning so it can take heavy task
        self.health.set_mock_health("sim_tablet_01", DeviceHealthSnapshot("sim_tablet_01", DeviceHealthState.DEGRADED, 60, 2.0, 40, False, False, True))
        
        # Tablet has GPU but is just DEGRADED not CONSTRAINED (by default)
        rec = self.router.recommend_device(profile)
        self.assertIsNotNone(rec)
        # It should route to tablet instead of the constrained phone
        self.assertEqual(rec.device_id, "sim_tablet_01")
        
    def test_no_suitable_device(self):
        task = self._create_mock_task(["heavy_compute", "image_generation"])
        profile = ResourceEstimator.estimate(task)
        
        # Force all to UNAVAILABLE
        self.health.set_mock_health("sim_phone_01", DeviceHealthSnapshot("sim_phone_01", DeviceHealthState.UNAVAILABLE, 0, 0, 0, False, False, False))
        self.health.set_mock_health("sim_tablet_01", DeviceHealthSnapshot("sim_tablet_01", DeviceHealthState.UNAVAILABLE, 0, 0, 0, False, False, False))
        self.health.set_mock_health("sim_laptop_01", DeviceHealthSnapshot("sim_laptop_01", DeviceHealthState.UNAVAILABLE, 0, 0, 0, False, False, False))
        
        rec = self.router.recommend_device(profile)
        self.assertIsNone(rec)

if __name__ == '__main__':
    unittest.main()
