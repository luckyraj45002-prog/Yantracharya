# Anya Architecture

## Overview
Anya is the mobile (Android) counterpart to Lucky in the Yantracharya ecosystem. The architecture is explicitly decoupled from desktop logic. 

## Python-Side Abstractions (Phase 5)
Currently, because the Android toolchain is missing on the primary laptop, Anya exists as a Python-simulated endpoint to guarantee the architectural foundation.
- **AnyaIdentity**: Represents the mobile agent and its declared capabilities.
- **AndroidDeviceState**: Represents the state of the physical device, including strictly mapped Android permissions (e.g. `android.permission.CALL_PHONE`).
- **CapabilityRouter**: Maps incoming `ACTION_REQUEST`s (via Phase 4 comms) to Capability Adapters, enforcing both Android-side permissions and Yantracharya confirmation boundaries before execution.
- **CapabilityAdapters**: Interface wrapping specific phone behaviors (`CallingAdapter`, `MessagingAdapter`).

## Future Android Deployment
When deployed to a real Android environment, Anya will utilize Kotlin/Java to wrap Android Intents, explicitly requesting runtime permissions and providing a local confirmation UI.
