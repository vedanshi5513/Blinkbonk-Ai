package com.neurofocus.ai.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.neurofocus.ai.MainActivity;
import com.neurofocus.ai.R;
import com.neurofocus.ai.util.SettingsStore;

/**
 * Step-by-step onboarding explaining 100% offline privacy and why Camera,
 * Overlay (Floating Pill), and Notification permissions are requested.
 */
public class OnboardingActivity extends AppCompatActivity {

    private Button camBtn;
    private Button overlayBtn;
    private Button notifBtn;
    private Button continueBtn;

    private final ActivityResultLauncher<String> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> updateStates());

    private final ActivityResultLauncher<String> notifLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> updateStates());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F8FAFC"));
        root.setPadding(dp(22), dp(28), dp(22), dp(24));

        TextView badge = new TextView(this);
        badge.setText(R.string.privacy_badge_title);
        badge.setTextSize(20f);
        badge.setTextColor(Color.parseColor("#0F172A"));
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(badge);

        TextView body = new TextView(this);
        body.setText(R.string.privacy_badge_body);
        body.setTextSize(14f);
        body.setTextColor(Color.parseColor("#475569"));
        body.setPadding(0, dp(8), 0, dp(22));
        root.addView(body);

        camBtn = addPermissionStep(root,
                "1. Front Camera Permission",
                "Kyun chahiye: Sirf blink rate aur head pose RAM me measure karne ke liye. Video kabhi save nahi hota.",
                () -> cameraLauncher.launch(Manifest.permission.CAMERA));

        overlayBtn = addPermissionStep(root,
                "2. Display Over Other Apps",
                "Kyun chahiye: YouTube ya PDF ke upar chhota floating Focus Pill dikhane ke liye.",
                () -> {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                });

        notifBtn = addPermissionStep(root,
                "3. Notifications",
                "Kyun chahiye: Persistent live focus score aur thakan alerts dikhane ke liye.",
                () -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                    } else {
                        updateStates();
                    }
                });

        continueBtn = new Button(this);
        continueBtn.setText("Finish Setup & Open Dashboard");
        continueBtn.setBackgroundColor(Color.parseColor("#2563EB"));
        continueBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.topMargin = dp(24);
        continueBtn.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Camera permission is required to continue.", Toast.LENGTH_SHORT).show();
                return;
            }
            SettingsStore.getInstance(this).setOnboardingDone(true);
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        root.addView(continueBtn, lp);

        setContentView(root);
        updateStates();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStates();
    }

    private Button addPermissionStep(LinearLayout parent, String title, String reason, Runnable action) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15f);
        t.setTextColor(Color.parseColor("#0F172A"));
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(12), 0, dp(2));
        parent.addView(t);

        TextView r = new TextView(this);
        r.setText(reason);
        r.setTextSize(13f);
        r.setTextColor(Color.parseColor("#64748B"));
        r.setPadding(0, 0, 0, dp(8));
        parent.addView(r);

        Button b = new Button(this);
        b.setText("Grant");
        b.setOnClickListener(v -> action.run());
        parent.addView(b);
        return b;
    }

    private void updateStates() {
        boolean camOk = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean overlayOk = Settings.canDrawOverlays(this);
        boolean notifOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;

        camBtn.setText(camOk ? "Camera Granted" : "Grant Camera");
        overlayBtn.setText(overlayOk ? "Overlay Granted" : "Grant Overlay");
        notifBtn.setText(notifOk ? "Notifications Granted" : "Grant Notifications");
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
