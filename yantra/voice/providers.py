from abc import ABC, abstractmethod
from typing import Optional

class SpeechToTextProvider(ABC):
    @abstractmethod
    def transcribe(self, audio_data: bytes) -> str:
        """Transcribe audio bytes to text."""
        pass

class TextToSpeechProvider(ABC):
    @abstractmethod
    def speak(self, text: str):
        """Synthesize and play audio for text."""
        pass
        
    @abstractmethod
    def stop(self):
        """Stop any current audio playback."""
        pass

class MockSTTProvider(SpeechToTextProvider):
    """Deterministic STT provider for testing."""
    def __init__(self, mock_transcription: str = ""):
        self.mock_transcription = mock_transcription
        
    def transcribe(self, audio_data: bytes) -> str:
        # Simulate processing time
        return self.mock_transcription

class MockTTSProvider(TextToSpeechProvider):
    """Deterministic TTS provider for testing."""
    def __init__(self):
        self.last_spoken = None
        self.is_playing = False
        
    def speak(self, text: str):
        self.last_spoken = text
        self.is_playing = True
        print(f"[Voice] Synthesizing: {text}")
        self.is_playing = False
        
    def stop(self):
        self.is_playing = False
