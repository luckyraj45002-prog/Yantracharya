from pathlib import Path
from yantra.core.security import PathSecurity

def read_file(path: str) -> str:
    safe_path = PathSecurity.resolve_safe_path(path)
    with open(safe_path, 'r', encoding='utf-8') as f:
        return f.read()

def write_file(path: str, content: str):
    safe_path = PathSecurity.resolve_safe_path(path)
    with open(safe_path, 'w', encoding='utf-8') as f:
        f.write(content)
