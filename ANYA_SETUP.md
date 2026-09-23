# Anya Setup Guide

> **Note**: Phase 5 implemented the Python-side abstractions for Anya due to a missing Android toolchain on the primary laptop. 
> To test Anya currently, run the local socket simulation:
> `python yantra_cli.py agent simulate-comm`

## Future Real Android Setup
When the Android SDK / Studio is available:
1. Build the APK.
2. Sideload via ADB.
3. Grant required Runtime Permissions via Android Settings.
4. Pair securely via Local Socket / Wi-Fi handshake.
