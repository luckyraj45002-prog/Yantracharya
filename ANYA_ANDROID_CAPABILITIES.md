# Anya Android Capabilities (Phase 10B Blueprint)

This outlines the capabilities that the Anya Agent exposes to Yantracharya Core.

## 1. CALLING
- **Behavior**: Uses platform dialer or TelecomManager to initiate calls.
- **Security**: Must validate phone number formats. Cannot bypass user confirmations if required by policy.

## 2. MESSAGING
- **Behavior**: Uses SmsManager or Intent handoffs to send messages.
- **Security**: Cannot assume 3rd party apps have automation APIs. Uses explicit handoffs if direct SMS is unavailable.

## 3. NOTIFICATIONS
- **Behavior**: Uses NotificationListenerService.
- **Security**: Strictly filtered. Never forwards sensitive content without explicit user opt-in.

## 4. APP_HANDOFF
- **Behavior**: Uses Android Intents (`ACTION_VIEW`, etc.) to deep-link into other apps.
- **Security**: Does not attempt to bypass application security or extract sandboxed data.

## 5. REMINDERS / NOTES / TASK_SYNC
- **Behavior**: Syncs local SQlite DBs or content providers to Yantracharya.
- **Security**: Ensures user data remains predominantly on the phone when possible.
