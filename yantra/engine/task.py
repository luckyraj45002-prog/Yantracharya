from yantra.engine.db import get_connection
import sqlite3

class TaskStatus:
    PENDING = "PENDING"
    IN_PROGRESS = "IN_PROGRESS"
    COMPLETED = "COMPLETED"
    FAILED = "FAILED"
    STOPPED = "STOPPED"
    REVIEW_REQUIRED = "REVIEW_REQUIRED"

class TaskEngine:
    @staticmethod
    def create_task(title: str, description: str = "") -> int:
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute(
            '''INSERT INTO tasks (title, description, status) VALUES (?, ?, ?)''',
            (title, description, TaskStatus.PENDING)
        )
        conn.commit()
        task_id = cursor.lastrowid
        conn.close()
        return task_id
        
    @staticmethod
    def get_task(task_id: int) -> dict | None:
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute('''SELECT * FROM tasks WHERE id = ?''', (task_id,))
        task = cursor.fetchone()
        conn.close()
        return dict(task) if task else None
        
    @staticmethod
    def update_task_status(task_id: int, status: str):
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute(
            '''UPDATE tasks SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?''',
            (status, task_id)
        )
        conn.commit()
        conn.close()
        
    @staticmethod
    def list_tasks(limit: int = 10) -> list[dict]:
        conn = get_connection()
        cursor = conn.cursor()
        cursor.execute('''SELECT * FROM tasks ORDER BY created_at DESC LIMIT ?''', (limit,))
        tasks = cursor.fetchall()
        conn.close()
        return [dict(task) for task in tasks]
