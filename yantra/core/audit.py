from yantra.engine.db import get_connection
from yantra.core.identity import AgentContext

class AuditLogger:
    @staticmethod
    def log_action(agent_context: AgentContext, action: str, target: str, status: str, details: str = ""):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute(
            '''INSERT INTO audit_log (agent_id, action, target, status, details) 
               VALUES (?, ?, ?, ?, ?)''',
            (agent_context.identity.name, action, target, status, details)
        )
        conn.commit()
        conn.close()
        
    @staticmethod
    def get_recent_logs(limit: int = 10):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute(
            '''SELECT timestamp, agent_id, action, target, status, details 
               FROM audit_log ORDER BY timestamp DESC LIMIT ?''',
            (limit,)
        )
        logs = cursor.fetchall()
        conn.close()
        return [dict(log) for log in logs]
