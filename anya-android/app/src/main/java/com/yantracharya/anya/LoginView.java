package com.yantracharya.anya;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Area 2: Google Login (Supabase Auth Placeholder) matching design/mockups/app-shell-v1.png
 */
public class LoginView extends LinearLayout {

    public interface OnLoginSuccessListener {
        void onLoginSuccess();
    }

    private final OnLoginSuccessListener listener;
    private final LocalStorage storage;

    public LoginView(Context context, LocalStorage storage, OnLoginSuccessListener listener) {
        super(context);
        this.storage = storage;
        this.listener = listener;
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setBackgroundColor(Theme.BG_DARK);
        setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scrollView = new ScrollView(getContext());
        scrollView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scrollView.setFillViewport(true);

        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int padX = Theme.dpToPx(getContext(), 32);
        int padY = Theme.dpToPx(getContext(), 48);
        content.setPadding(padX, padY, padX, padY);

        // Animated 3D Claymorphic Yantra Neural Orb Logo
        YantraLogoView logo = new YantraLogoView(getContext());
        int logoSize = Theme.dpToPx(getContext(), 96);
        LayoutParams logoParams = new LayoutParams(logoSize, logoSize);
        logoParams.topMargin = Theme.dpToPx(getContext(), 24);
        logoParams.bottomMargin = Theme.dpToPx(getContext(), 16);
        logo.setLayoutParams(logoParams);
        content.addView(logo);

        // Title
        TextView title = new TextView(getContext());
        title.setText("YANTRACHARYA");
        title.setTextColor(Theme.TEXT_PRIMARY);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.1f);
        title.setGravity(Gravity.CENTER);
        content.addView(title);

