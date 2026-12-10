package com.floattools.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class FloatingPanelService extends Service {
    private WindowManager wm;
    private View panel;
    private WindowManager.LayoutParams params;
    private float downX, downY;
    private int startX, startY;

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        showPanel();
    }

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void showPanel() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10), dp(8), dp(10), dp(10));
        root.setBackground(shape(0xE91A1D25, 25, 0x66FFFFFF));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(5), dp(3), dp(3), dp(9));

        TextView back = text("‹", 30, Color.WHITE, false);
        back.setGravity(Gravity.CENTER);
        header.addView(back, new LinearLayout.LayoutParams(dp(34), dp(36)));

        TextView title = text("FloatTools  ⋮", 15, Color.WHITE, true);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(dp(7), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(36), 1));

        TextView collapse = text("−", 25, 0xFFE5E7EB, false);
        collapse.setGravity(Gravity.CENTER);
        header.addView(collapse, new LinearLayout.LayoutParams(dp(34), dp(36)));

        TextView close = text("×", 24, 0xFFE5E7EB, false);
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(dp(30), dp(36)));

        root.addView(header);
        View line = new View(this);
        line.setBackgroundColor(0x55FFFFFF);
        root.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));

        ScrollView scroll = new ScrollView(this);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(9), 0, 0);
        scroll.addView(grid);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, dp(490)));

        String[][] tools = {
            {"🤖","App"}, {"🌐","Translate"}, {"🌍","Browser"},
            {"✨","Ask AI"}, {"🧮","Calculator"}, {"📝","Notes"},
            {"🎵","Music"}, {"🖼️","Gallery"}, {"✂️","Screenshot"},
            {"🎨","Photo Editor"}, {"🖌️","Draw"}, {"🎥","Screen Record"},
            {"📱","Assistive"}, {"🖱️","Auto Clicker"}, {"🕒","Clock"},
            {"📋","Copy"}, {"📖","Dictionary"}, {"🎨","Color Picker"},
            {"🔲","QR Scanner"}, {"📄","Document Scan"}, {"⚙️","Settings"}
        };
        for (int i = 0; i < tools.length; i += 3) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.TOP);
            for (int j = i; j < Math.min(i + 3, tools.length); j++) {
                final String name = tools[j][1];
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(dp(3), dp(3), dp(3), dp(8));

                TextView icon = text(tools[j][0], 27, Color.WHITE, false);
                icon.setGravity(Gravity.CENTER);
                icon.setBackground(shape(0xFF50535C, 17, 0));
                cell.addView(icon, new LinearLayout.LayoutParams(dp(58), dp(58)));

                TextView label = text(name, 11, Color.WHITE, true);
                label.setGravity(Gravity.CENTER);
                label.setPadding(0, dp(5), 0, 0);
                cell.addView(label);
                cell.setOnClickListener(v -> Toast.makeText(this, name + " sedang disiapkan", Toast.LENGTH_SHORT).show());
                row.addView(cell, new LinearLayout.LayoutParams(0, dp(101), 1));
            }
            grid.addView(row);
        }

        collapse.setOnClickListener(v -> {
            boolean show = scroll.getVisibility() != View.VISIBLE;
            scroll.setVisibility(show ? View.VISIBLE : View.GONE);
            collapse.setText(show ? "−" : "+");
            params.height = show ? dp(545) : dp(62);
            wm.updateViewLayout(panel, params);
        });
        close.setOnClickListener(v -> stopSelf());
        back.setOnClickListener(v -> stopSelf());

        title.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getRawX(); downY = event.getRawY();
                    startX = params.x; startY = params.y;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    params.x = startX + (int)(event.getRawX() - downX);
                    params.y = startY + (int)(event.getRawY() - downY);
                    try { wm.updateViewLayout(panel, params); } catch (Exception ignored) {}
                    return true;
                case MotionEvent.ACTION_UP:
                    return true;
            }
            return false;
        });

        panel = root;
        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(dp(300), dp(545), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = dp(16);
        params.y = dp(100);
        wm.addView(panel, params);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (panel == null) showPanel();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (panel != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
            panel = null;
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}