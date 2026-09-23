# Anya Security Boundary

1. **No Desktop Access**: Anya cannot execute arbitrary Python or Desktop OS commands. Anya only answers specific pre-defined capabilities.
2. **Double-Gating**: To perform an action like Calling, Anya must possess the Android `CALL_PHONE` permission AND pass the Yantracharya Permission Engine (which prompts for external access confirmation).
3. **No Silent Monitoring**: Sensitive notifications are blocked by the `NotificationAdapter`.
4. **No Arbitrary Commands**: Incoming payloads are strictly bound to `CapabilityCategory` enums.
