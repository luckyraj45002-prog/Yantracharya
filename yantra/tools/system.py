import subprocess
from pathlib import Path
from yantra.core.security import PathSecurity, SecurityError

# Allowlist of safe executables (no shell built-ins like cmd, powershell, bash)
ALLOWED_EXECUTABLES = {"python", "git", "echo", "dir", "ls"}

# Characters commonly used for shell injection or chaining
UNSAFE_CHARS = {"|", "&", ";", ">", "<", "`", "$", "(", ")", "\n"}

def inspect_directory(path: str) -> list[str]:
    safe_path = PathSecurity.resolve_safe_path(path)
    if not safe_path.is_dir():
        raise NotADirectoryError(f"{safe_path} is not a directory")
    
    entries = []
    for entry in safe_path.iterdir():
        entries.append(entry.name)
    return entries

def execute_terminal(executable: str, args: list[str], cwd: str = ".") -> dict:
    if executable not in ALLOWED_EXECUTABLES:
        raise SecurityError(f"Executable '{executable}' is not in the allowlist.")
        
    safe_cwd = PathSecurity.resolve_safe_path(cwd)
    
    # Validate arguments for shell metacharacters
    for arg in args:
        if any(char in arg for char in UNSAFE_CHARS):
            raise SecurityError(f"Unsafe character detected in argument: {arg}")
            
    # Subprocess call with shell=False ensures no arbitrary shell execution
    command = [executable] + args
    try:
        result = subprocess.run(
            command,
            cwd=str(safe_cwd),
            shell=False,
            capture_output=True,
            text=True,
            timeout=10 # strict 10 second timeout
        )
        return {
            "stdout": result.stdout,
            "stderr": result.stderr,
            "returncode": result.returncode
        }
    except subprocess.TimeoutExpired:
        raise TimeoutError("Execution timed out.")
    except Exception as e:
        raise SecurityError(f"Execution failed: {e}")
