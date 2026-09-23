# Voice Architecture

Voice is strictly an interface layer (like the CLI), parsing audio to intents/tasks and generating vocal outputs. **It possesses no execution authority.**

## Components
1. **VoiceController**: Central orchestrator for the voice pipeline.
2. **SpeechToTextProvider**: Abstraction for audio-to-text inference (implemented as `MockSTTProvider` for simulation).
3. **TextToSpeechProvider**: Abstraction for text-to-audio synthesis (implemented as `MockTTSProvider` for simulation).

## Flow
Voice Input → `STT` → Text Transcription → Task mapping → Submits Task via IPC → `YantraDaemon` Ingests → Task execution → `TTS` plays status update.
