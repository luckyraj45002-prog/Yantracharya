package com.yantracharya.anya;

import android.app.AlertDialog;
import android.content.Context;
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

        // Logo
        SplashView.LogoView logo = new SplashView.LogoView(getContext());
        int logoSize = Theme.dpToPx(getContext(), 90);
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
                showP11AuthPendingDialog("Google");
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

        // Continue with Email Button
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
                showP11AuthPendingDialog("Email");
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
        footerNote.setText("Your data is secured with Supabase\n(Demo Mode • No external credentials required)");
        footerNote.setTextColor(Theme.TEXT_MUTED);
        footerNote.setTextSize(11f);
        footerNote.setGravity(Gravity.CENTER);
        footerNote.setPadding(0, Theme.dpToPx(getContext(), 32), 0, Theme.dpToPx(getContext(), 16));
        content.addView(footerNote);

        scrollView.addView(content);
        addView(scrollView);
    }

    private LinearLayout createButtonContainer(int bgColor, int strokeColor, float radiusPx) {
        LinearLayout btn = new LinearLayout(getContext());
        btn.setOrientation(HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        int padY = Theme.dpToPx(getContext(), 14);
        btn.setPadding(0, padY, 0, padY);
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        btn.setLayoutParams(params);
        btn.setBackground(Theme.createCardDrawable(bgColor, strokeColor, radiusPx, strokeColor != 0 ? 2 : 0));
        btn.setClickable(true);
        btn.setFocusable(true);
        return btn;
    }

    private void showP11AuthPendingDialog(String providerName) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert);
        builder.setTitle(providerName + " Authentication Pending");
        builder.setMessage(providerName + " authentication with live Supabase credentials is queued for Phase 11 configuration.\n\nWould you like to explore the full UI in Demo Mode now?");
        builder.setPositiveButton("Continue in Demo Mode", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                proceedInDemoMode();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void proceedInDemoMode() {
        storage.setLoggedIn(true);
        if (listener != null) {
            listener.onLoginSuccess();
        }
    }
}
