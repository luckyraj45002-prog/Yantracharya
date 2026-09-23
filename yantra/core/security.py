from pathlib import Path
from yantra.config import ALLOWLISTED_WORKSPACES
import os

class SecurityError(Exception):
    pass

class PathSecurity:
    @staticmethod
    def resolve_safe_path(target_path: str | Path) -> Path:
        """
        Resolve a path and ensure it does not traverse outside allowlisted workspaces.
        Raises SecurityError if it's unsafe.
        """
        try:
            # resolve() will resolve symlinks and '..' and return an absolute path
            resolved = Path(target_path).resolve()
        except Exception as e:
            raise SecurityError(f"Invalid path format: {e}")
            
        for allowlisted in ALLOWLISTED_WORKSPACES:
            try:
                # is_relative_to is Python 3.9+
                if resolved.is_relative_to(allowlisted):
                    return resolved
            except ValueError:
                pass
                
        raise SecurityError(f"Path traversal or unauthorized workspace access detected: {resolved}")
