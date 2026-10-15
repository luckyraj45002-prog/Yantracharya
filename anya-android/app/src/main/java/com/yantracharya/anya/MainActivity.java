package com.yantracharya.anya;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Main Activity host coordinating all 13 screens and states from design/mockups/app-shell-v1.png
 */
public class MainActivity extends Activity {

    public static final int SCREEN_SPLASH = 0;
    public static final int SCREEN_LOGIN = 1;
    public static final int SCREEN_DASHBOARD = 2;
    public static final int SCREEN_LUCKY_CHAT = 3;
    public static final int SCREEN_ANYA_CHAT = 4;
    public static final int SCREEN_TODO = 5;
    public static final int SCREEN_PROJECTS = 6;
    public static final int SCREEN_SKILLS = 7;
    public static final int SCREEN_PROFILE = 8;
    public static final int SCREEN_COMPLIANCE = 9;

    public boolean isComplianceGranted() {
        return getSharedPreferences(ComplianceFlowView.PREF_COMPLIANCE, MODE_PRIVATE)
                .getBoolean(ComplianceFlowView.KEY_MASTER_CONSENT, false);
    }

    private void navigatePostAuth() {
        if (!isComplianceGranted()) {
            showScreen(SCREEN_COMPLIANCE);
        } else {
            showScreen(SCREEN_DASHBOARD);
        }
    }

    private static final int REQ_AUDIO_PERMISSION = 101;

    private FrameLayout rootContainer;
    private FrameLayout screenContainer;
    private FrameLayout overlayContainer;
    private BottomNavBar bottomNavBar;

    private LocalStorage storage;
    private TextToSpeech tts;
    private int currentScreen = SCREEN_SPLASH;

    private ChatView activeChatView;
    private SkillsView skillsView;
    private boolean isSessionRestoring = false;
    private boolean isProcessingOAuth = false;
    private final Handler timeoutHandler = new Handler(Looper.getMainLooper());
    private Runnable oauthTimeoutRunnable = null;
    private static final long OAUTH_TIMEOUT_MS = 120_000L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        storage = new LocalStorage(this);
        SupabaseAuthService.getInstance().init(this);

