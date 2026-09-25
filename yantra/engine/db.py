import sqlite3
from pathlib import Path
from yantra.config import DB_PATH

def get_connection() -> sqlite3.Connection:
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn

def init_db():
    conn = get_connection()
    cursor = conn.cursor()
    
    # Create tasks table
    cursor.execute('''
        CREATE TABLE IF NOT EXISTS tasks (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            description TEXT,
            status TEXT NOT NULL,
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
            updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
        )
    ''')
    
    # Create audit_log table
    cursor.execute('''
        CREATE TABLE IF NOT EXISTS audit_log (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,
            agent_id TEXT,
            action TEXT,
            target TEXT,
            status TEXT,
            details TEXT
        )
    ''')
    
    # Phase 8: Autonomous Scheduling & Runs
    cursor.execute('''
        CREATE TABLE IF NOT EXISTS schedules (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            description TEXT,
            schedule_type TEXT NOT NULL,
            schedule_expression TEXT NOT NULL,
            autonomy_level INTEGER NOT NULL,
            network_policy TEXT NOT NULL,
            enabled BOOLEAN DEFAULT 1,
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
            next_run DATETIME,
            last_run DATETIME,
            policy_json TEXT
        )
    ''')
    
    cursor.execute('''
        CREATE TABLE IF NOT EXISTS autonomous_runs (
            run_id TEXT PRIMARY KEY,
            schedule_id INTEGER,
            status TEXT NOT NULL,
            device_id TEXT,
            start_time DATETIME DEFAULT CURRENT_TIMESTAMP,
            end_time DATETIME,
            report_json TEXT
        )
    ''')

    # Phase 8 & 9: Devices
    cursor.execute('''
        CREATE TABLE IF NOT EXISTS devices (
            device_id TEXT PRIMARY KEY,
            device_name TEXT NOT NULL,
            device_role TEXT NOT NULL,
            device_type TEXT NOT NULL,
            is_simulated BOOLEAN NOT NULL,
            capabilities_json TEXT,
            trust_state TEXT DEFAULT 'DISCOVERED',
            protocol_version TEXT DEFAULT '1.0',
            pairing_key TEXT,
            last_seen DATETIME DEFAULT CURRENT_TIMESTAMP
        )
    ''')
    
    # Simple migration for existing DB
    try:
        cursor.execute("ALTER TABLE devices ADD COLUMN trust_state TEXT DEFAULT 'DISCOVERED'")
        cursor.execute("ALTER TABLE devices ADD COLUMN protocol_version TEXT DEFAULT '1.0'")
        cursor.execute("ALTER TABLE devices ADD COLUMN pairing_key TEXT")
    except sqlite3.OperationalError:
        pass # Columns probably exist

    cursor.execute('''
        CREATE TABLE IF NOT EXISTS device_health_snapshots (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            device_id TEXT NOT NULL,
            timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,
            health_state TEXT NOT NULL,
            source TEXT DEFAULT 'SIMULATED',
            snapshot_json TEXT
        )
    ''')
    
    try:
        cursor.execute("ALTER TABLE device_health_snapshots ADD COLUMN source TEXT DEFAULT 'SIMULATED'")
    except sqlite3.OperationalError:
        pass
    
    # Phase 16: Memory Layer (Episodes)
    cursor.execute('''
        CREATE TABLE IF NOT EXISTS episodes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            task TEXT NOT NULL,
            plan TEXT NOT NULL,
            outcome TEXT NOT NULL,
            timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
        )
    ''')
    
    conn.commit()
    conn.close()
