from typing import Optional
from yantra.voice.providers import SpeechToTextProvider, TextToSpeechProvider
from yantra.engine.task import TaskEngine
from yantra.daemon.ipc import DaemonClient, DaemonProtocol

class VoiceController:
    """
    Input orchestration for Voice. 
    Voice strictly acts as an interface parsing audio to intents/tasks.
    It has no execution authority.
    """
    def __init__(self, stt: SpeechToTextProvider, tts: TextToSpeechProvider, daemon_client: Optional[DaemonClient] = None):
        self.stt = stt
        self.tts = tts
        self.daemon_client = daemon_client or DaemonClient(secret=b"yantra_ipc_secret")
        self.is_active = False
        
    def activate(self):
        self.is_active = True
        
    def deactivate(self):
        self.is_active = False
        self.tts.stop()
        
    def handle_voice_input(self, audio_data: bytes) -> bool:
        """
        Receives raw audio, transcribes it, and routes it to the daemon.
        Returns True if successful.
        """
        if not self.is_active:
            return False
            
        transcription = self.stt.transcribe(audio_data)
        if not transcription:
            self.tts.speak("I didn't catch that.")
            return False
            
        # Parse intent (Simulated here. In reality, would involve intent classification)
        title = f"Voice Request: {transcription[:30]}..."
        task_id = TaskEngine.create_task(title=title, description=transcription)
        
        try:
            self.daemon_client.connect()
            resp = self.daemon_client.send_request(DaemonProtocol.SUBMIT_TASK, {"task_id": task_id})
            if resp.get("type") == DaemonProtocol.RESPONSE and resp.get("payload", {}).get("enqueued"):
                self.tts.speak("Got it. I'm working on it.")
                return True
            else:
                self.tts.speak("I couldn't submit your request right now.")
                return False
        except Exception as e:
            self.tts.speak("The daemon is unavailable.")
            return False
        finally:
            self.daemon_client.disconnect()
