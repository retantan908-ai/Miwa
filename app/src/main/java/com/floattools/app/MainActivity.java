package com.floattools.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

public class MainActivity extends Activity {
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Settings.canDrawOverlays(this)) {
            startOverlay();
            return;
        }

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(dp(28), dp(28), dp(28), dp(28));
        page.setBackgroundColor(Color.rgb(12,15,24));

        TextView title = new TextView(this);
        title.setText("FloatTools");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(title);

        TextView info = new TextView(this);
        info.setText("Izinkan FloatTools tampil di atas aplikasi lain agar panel mengambang bisa digunakan.");
        info.setTextColor(Color.LTGRAY);
        info.setTextSize(15);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, dp(16), 0, dp(24));
        page.addView(info);

        Button allow = new Button(this);
        allow.setText("Izinkan layar mengambang");
        page.addView(allow);
        allow.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        setContentView(page);
    }

    @Override protected void onResume() {
        super.onResume();
        if (Settings.canDrawOverlays(this)) startOverlay();
    }

    private void startOverlay() {
        startService(new Intent(this, FloatingPanelService.class));
        finish();
    }
}