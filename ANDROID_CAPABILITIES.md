# Android Capabilities

## Core Adapters
- **Calling**: Requests `CALL_PHONE`. Validates numbers, requires explicit User Confirmation.
- **Messaging**: Requests `SEND_SMS`. Prevents duplicate sending and invalid recipients. Requires explicit User Confirmation.
- **Notifications**: Requests `POST_NOTIFICATIONS`. Safely exposes non-sensitive notifications; denies sensitive requests.
- **App Handoff**: Handoffs to generic intents. Restricts blacklisted/sensitive apps.
- **Task Sync**: Safely syncs task states between Lucky and Anya.
