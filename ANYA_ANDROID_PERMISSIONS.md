# Anya Android Permissions (Phase 10B Blueprint)

This document describes the dual-gate permission model.

## The Dual-Gate Architecture
1. **Android Permission State**: The actual OS-level permission granted by the user (e.g., `android.permission.CALL_PHONE`).
2. **Yantracharya Authorization**: The logical capability permission assigned inside Yantracharya Core by the owner.

**An action is only executed if BOTH gates allow it, followed by the Confirmation Policy.**

## Mapping
- `CALLING` -> requires `android.permission.CALL_PHONE`
- `MESSAGING` -> requires `android.permission.SEND_SMS`
- `PHONE_STATUS` -> requires `android.permission.READ_EXTERNAL_STORAGE` (or equivalent battery/storage intents)
- `NOTIFICATIONS` -> requires `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE`

Do not treat possession of an Android permission as equivalent to permission from Yantracharya.
