# Phase 11 Resource & Compatibility Baseline

## Test Suite Baseline
- **Execution Command**: `python -m unittest tests.test_...`
- **Total Tests**: 67 tests
- **Result**: FAILED (errors=1)
- **Runtime**: 43.419s
- **Defects Detected**:
  - `test_anya_capabilities.py` fails with `ImportError: cannot import name 'AndroidDeviceState' from 'yantra.core.android_permissions'`. This is a regression from Phase 10A when `AndroidDeviceState` was removed.

## CLI Behavior Baseline
- **Command**: `python yantra_cli.py status`
- **Execution Time**: ~2.04 seconds
- **Database Initialization Overhead**: The `init_db()` call on startup currently contributes to this 2-second overhead.

## Daemon & Resource Baseline
- **Memory Overhead**: Idle daemon processes memory footprints are moderate, but Python SQLite and import heavy components add to overhead.
- **Queue/Scheduler**: Idle, no aggressive loop detected.

This baseline is recorded before any Phase 11 production hardening modifications are made.
