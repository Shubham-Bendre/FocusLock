package com.focuslock.app.auth;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import com.focuslock.app.MainActivity;
import com.focuslock.app.parental.ui.ChildDashboardActivity;
import com.focuslock.app.parental.ui.ParentDashboardActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AuthActivity extends Activity {
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private EditText nameInput, emailInput, passwordInput;
    private Spinner roleSpinner;
    private TextView title, subtitle, modeSwitch, forgotPassword;
    private Button submit;
    private boolean registerMode = false;
    private boolean busy = false;
    private final String[] roleLabels = {"Personal / Self-Control", "Parent", "Child"};
    private final String[] roleValues = {"PERSONAL", "PARENT", "CHILD"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(243,240,232));
        getWindow().setNavigationBarColor(Color.rgb(243,240,232));
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        if (auth.getCurrentUser() != null) {
            loadProfileAndRoute(auth.getCurrentUser().getUid());
            return;
        }
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xffF3F0E8);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(26), dp(34), dp(26), dp(28));
        scroll.addView(page);
        setContentView(scroll);

        TextView logo = text("◒  FOCUSLOCK", 23, 0xff75836D, true);
        page.addView(logo);
        addSpace(page, 36);
        title = text("Welcome back", 30, 0xff252820, true);
        page.addView(title);
        subtitle = text("Sign in to continue your focus journey.", 14, 0xff74766D, false);
        subtitle.setPadding(0, dp(8), 0, dp(24));
        page.addView(subtitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(20), dp(18), dp(20));
        card.setBackground(round(0xffE9E5DA, 20, 0xffD5D0C4));
        page.addView(card);

        nameInput = field("Full name");
        card.addView(nameInput);
        emailInput = field("Email address");
        emailInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        LinearLayout.LayoutParams fieldLp = new LinearLayout.LayoutParams(-1, dp(52));
        fieldLp.topMargin = dp(12);
        card.addView(emailInput, fieldLp);
        passwordInput = field("Password (at least 6 characters)");
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams passLp = new LinearLayout.LayoutParams(-1, dp(52));
        passLp.topMargin = dp(12);
        card.addView(passwordInput, passLp);

        forgotPassword = text("Forgot password?", 13, 0xff65745F, true);
        forgotPassword.setGravity(Gravity.END);
        forgotPassword.setPadding(0, dp(14), 0, dp(4));
        card.addView(forgotPassword, new LinearLayout.LayoutParams(-1, -2));
        forgotPassword.setOnClickListener(v -> sendPasswordReset());

        roleSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, roleLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        roleSpinner.setAdapter(adapter);
        LinearLayout.LayoutParams roleLp = new LinearLayout.LayoutParams(-1, dp(52));
        roleLp.topMargin = dp(14);
        card.addView(roleSpinner, roleLp);

        submit = new Button(this);
        submit.setAllCaps(false);
        submit.setText("Sign in");
        submit.setTextSize(15);
        submit.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        submit.setTextColor(0xffFFFFFF);
        submit.setBackground(round(0xff75836D, 14, 0xff75836D));
        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(-1, dp(52));
        buttonLp.topMargin = dp(20);
        card.addView(submit, buttonLp);
        submit.setOnClickListener(v -> submitAuth());

        modeSwitch = text("New to FocusLock? Create an account", 14, 0xff65745F, true);
        modeSwitch.setGravity(Gravity.CENTER);
        modeSwitch.setPadding(0, dp(24), 0, dp(18));
        page.addView(modeSwitch);
        modeSwitch.setOnClickListener(v -> {
            registerMode = !registerMode;
            updateMode();
        });
        TextView note = text("Choose Personal for your own focus plan, Parent to manage a child's plan, or Child to use a parent-managed account.", 12, 0xff77796F, false);
        note.setGravity(Gravity.CENTER);
        page.addView(note);
        updateMode();
    }

    private void updateMode() {
        title.setText(registerMode ? "Create your account" : "Welcome back");
        subtitle.setText(registerMode ? "Choose how you want to use FocusLock." : "Sign in to continue your focus journey.");
        nameInput.setVisibility(registerMode ? View.VISIBLE : View.GONE);
        roleSpinner.setVisibility(registerMode ? View.VISIBLE : View.GONE);
        forgotPassword.setVisibility(registerMode ? View.GONE : View.VISIBLE);
        submit.setText(registerMode ? "Create account" : "Sign in");
        modeSwitch.setText(registerMode ? "Already have an account? Sign in" : "New to FocusLock? Create an account");
    }

    private void submitAuth() {
        if (busy) return;
        String email = emailInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        String password = passwordInput.getText().toString();
        String displayName = nameInput.getText().toString().trim();
        if (email.isEmpty() || password.isEmpty() || (registerMode && displayName.isEmpty())) {
            toast("Please fill in all required fields."); return;
        }
        if (password.length() < 6) { toast("Password must contain at least 6 characters."); return; }
        setBusy(true);
        if (registerMode) {
            String role = roleValues[roleSpinner.getSelectedItemPosition()];
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    if (result.getUser() == null) { setBusy(false); toast("Account was created but user details were unavailable."); return; }
                    Map<String, Object> profile = new HashMap<>();
                    profile.put("uid", result.getUser().getUid());
                    profile.put("displayName", displayName);
                    profile.put("email", email);
                    profile.put("role", role);
                    profile.put("createdAt", com.google.firebase.firestore.FieldValue.serverTimestamp());
                    profile.put("schemaVersion", 1);
                    db.collection("users").document(result.getUser().getUid()).set(profile)
                        .addOnSuccessListener(unused -> loadProfileAndRoute(result.getUser().getUid()))
                        .addOnFailureListener(error -> {
                            auth.signOut(); setBusy(false);
                            toast("Account created, but profile could not be saved: " + error.getLocalizedMessage());
                        });
                })
                .addOnFailureListener(error -> { setBusy(false); toast(authMessage(error)); });
        } else {
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    if (result.getUser() == null) { setBusy(false); toast("Could not read signed-in user."); return; }
                    loadProfileAndRoute(result.getUser().getUid());
                })
                .addOnFailureListener(error -> { setBusy(false); toast(authMessage(error)); });
        }
    }

    private void sendPasswordReset() {
        String email = emailInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (email.isEmpty()) {
            emailInput.setError("Enter your email address first");
            emailInput.requestFocus();
            toast("Enter your registered email address to reset your password.");
            return;
        }
        forgotPassword.setEnabled(false);
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener(unused -> {
                forgotPassword.setEnabled(true);
                toast("Password reset email sent. Check your inbox and spam folder.");
            })
            .addOnFailureListener(error -> {
                forgotPassword.setEnabled(true);
                toast(authMessage(error));
            });
    }

    private void loadProfileAndRoute(String uid) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener(snapshot -> {
                if (!snapshot.exists()) {
                    auth.signOut(); setBusy(false);
                    toast("Your account profile is missing. Please register again or contact support.");
                    if (title == null) buildScreen();
                    return;
                }
                String role = snapshot.getString("role");
                Class<?> destination;
                if ("PERSONAL".equals(role)) destination = MainActivity.class;
                else if ("PARENT".equals(role)) destination = ParentDashboardActivity.class;
                else if ("CHILD".equals(role)) destination = ChildDashboardActivity.class;
                else {
                    auth.signOut(); setBusy(false); toast("Unknown account role. Please contact support.");
                    if (title == null) buildScreen();
                    return;
                }
                Intent intent = new Intent(this, destination);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            })
            .addOnFailureListener(error -> {
                setBusy(false);
                toast("Could not load your profile: " + error.getLocalizedMessage());
                if (title == null) buildScreen();
            });
    }

    private void setBusy(boolean value) {
        busy = value;
        if (submit != null) { submit.setEnabled(!value); submit.setText(value ? "Please wait…" : (registerMode ? "Create account" : "Sign in")); }
    }
    private String authMessage(Exception e) {
        String message = e.getLocalizedMessage();
        return message == null ? "Authentication failed. Please try again." : message;
    }
    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true); e.setTextSize(14); e.setTextColor(0xff252820); e.setHintTextColor(0xff77796F);
        e.setHint(hint);
        e.setPadding(dp(14), 0, dp(14), 0);
        e.setBackground(fieldBackground(false));
        e.setSelectAllOnFocus(false);
        e.setOnFocusChangeListener((view, hasFocus) -> e.setBackground(fieldBackground(hasFocus)));
        return e;
    }
    private GradientDrawable fieldBackground(boolean focused) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(0xffF8F6F0);
        drawable.setCornerRadius(0);
        drawable.setStroke(dp(focused ? 2 : 1), focused ? 0xff75836D : 0xffC9C4B8);
        return drawable;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(0); d.setStroke(dp(1), stroke); return d;
    }
    private void addSpace(LinearLayout parent, int height) { View v = new View(this); parent.addView(v, new LinearLayout.LayoutParams(1, dp(height))); }
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }
}
