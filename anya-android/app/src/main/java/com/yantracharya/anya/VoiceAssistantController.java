package com.yantracharya.anya;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Full Hands-Free Voice Assistant Controller for Anya Mobile & Lucky Desktop.
 * Coordinates speech recognition, live command execution via LiveAgentEngine,
 * and spoken audio feedback through TextToSpeech with animated 3D clay neon pulses.
 */
public class VoiceAssistantController {

    public interface VoiceAssistantCallback {
        void onListeningStarted();
        void onSpeechRmsChanged(float rmsdB);
        void onSpeechRecognized(String spokenText);
        void onAgentReply(String replyText);
        void onError(String errorMessage);
        void onListeningFinished();
    }

    private static volatile VoiceAssistantController instance;
    private final Context appContext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private boolean isTtsInitialized = false;
    private boolean isListening = false;
    private ObjectAnimator activePulseAnimator;

    private VoiceAssistantController(Context context) {
        this.appContext = context.getApplicationContext();
        initTts();
    }

    public static VoiceAssistantController getInstance(Context context) {
        if (instance == null) {
            synchronized (VoiceAssistantController.class) {
                if (instance == null) {
                    instance = new VoiceAssistantController(context);
                }
            }
        }
        return instance;
    }

    private void initTts() {
        try {
            tts = new TextToSpeech(appContext, new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        tts.setLanguage(Locale.US);
                        tts.setPitch(1.05f); // Natural clear pitch
                        tts.setSpeechRate(1.0f);
                        isTtsInitialized = true;
                    }
                }
            });
        } catch (Exception ignored) {}
    }

    public boolean isListening() {
        return isListening;
    }

    /**
     * Start listening for voice commands from either Dashboard Hero Orb or Chat Mic Button.
     */
    public void startListening(final Activity activity, final View pulsatingTargetView, final int agentType, final VoiceAssistantCallback callback) {
        if (activity == null || activity.isFinishing()) return;

        // Check permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                activity.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
                Toast.makeText(activity, "Microphone permission required for voice control", Toast.LENGTH_SHORT).show();
                if (callback != null) callback.onError("Microphone permission not granted");
                return;
            }
        }

        if (isListening) {
            stopListening();
            return;
        }

        if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
            Toast.makeText(activity, "Speech recognition service not available on this device", Toast.LENGTH_LONG).show();
            if (callback != null) callback.onError("Speech recognition unavailable");
            return;
        }

        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (speechRecognizer != null) {
                        speechRecognizer.destroy();
                    }
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(activity);

                    // Start clay visual pulse on the mic button / hero orb
                    if (pulsatingTargetView != null) {
                        activePulseAnimator = ClayStyle.startPulseAnimation(pulsatingTargetView);
                    }

                    speechRecognizer.setRecognitionListener(new RecognitionListener() {
                        @Override
                        public void onReadyForSpeech(Bundle params) {
                            isListening = true;
                            if (callback != null) callback.onListeningStarted();
                        }

                        @Override
                        public void onBeginningOfSpeech() {}

                        @Override
                        public void onRmsChanged(float rmsdB) {
                            if (callback != null) callback.onSpeechRmsChanged(rmsdB);
                        }

                        @Override
                        public void onBufferReceived(byte[] buffer) {}

                        @Override
                        public void onEndOfSpeech() {
                            isListening = false;
                            stopPulse(pulsatingTargetView);
                            if (callback != null) callback.onListeningFinished();
                        }

                        @Override
                        public void onError(int error) {
                            isListening = false;
                            stopPulse(pulsatingTargetView);
                            String msg = getSpeechErrorMsg(error);
                            if (callback != null) {
                                callback.onError(msg);
                                callback.onListeningFinished();
                            }
                        }

                        @Override
                        public void onResults(Bundle results) {
                            isListening = false;
                            stopPulse(pulsatingTargetView);
                            if (callback != null) callback.onListeningFinished();

                            ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                            if (matches != null && !matches.isEmpty()) {
                                final String spokenText = matches.get(0);
                                if (callback != null) callback.onSpeechRecognized(spokenText);

                                // Autonomous execution via LiveAgentEngine
                                LiveAgentEngine.getInstance(appContext).executeCommand(spokenText, agentType, new LiveAgentEngine.ExecutionCallback() {
                                    @Override
                                    public void onSuccess(String reply) {
                                        speak(reply);
                                        if (callback != null) callback.onAgentReply(reply);
                                    }

                                    @Override
                                    public void onError(String error) {
                                        String errReply = "Command execution error: " + error;
                                        speak(errReply);
                                        if (callback != null) callback.onError(error);
                                    }
                                });
                            }
                        }

                        @Override
                        public void onPartialResults(Bundle partialResults) {}

                        @Override
                        public void onEvent(int eventType, Bundle params) {}
                    });

                    Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
                    intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
                    intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);

                    speechRecognizer.startListening(intent);

                } catch (Exception e) {
                    isListening = false;
                    stopPulse(pulsatingTargetView);
                    if (callback != null) callback.onError("Failed to start speech recognizer: " + e.getMessage());
                }
            }
        });
    }

    public void stopListening() {
        if (speechRecognizer != null && isListening) {
            try {
                speechRecognizer.stopListening();
            } catch (Exception ignored) {}
            isListening = false;
        }
    }

    /**
     * Speak reply aloud via TextToSpeech.
     */
    public void speak(String text) {
        if (text == null || text.isEmpty()) return;
        // Clean markdown symbols for natural TTS speech
        String cleanText = text.replaceAll("[*#_`•○✓►🔍⚡📋📝🚀🔐📱]", "").trim();
        // If message is very long, speak the first 2 sentences
        if (cleanText.length() > 220) {
            int dot = cleanText.indexOf('.');
            if (dot > 20 && dot < 220) {
                int secondDot = cleanText.indexOf('.', dot + 1);
                if (secondDot > dot && secondDot < 260) {
                    cleanText = cleanText.substring(0, secondDot + 1);
                } else {
                    cleanText = cleanText.substring(0, dot + 1);
                }
            } else {
                cleanText = cleanText.substring(0, 200) + "...";
            }
        }

        if (isTtsInitialized && tts != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "yantra_reply_" + System.currentTimeMillis());
                } else {
                    tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null);
                }
            } catch (Exception ignored) {}
        }
    }

    private void stopPulse(View targetView) {
        if (activePulseAnimator != null) {
            activePulseAnimator.cancel();
            activePulseAnimator = null;
        }
        if (targetView != null) {
            targetView.setScaleX(1.0f);
            targetView.setScaleY(1.0f);
        }
    }

    private String getSpeechErrorMsg(int code) {
        switch (code) {
            case SpeechRecognizer.ERROR_AUDIO: return "Audio recording error";
            case SpeechRecognizer.ERROR_CLIENT: return "Client error";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "Missing permissions";
            case SpeechRecognizer.ERROR_NETWORK: return "Network error";
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "Network timeout";
            case SpeechRecognizer.ERROR_NO_MATCH: return "No speech recognized. Please try again.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "Recognizer busy";
            case SpeechRecognizer.ERROR_SERVER: return "Server error";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "No speech detected";
            default: return "Speech recognition error (" + code + ")";
        }
    }

    public void destroy() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
    }
}
