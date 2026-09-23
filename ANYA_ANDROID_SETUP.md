# Anya Android Setup (Phase 10B Blueprint)

This document outlines the setup requirements for developing the real Anya Android application when the environment permits.

## Toolchain Requirements
- **JDK (Java Development Kit)**: Minimum version 17 recommended.
- **Android SDK**: API level 33+ target.
- **Gradle**: For building the Android project.
- **ADB (Android Debug Bridge)**: For deployment to physical test devices.

*(Note: In Phase 10A, these tools are deliberately absent to comply with resource constraints. DO NOT install them automatically.)*

## Project Structure (Future)
The Android project will reside in a separate repository or a dedicated `/android` module.
It will feature:
- A foreground Service for maintaining the secure communication link.
- A minimal setup Activity for pairing.
- Broadcast Receivers for Notification Access and App Handoff intents.
