import json
from typing import Dict, List, Optional
from yantra.engine.db import get_connection
from yantra.device.model import YantraDevice, DeviceCapabilityProfile, DeviceTrustState
from yantra.core.credentials import ProtectedCredential

class DeviceRegistry:
    def __init__(self):
        self._seed_simulated_devices()
        
    def _seed_simulated_devices(self):
        """Inject Phase 8 simulated hardware profiles"""
        conn = get_connection()
        cursor = conn.cursor()
        
        simulated_devices = [
            ("sim_laptop_01", "Simulated Laptop", "ORCHESTRATOR", "LAPTOP", 1, json.dumps({
                "has_gpu": False, "has_npu": False, "memory_gb": 8, "can_voice": True, "can_phone": False
            }), DeviceTrustState.APPROVED.value),
            ("sim_phone_01", "Simulated Anya Phone", "EXECUTOR", "PHONE", 1, json.dumps({
                "has_gpu": True, "has_npu": True, "memory_gb": 12, "can_voice": True, "can_phone": True
            }), DeviceTrustState.APPROVED.value),
            ("sim_tablet_01", "Simulated Tablet", "EXECUTOR", "TABLET", 1, json.dumps({
                "has_gpu": True, "has_npu": False, "memory_gb": 6, "can_voice": False, "can_phone": False
            }), DeviceTrustState.APPROVED.value)
        ]
        
        for dev in simulated_devices:
            cursor.execute('''
                INSERT OR IGNORE INTO devices (device_id, device_name, device_role, device_type, is_simulated, capabilities_json, trust_state)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            ''', dev)
            
        conn.commit()
        conn.close()

    def list_devices(self) -> List[YantraDevice]:
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute("SELECT * FROM devices")
        rows = cursor.fetchall()
        conn.close()
        
        out = []
        for r in rows:
            cap_dict = json.loads(r['capabilities_json'] or "{}")
            caps = DeviceCapabilityProfile(**cap_dict)
            dev = YantraDevice(
                device_id=r['device_id'],
                name=r['device_name'],
                role=r['device_role'],
                device_type=r['device_type'],
                is_simulated=bool(r['is_simulated']),
                capabilities=caps,
                trust_state=DeviceTrustState(r['trust_state'] if r['trust_state'] else 'DISCOVERED'),
                protocol_version=r['protocol_version'] if r['protocol_version'] else '1.0',
                pairing_key=ProtectedCredential(r['pairing_key']) if r['pairing_key'] else None
            )
            out.append(dev)
        return out
        
    def get_device(self, device_id: str) -> Optional[YantraDevice]:
        for d in self.list_devices():
            if d.device_id == device_id:
                return d
        return None

    def register_device(self, device_id: str, name: str, role: str, device_type: str, is_simulated: bool, caps: DeviceCapabilityProfile):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute('''
            INSERT OR REPLACE INTO devices (device_id, device_name, device_role, device_type, is_simulated, capabilities_json, trust_state)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        ''', (device_id, name, role, device_type, is_simulated, json.dumps(caps.__dict__), DeviceTrustState.DISCOVERED.value))
        conn.commit()
        conn.close()
        
    def _update_trust_state(self, device_id: str, state: DeviceTrustState):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute("UPDATE devices SET trust_state = ? WHERE device_id = ?", (state.value, device_id))
        conn.commit()
        conn.close()

    def approve(self, device_id: str):
        self._update_trust_state(device_id, DeviceTrustState.APPROVED)
        
    def revoke(self, device_id: str):
        self._update_trust_state(device_id, DeviceTrustState.REVOKED)
        
    def unpair(self, device_id: str):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute("UPDATE devices SET pairing_key = NULL, trust_state = ? WHERE device_id = ?", 
                       (DeviceTrustState.DISCONNECTED.value, device_id))
        conn.commit()
        conn.close()
        
    def pair(self, device_id: str, pairing_key: ProtectedCredential):
        conn = get_connection()
        cursor = conn.cursor()
        # Explicitly use get_raw_secret_unsafe ONLY for db persistence.
        cursor.execute("UPDATE devices SET pairing_key = ?, trust_state = ? WHERE device_id = ?", 
                       (pairing_key.get_raw_secret_unsafe(), DeviceTrustState.PENDING_APPROVAL.value, device_id))
        conn.commit()
        conn.close()
