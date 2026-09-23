# Voice Privacy

Voice is inherently a sensitive input modality. The following rules govern privacy in Yantracharya:

1. **No Always-On Recording**: Voice must be explicitly activated by the user. "Always listening" features are strictly disabled by default.
2. **Ephemeral Transcription**: Raw audio data must never be saved locally or persisted in logs unless explicitly authorized by the user for diagnostics. Only the resulting Task representation is committed to the database.
3. **No Automatic Bypasses**: Authenticating via voice does NOT skip the `PermissionEngine` or `ConfirmationProvider`. If an action requires CLI or mobile confirmation, it will still prompt the user regardless of if it was initialized by voice.
