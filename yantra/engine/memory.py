import json
from yantra.engine.db import get_connection

class MemoryLayer:
    """
    Phase 16: Memory Layer
    Records task episodes (task description, plan, outcome) to SQLite.
    Recalls past episodes to inject into Lucky's context.
    Memory NEVER changes permissions or bypasses confirmation.
    """
    
    @staticmethod
    def record_episode(task: str, plan: dict, outcome: str):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute(
            '''INSERT INTO episodes (task, plan, outcome) VALUES (?, ?, ?)''',
            (task, json.dumps(plan), outcome)
        )
        conn.commit()
        conn.close()
        
    @staticmethod
    def recall_episodes(query: str, limit: int = 3) -> list[dict]:
        """
        Retrieves recent episodes.
        In a full implementation, this could use vector search against `query`.
        For now, we retrieve the most recent episodes to provide context.
        """
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute(
            '''SELECT * FROM episodes ORDER BY timestamp DESC LIMIT ?''',
            (limit,)
        )
        rows = cursor.fetchall()
        conn.close()
        
        episodes = []
        for row in rows:
            try:
                plan_obj = json.loads(row["plan"])
            except json.JSONDecodeError:
                plan_obj = row["plan"]
                
            episodes.append({
                "task": row["task"],
                "plan": plan_obj,
                "outcome": row["outcome"],
                "timestamp": row["timestamp"]
            })
        return episodes
