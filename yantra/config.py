import os
from pathlib import Path

# Base workspace path
BASE_DIR = Path(__file__).parent.parent
DB_PATH = BASE_DIR / "yantracharya.db"

# The only allowlisted workspaces Yantracharya is allowed to access
# Initially just the current workspace itself for phase 1.
ALLOWLISTED_WORKSPACES = [
    BASE_DIR.resolve()
]