        // Subtitle
        TextView subtitle = new TextView(getContext());
        subtitle.setText("Sign in to continue");
        subtitle.setTextColor(Theme.TEXT_SECONDARY);
        subtitle.setTextSize(14f);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, Theme.dpToPx(getContext(), 6), 0, Theme.dpToPx(getContext(), 40));
        content.addView(subtitle);

        // Continue with Google Button
        LinearLayout btnGoogle = createButtonContainer(Color.WHITE, 0, Theme.dpToPx(getContext(), 24));
        TextView googleText = new TextView(getContext());
        googleText.setText("G   Continue with Google");
        googleText.setTextColor(Color.parseColor("#1F2937"));
        googleText.setTextSize(15f);
        googleText.setTypeface(Typeface.DEFAULT_BOLD);
        googleText.setGravity(Gravity.CENTER);
        btnGoogle.addView(googleText);
        btnGoogle.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Context context = getContext();
                Activity activity = null;
                while (context instanceof ContextWrapper) {
                    if (context instanceof Activity) {
                        activity = (Activity) context;
                        break;
                    }
                    context = ((ContextWrapper) context).getBaseContext();
                }
                if (activity != null) {
                    SupabaseAuthService.getInstance().startGoogleOAuth(activity);
                }
            }
        });
        content.addView(btnGoogle);

        // "or" divider
        LinearLayout dividerLayout = new LinearLayout(getContext());
        dividerLayout.setOrientation(HORIZONTAL);
        dividerLayout.setGravity(Gravity.CENTER_VERTICAL);
        dividerLayout.setPadding(0, Theme.dpToPx(getContext(), 16), 0, Theme.dpToPx(getContext(), 16));

        View leftLine = new View(getContext());
        leftLine.setLayoutParams(new LayoutParams(0, Theme.dpToPx(getContext(), 1), 1f));
        leftLine.setBackgroundColor(Theme.BORDER_CARD);

        TextView orText = new TextView(getContext());
        orText.setText("or");
        orText.setTextColor(Theme.TEXT_MUTED);
        orText.setTextSize(12f);
        orText.setPadding(Theme.dpToPx(getContext(), 16), 0, Theme.dpToPx(getContext(), 16), 0);

        View rightLine = new View(getContext());
        rightLine.setLayoutParams(new LayoutParams(0, Theme.dpToPx(getContext(), 1), 1f));
        rightLine.setBackgroundColor(Theme.BORDER_CARD);

        dividerLayout.addView(leftLine);
        dividerLayout.addView(orText);
        dividerLayout.addView(rightLine);
        content.addView(dividerLayout);

        // Continue with Email Button (Live Supabase Auth)
        LinearLayout btnEmail = createButtonContainer(Theme.BG_CARD, Theme.BORDER_CARD, Theme.dpToPx(getContext(), 24));
        TextView emailText = new TextView(getContext());
        emailText.setText("✉   Continue with Email");
        emailText.setTextColor(Theme.TEXT_PRIMARY);
        emailText.setTextSize(15f);
        emailText.setGravity(Gravity.CENTER);
        btnEmail.addView(emailText);
        btnEmail.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                showEmailAuthDialog();
            }
        });
        content.addView(btnEmail);

        // Continue in Demo Mode Button (Prominent for P10)
        LinearLayout btnDemo = createButtonContainer(Theme.BG_CARD_ELEVATED, Theme.ACCENT_LUCKY, Theme.dpToPx(getContext(), 24));
        LayoutParams demoParams = (LayoutParams) btnDemo.getLayoutParams();
        demoParams.topMargin = Theme.dpToPx(getContext(), 16);
        btnDemo.setLayoutParams(demoParams);

        TextView demoText = new TextView(getContext());
        demoText.setText("⚡   Continue in Demo Mode");
        demoText.setTextColor(Theme.ACCENT_LUCKY);
        demoText.setTextSize(15f);
        demoText.setTypeface(Typeface.DEFAULT_BOLD);
        demoText.setGravity(Gravity.CENTER);
        btnDemo.addView(demoText);
        btnDemo.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                proceedInDemoMode();
            }
        });
        content.addView(btnDemo);

        // Spacer
        View spacer = new View(getContext());
        spacer.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1.0f));
        content.addView(spacer);

        // Security / Supabase note
        TextView footerNote = new TextView(getContext());
        footerNote.setText("Your data is secured with Supabase\n(Live Auth Available • Demo Mode Supported)");
        footerNote.setTextColor(Theme.TEXT_MUTED);
        footerNote.setTextSize(11f);
        footerNote.setGravity(Gravity.CENTER);
        footerNote.setPadding(0, Theme.dpToPx(getContext(), 32), 0, Theme.dpToPx(getContext(), 8));
        content.addView(footerNote);

        // Visible In-App OTA Update trigger
        TextView updateBtn = new TextView(getContext());
        updateBtn.setText("🔄  Check for Update (" + BuildConfig.GIT_COMMIT_SHA + ")");
        updateBtn.setTextColor(Theme.ACCENT_LUCKY);
        updateBtn.setTextSize(12f);
        updateBtn.setGravity(Gravity.CENTER);
        updateBtn.setPadding(0, 0, 0, Theme.dpToPx(getContext(), 16));
        updateBtn.setClickable(true);
        updateBtn.setFocusable(true);
        updateBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Context ctx = getContext();
                Activity activity = null;
                while (ctx instanceof ContextWrapper) {
                    if (ctx instanceof Activity) {
                        activity = (Activity) ctx;
                        break;
                    }
                    ctx = ((ContextWrapper) ctx).getBaseContext();
                }
                if (activity != null) {
                    AppUpdateService.getInstance().checkForUpdate(activity, true);
                }
            }
        });
        ClayStyle.applyClaySpringTouch(updateBtn);

        scrollView.addView(content);
        addView(scrollView);

        ClayStyle.applyEntranceAnimation(content, 0);
    }

    private LinearLayout createButtonContainer(int bgColor, int strokeColor, float radiusPx) {
        LinearLayout btn = new LinearLayout(getContext());
        btn.setOrientation(HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        int padY = Theme.dpToPx(getContext(), 14);
        btn.setPadding(0, padY, 0, padY);
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = Theme.dpToPx(getContext(), 8);
        btn.setLayoutParams(params);
        btn.setBackground(ClayStyle.createClayButton(getContext(), bgColor, ClayStyle.darkenColor(bgColor, 0.22f), 24));
        ClayStyle.applyClaySpringTouch(btn);
        return btn;
    }

    private void showEmailAuthDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle("Supabase Authentication");

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dpToPx(getContext(), 20);
        layout.setPadding(pad, pad, pad, pad);

        final android.widget.EditText emailInput = new android.widget.EditText(getContext());
        emailInput.setHint("Email address");
        emailInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setTextColor(Theme.TEXT_PRIMARY);
        emailInput.setHintTextColor(Theme.TEXT_MUTED);
        layout.addView(emailInput);

        final android.widget.EditText passwordInput = new android.widget.EditText(getContext());
        passwordInput.setHint("Password");
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setTextColor(Theme.TEXT_PRIMARY);
        passwordInput.setHintTextColor(Theme.TEXT_MUTED);
        LayoutParams passParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        passParams.topMargin = Theme.dpToPx(getContext(), 12);
        passwordInput.setLayoutParams(passParams);
        layout.addView(passwordInput);

        final TextView statusText = new TextView(getContext());
        statusText.setTextSize(12f);
        statusText.setVisibility(View.GONE);
        LayoutParams statusParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = Theme.dpToPx(getContext(), 12);
        statusText.setLayoutParams(statusParams);
        layout.addView(statusText);

        builder.setView(layout);
        builder.setPositiveButton("Sign In", null);
        builder.setNeutralButton("Sign Up", null);
        builder.setNegativeButton("Cancel", null);

        final AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailInput.getText().toString();
                String pass = passwordInput.getText().toString();
                statusText.setVisibility(View.VISIBLE);
                statusText.setTextColor(Theme.TEXT_SECONDARY);
                statusText.setText("Signing in with Supabase...");

                SupabaseAuthService.getInstance().signIn(email, pass, new SupabaseAuthService.AuthCallback() {
                    @Override
                    public void onSuccess(SupabaseAuthService.Session session, String message) {
                        storage.setLoggedIn(true);
                        storage.setAuthProvider("SUPABASE");
                        if (session.userEmail != null && !session.userEmail.isEmpty()) {
                            storage.setUserEmail(session.userEmail);
                        }
                        dialog.dismiss();
                        if (listener != null) {
                            listener.onLoginSuccess();
                        }
                    }

                    @Override
                    public void onError(SupabaseAuthService.AuthError error) {
                        statusText.setVisibility(View.VISIBLE);
                        statusText.setTextColor(Color.parseColor("#EF4444"));
                        statusText.setText(error.message);
                    }
                });
            }
        });

        dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailInput.getText().toString();
                String pass = passwordInput.getText().toString();
                statusText.setVisibility(View.VISIBLE);
                statusText.setTextColor(Theme.TEXT_SECONDARY);
                statusText.setText("Creating account on Supabase...");

                SupabaseAuthService.getInstance().signUp(email, pass, new SupabaseAuthService.AuthCallback() {
                    @Override
                    public void onSuccess(SupabaseAuthService.Session session, String message) {
                        storage.setLoggedIn(true);
                        storage.setAuthProvider("SUPABASE");
                        if (session.userEmail != null && !session.userEmail.isEmpty()) {
                            storage.setUserEmail(session.userEmail);
                        }
                        dialog.dismiss();
                        if (listener != null) {
                            listener.onLoginSuccess();
                        }
                    }

                    @Override
                    public void onError(SupabaseAuthService.AuthError error) {
                        statusText.setVisibility(View.VISIBLE);
                        if (error.type == SupabaseAuthService.AuthErrorType.EMAIL_CONFIRMATION_REQUIRED) {
                            statusText.setTextColor(Color.parseColor("#10B981")); // Green
                        } else {
                            statusText.setTextColor(Color.parseColor("#EF4444")); // Red
                        }
                        statusText.setText(error.message);
                    }
                });
            }
        });
    }


    private void proceedInDemoMode() {
        storage.setLoggedIn(true);
        storage.setAuthProvider("DEMO");
        if (listener != null) {
            listener.onLoginSuccess();
        }
    }
}