        // Initialize TextToSpeech engine safely
        try {
            tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        tts.setLanguage(Locale.US);
                    }
                }
            });
        } catch (Exception ignored) {}

        // Root container with dark theme background
        rootContainer = new FrameLayout(this);
        rootContainer.setBackgroundColor(Theme.BG_DARK);
        rootContainer.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Screen content viewport
        screenContainer = new FrameLayout(this);
        LinearLayout.LayoutParams screenParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f);
        screenContainer.setLayoutParams(screenParams);
        mainLayout.addView(screenContainer);

        // Bottom Navigation Bar (5 tabs)
        bottomNavBar = new BottomNavBar(this);
        bottomNavBar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        bottomNavBar.setOnTabSelectedListener(new BottomNavBar.OnTabSelectedListener() {
            @Override
            public void onTabSelected(int tabIndex) {
                switch (tabIndex) {
                    case BottomNavBar.TAB_HOME:
                        showScreen(SCREEN_DASHBOARD);
                        break;
                    case BottomNavBar.TAB_TODO:
                        showScreen(SCREEN_TODO);
                        break;
                    case BottomNavBar.TAB_PROJECTS:
                        showScreen(SCREEN_PROJECTS);
                        break;
                    case BottomNavBar.TAB_SKILLS:
                        showScreen(SCREEN_SKILLS);
                        break;
                    case BottomNavBar.TAB_PROFILE:
                        showScreen(SCREEN_PROFILE);
                        break;
                }
            }
        });
        mainLayout.addView(bottomNavBar);

        rootContainer.addView(mainLayout);

        // Overlay container for modals (Voice Flow, Add Skill)
        overlayContainer = new FrameLayout(this);
        overlayContainer.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        overlayContainer.setVisibility(View.GONE);
        rootContainer.addView(overlayContainer);

        setContentView(rootContainer);

        Uri initialData = (getIntent() != null) ? getIntent().getData() : null;
        if (isOAuthCallback(initialData)) {
            processOAuthCallback(initialData);
        } else {
            // Launch into Splash screen
            showScreen(SCREEN_SPLASH);
        }

        // Trigger silent OTA update check on startup (prompts only when newer commit exists)
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing()) {
                    AppUpdateService.getInstance().checkForUpdate(MainActivity.this, false);
                }
            }
        }, 2500);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && isOAuthCallback(intent.getData())) {
            processOAuthCallback(intent.getData());
        }
    }

    private boolean isOAuthCallback(Uri uri) {
        return uri != null
                && "yantracharya".equalsIgnoreCase(uri.getScheme())
                && "auth".equalsIgnoreCase(uri.getHost())
                && "/callback".equalsIgnoreCase(uri.getPath());
    }

    private void processOAuthCallback(Uri uri) {
        isProcessingOAuth = true;
        currentScreen = SCREEN_SPLASH;
        screenContainer.removeAllViews();
        bottomNavBar.setVisibility(View.GONE);

        TextView loading = new TextView(this);
        loading.setText("Completing Google Sign-In...");
        loading.setTextColor(Theme.TEXT_SECONDARY);
        loading.setTextSize(14f);
        loading.setGravity(Gravity.CENTER);
        screenContainer.addView(loading, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        if (oauthTimeoutRunnable != null) {
            timeoutHandler.removeCallbacks(oauthTimeoutRunnable);
        }
        oauthTimeoutRunnable = new Runnable() {
            @Override
            public void run() {
                if (isProcessingOAuth) {
                    isProcessingOAuth = false;
                    SupabaseAuthService.getInstance().cancelOAuth();
                    if (!isFinishing()) {
                        Toast.makeText(MainActivity.this, "Sign-in expired, try again", Toast.LENGTH_SHORT).show();
                        showScreen(SCREEN_LOGIN);
                    }
                }
            }
        };
        timeoutHandler.postDelayed(oauthTimeoutRunnable, OAUTH_TIMEOUT_MS);

        SupabaseAuthService.getInstance().handleOAuthCallback(uri, new SupabaseAuthService.AuthCallback() {
            @Override
            public void onSuccess(SupabaseAuthService.Session session, String message) {
                if (oauthTimeoutRunnable != null) {
                    timeoutHandler.removeCallbacks(oauthTimeoutRunnable);
                    oauthTimeoutRunnable = null;
                }
                isProcessingOAuth = false;
                storage.setLoggedIn(true);
                storage.setAuthProvider("SUPABASE");
                if (session.userEmail != null && !session.userEmail.isEmpty()) {
                    storage.setUserEmail(session.userEmail);
                }
                if (!isFinishing()) {
                    Toast.makeText(MainActivity.this, "Signed in with Google successfully!", Toast.LENGTH_SHORT).show();
                    navigatePostAuth();
                }
            }

            @Override
            public void onError(SupabaseAuthService.AuthError error) {
                if (oauthTimeoutRunnable != null) {
                    timeoutHandler.removeCallbacks(oauthTimeoutRunnable);
                    oauthTimeoutRunnable = null;
                }
                isProcessingOAuth = false;
                if (!isFinishing()) {
                    Toast.makeText(MainActivity.this, error.message, Toast.LENGTH_LONG).show();
                    showScreen(SCREEN_LOGIN);
                }
            }
        });
    }

    public void showScreen(int screen) {
        this.currentScreen = screen;
        screenContainer.removeAllViews();

        // Control bottom navigation visibility
        boolean showBottomNav = (screen == SCREEN_DASHBOARD || screen == SCREEN_TODO
                || screen == SCREEN_PROJECTS || screen == SCREEN_SKILLS || screen == SCREEN_PROFILE);
        bottomNavBar.setVisibility(showBottomNav ? View.VISIBLE : View.GONE);

        switch (screen) {
            case SCREEN_SPLASH:
                SplashView splashView = new SplashView(this, new SplashView.OnSplashFinishedListener() {
                    @Override
                    public void onSplashFinished() {
                        if ("SUPABASE".equalsIgnoreCase(storage.getAuthProvider())) {
                            runSessionRestore(isComplianceGranted() ? SCREEN_DASHBOARD : SCREEN_COMPLIANCE);
                        } else {
                            if (storage.isLoggedIn()) {
                                navigatePostAuth();
                            } else {
                                showScreen(SCREEN_LOGIN);
                            }
                        }
                    }
                });
                screenContainer.addView(splashView);
                break;

            case SCREEN_LOGIN:
                LoginView loginView = new LoginView(this, storage, new LoginView.OnLoginSuccessListener() {
                    @Override
                    public void onLoginSuccess() {
                        navigatePostAuth();
                    }
                });
                screenContainer.addView(loginView);
                break;

            case SCREEN_DASHBOARD:
                bottomNavBar.setSelectedTab(BottomNavBar.TAB_HOME);
                DashboardView dashboardView = new DashboardView(this, storage, new DashboardView.DashboardNavigationListener() {
                    @Override
                    public void onOpenLuckyChat() {
                        showScreen(SCREEN_LUCKY_CHAT);
                    }

                    @Override
                    public void onOpenAnyaChat() {
                        showScreen(SCREEN_ANYA_CHAT);
                    }

                    @Override
                    public void onNavigateTab(int tabIndex) {
                        bottomNavBar.setSelectedTab(tabIndex);
                        switch (tabIndex) {
                            case BottomNavBar.TAB_HOME:
                                showScreen(SCREEN_DASHBOARD);
                                break;
                            case BottomNavBar.TAB_TODO:
                                showScreen(SCREEN_TODO);
                                break;
                            case BottomNavBar.TAB_PROJECTS:
                                showScreen(SCREEN_PROJECTS);
                                break;
                            case BottomNavBar.TAB_SKILLS:
                                showScreen(SCREEN_SKILLS);
                                break;
                            case BottomNavBar.TAB_PROFILE:
                                showScreen(SCREEN_PROFILE);
                                break;
                        }
                    }
                });
                screenContainer.addView(dashboardView);
                break;

            case SCREEN_LUCKY_CHAT:
                activeChatView = new ChatView(this, ChatView.AGENT_LUCKY, new ChatView.OnChatBackListener() {
                    @Override
                    public void onBackFromChat() {
                        showScreen(SCREEN_DASHBOARD);
                    }

                    @Override
                    public void onRequestVoiceInput() {
                        triggerVoiceFlow();
                    }

                    @Override
                    public void onAgentReply(String replyText) {
                        speakText(replyText);
                    }
                });
                screenContainer.addView(activeChatView);
                break;

            case SCREEN_ANYA_CHAT:
                activeChatView = new ChatView(this, ChatView.AGENT_ANYA, new ChatView.OnChatBackListener() {
                    @Override
                    public void onBackFromChat() {
                        showScreen(SCREEN_DASHBOARD);
                    }

                    @Override
                    public void onRequestVoiceInput() {
                        triggerVoiceFlow();
                    }

                    @Override
                    public void onAgentReply(String replyText) {
                        speakText(replyText);
                    }
                });
                screenContainer.addView(activeChatView);
                break;

            case SCREEN_TODO:
                bottomNavBar.setSelectedTab(BottomNavBar.TAB_TODO);
                TodoView todoView = new TodoView(this, storage, new TodoView.OnBackClickListener() {
                    @Override
                    public void onBackClicked() {
                        showScreen(SCREEN_DASHBOARD);
                    }
                });
                screenContainer.addView(todoView);
                break;

            case SCREEN_PROJECTS:
                bottomNavBar.setSelectedTab(BottomNavBar.TAB_PROJECTS);
                ProjectsView projectsView = new ProjectsView(this, storage, new ProjectsView.OnProjectActionCallback() {
                    @Override
                    public void onAddProject() {
                        Toast.makeText(MainActivity.this, "Add Project (P10c Feature Ready)", Toast.LENGTH_SHORT).show();
                    }
                });
                screenContainer.addView(projectsView);
                break;

            case SCREEN_SKILLS:
                bottomNavBar.setSelectedTab(BottomNavBar.TAB_SKILLS);
                skillsView = new SkillsView(this, storage, new SkillsView.OnSkillsActionListener() {
                    @Override
                    public void onOpenAddSkillModal() {
                        openAddSkillModal();
                    }
                });
                screenContainer.addView(skillsView);
                break;

            case SCREEN_PROFILE:
                bottomNavBar.setSelectedTab(BottomNavBar.TAB_PROFILE);
                ProfileView profileView = new ProfileView(this, storage, new ProfileView.OnProfileActionListener() {
                    @Override
                    public void onSignOut() {
                        SupabaseAuthService.getInstance().signOut();
                        showScreen(SCREEN_LOGIN);
                    }

                    @Override
                    public void onOpenComplianceReview(int initialStep) {
                        bottomNavBar.setVisibility(View.GONE);
                        ComplianceFlowView reviewView = new ComplianceFlowView(MainActivity.this, true, new ComplianceFlowView.OnComplianceListener() {
                            @Override
                            public void onConsentGranted() {
                                showScreen(SCREEN_PROFILE);
                            }

                            @Override
                            public void onDismissReview() {
                                showScreen(SCREEN_PROFILE);
                            }
                        });
                        reviewView.goToStep(initialStep);
                        screenContainer.removeAllViews();
                        screenContainer.addView(reviewView);
                    }
                });
                screenContainer.addView(profileView);
                break;

            case SCREEN_COMPLIANCE:
                bottomNavBar.setVisibility(View.GONE);
                ComplianceFlowView complianceView = new ComplianceFlowView(this, false, new ComplianceFlowView.OnComplianceListener() {
                    @Override
                    public void onConsentGranted() {
                        showScreen(SCREEN_DASHBOARD);
                    }

                    @Override
                    public void onDismissReview() {
                        showScreen(SCREEN_DASHBOARD);
                    }
                });
                screenContainer.addView(complianceView);
                break;
        }
    }

    private void openAddSkillModal() {
        overlayContainer.removeAllViews();
        AddSkillModal modal = new AddSkillModal(this, storage, new AddSkillModal.OnSkillSavedListener() {
            @Override
            public void onSkillSaved() {
                closeOverlay();
                if (skillsView != null) skillsView.refresh();
            }

            @Override
            public void onDismiss() {
                closeOverlay();
            }
        });
        overlayContainer.addView(modal);
        overlayContainer.setVisibility(View.VISIBLE);
    }

    private void triggerVoiceFlow() {
        // Request audio recording permission at runtime if on Android 6.0+ (API 23+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO_PERMISSION);
                return;
            }
        }
        showVoiceFlowOverlay();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_AUDIO_PERMISSION) {
            // Even if denied, gracefully show simulated voice flow with clear notice
            showVoiceFlowOverlay();
        }
    }

    private void showVoiceFlowOverlay() {
        overlayContainer.removeAllViews();
        VoiceFlowOverlay voiceOverlay = new VoiceFlowOverlay(this, new VoiceFlowOverlay.VoiceFlowListener() {
            @Override
            public void onTranscriptionResult(String text) {
                closeOverlay();
                if (activeChatView != null) {
                    activeChatView.insertTranscribedText(text);
                }
            }

            @Override
            public void onDismissVoiceOverlay() {
                closeOverlay();
            }
        });
        overlayContainer.addView(voiceOverlay);
        overlayContainer.setVisibility(View.VISIBLE);
    }

    private void closeOverlay() {
        overlayContainer.removeAllViews();
        overlayContainer.setVisibility(View.GONE);
    }

    @Override
    public void onBackPressed() {
        if (overlayContainer.getVisibility() == View.VISIBLE) {
            closeOverlay();
            return;
        }

        if (currentScreen == SCREEN_COMPLIANCE) {
            if (isComplianceGranted()) {
                showScreen(SCREEN_DASHBOARD);
                return;
            }
            return;
        }

        if (currentScreen == SCREEN_LUCKY_CHAT || currentScreen == SCREEN_ANYA_CHAT
                || currentScreen == SCREEN_TODO || currentScreen == SCREEN_PROJECTS
                || currentScreen == SCREEN_SKILLS || currentScreen == SCREEN_PROFILE) {
            showScreen(SCREEN_DASHBOARD);
            return;
        }

        super.onBackPressed();
    }

    private void speakText(String text) {
        if (tts != null && text != null && !text.isEmpty()) {
            try {
                // Strip markdown formatting for cleaner speech synthesis
                String clean = text.replaceAll("[#*`_~>\\[\\]()]", " ");
                tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "demo_speech_" + System.currentTimeMillis());
            } catch (Exception ignored) {}
        }
    }

    /**
     * P11e: neutral loading state so the UI never claims the user is signed in until the stored
     * session is validated or refreshed. currentScreen stays SPLASH so onResume does not re-enter.
     */
    private void runSessionRestore(final int targetScreen) {
        if (isSessionRestoring) {
            return;
        }
        isSessionRestoring = true;
        currentScreen = SCREEN_SPLASH;
        screenContainer.removeAllViews();
        bottomNavBar.setVisibility(View.GONE);
        TextView loading = new TextView(this);
        loading.setText("Restoring secure session...");
        loading.setTextColor(Theme.TEXT_SECONDARY);
        loading.setTextSize(14f);
        loading.setGravity(Gravity.CENTER);
        screenContainer.addView(loading, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        SupabaseAuthService.getInstance().restoreOrRefresh(this, new SupabaseAuthService.RestoreCallback() {
            @Override
            public void onRestored() {
                isSessionRestoring = false;
                if (!isFinishing()) showScreen(targetScreen);
            }

            @Override
            public void onOfflineRetry(String reason) {
                isSessionRestoring = false;
                if (!isFinishing()) showOfflineRetryScreen(targetScreen, reason);
            }

            @Override
            public void onFailed() {
                isSessionRestoring = false;
                storage.setLoggedIn(false);
                if (!isFinishing()) {
                    Toast.makeText(MainActivity.this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show();
                    showScreen(SCREEN_LOGIN);
                }
            }
        });
    }

    private void showOfflineRetryScreen(final int targetScreen, String reason) {
        currentScreen = SCREEN_SPLASH;
        screenContainer.removeAllViews();
        bottomNavBar.setVisibility(View.GONE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        int pad = Theme.dpToPx(this, 24);
        layout.setPadding(pad, pad, pad, pad);
        layout.setBackgroundColor(Theme.BG_DARK);

        TextView icon = new TextView(this);
        icon.setText("⚡");
        icon.setTextSize(40f);
        icon.setGravity(Gravity.CENTER);
        layout.addView(icon);

        TextView title = new TextView(this);
        title.setText(reason != null && !reason.isEmpty() ? reason : "Can't verify session — Retry");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = Theme.dpToPx(this, 16);
        title.setLayoutParams(titleParams);
        layout.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("You are offline or the server could not be reached.\nYour encrypted session is preserved.");
        subtitle.setTextColor(Theme.TEXT_MUTED);
        subtitle.setTextSize(13f);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subParams.topMargin = Theme.dpToPx(this, 8);
        subParams.bottomMargin = Theme.dpToPx(this, 24);
        subtitle.setLayoutParams(subParams);
        layout.addView(subtitle);

        final Button retryBtn = new Button(this);
        retryBtn.setText("Retry");
        retryBtn.setTextColor(Color.WHITE);
        retryBtn.setBackground(Theme.createCardDrawable(Theme.ACCENT_LUCKY, 0, Theme.dpToPx(this, 12), 0));
        retryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isSessionRestoring) {
                    return;
                }
                retryBtn.setEnabled(false);
                retryBtn.setText("Checking session...");
                runSessionRestore(targetScreen);
            }
        });
        layout.addView(retryBtn);

        TextView signoutOption = new TextView(this);
        signoutOption.setText("Sign In with Another Account");
        signoutOption.setTextColor(Theme.TEXT_SECONDARY);
        signoutOption.setTextSize(13f);
        signoutOption.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams signoutParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        signoutParams.topMargin = Theme.dpToPx(this, 16);
        signoutOption.setLayoutParams(signoutParams);
        signoutOption.setClickable(true);
        signoutOption.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SupabaseAuthService.getInstance().signOut();
                storage.setLoggedIn(false);
                showScreen(SCREEN_LOGIN);
            }
        });
        layout.addView(signoutOption);

        screenContainer.addView(layout, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isProcessingOAuth) {
            SessionStore.PendingPkce pending = SessionStore.getInstance(this).loadPendingPkce();
            if (pending != null) {
                long elapsed = System.currentTimeMillis() - pending.createdAtMs;
                if (elapsed >= OAUTH_TIMEOUT_MS) {
                    SupabaseAuthService.getInstance().cancelOAuth();
                    showScreen(SCREEN_LOGIN);
                    Toast.makeText(this, "Sign-in expired, try again", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
        }
        if (currentScreen != SCREEN_SPLASH && currentScreen != SCREEN_LOGIN
                && "SUPABASE".equalsIgnoreCase(storage.getAuthProvider())
                && SessionStore.getInstance(this).loadSession() == null) {
            // Access token expired/near expiry while backgrounded: one-shot refresh, no polling.
            runSessionRestore(currentScreen);
        }
    }

    @Override
    protected void onDestroy() {
        if (oauthTimeoutRunnable != null) {
            timeoutHandler.removeCallbacks(oauthTimeoutRunnable);
            oauthTimeoutRunnable = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
