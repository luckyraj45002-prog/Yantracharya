# Voice Provider Specification

Any implementation of a voice provider in Yantracharya must strictly adhere to the following abstracts found in `yantra.voice.providers`.

## `SpeechToTextProvider`
- Must accept raw bytes of audio data.
- Must yield a sanitized UTF-8 string representing the transcribed text.
- Errors in transcription should return a clean empty string rather than crashing the runtime.

## `TextToSpeechProvider`
- Must provide a non-blocking `speak(text: str)` implementation to play audio.
- Must provide a `stop()` functionality to abruptly silence playback.
