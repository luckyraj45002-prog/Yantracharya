# Phone Permission Model

## Separation of Concerns
The possession of an Android OS Permission does not grant Yantracharya unconditional execution rights.

**Flow**:
1. *OS Level*: Does `AndroidDeviceState` hold `android.permission.SEND_SMS`? 
   - No -> Abort (ValueError).
   - Yes -> Proceed.
2. *Agent Level*: Does `PermissionEngine` permit `anya_messaging`?
   - Level `EXTERNAL_ACCESS` triggers a Confirmation Provider.
   - User says No -> Abort (ValueError).
   - User says Yes -> Execute.
