package com.floattools.app;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Base64;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class FloatingPanelService extends Service {
    public static final String ACTION_SHOW_EDGE = "com.floattools.SHOW_EDGE_HANDLE";
    private static final String PREFS = "floattools_local";
    private WindowManager wm;
    private View panel;
    private WindowManager.LayoutParams params;
    private LinearLayout root;
    private final Handler main = new Handler(Looper.getMainLooper());
    private float downX, downY;
    private int startX, startY, startW, startH;
    private boolean handleDragged = false;

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int screenWidth() {
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        return dm.widthPixels;
    }

    private int screenHeight() {
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        return dm.heightPixels;
    }

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private GradientDrawable rightPanelShape() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xBFEAF2FA);
        float r = dp(28);
        d.setCornerRadii(new float[]{r,r,0,0,0,0,r,r});
        d.setStroke(dp(1), 0xBFFFFFFF);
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

    private EditText edit(String hint, boolean secret) {
        EditText e = new EditText(this);
        e.setSingleLine(false);
        e.setTextSize(14);
        e.setTextColor(0xFF263445);
        e.setHintTextColor(0xFF78889A);
        e.setHint(hint);
        e.setPadding(dp(12),dp(8),dp(12),dp(8));
        e.setBackground(shape(0xBFFFFFFF,14,0x88FFFFFF));
        if (secret) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTextColor(0xFF263445);
        b.setBackground(shape(0x99FFFFFF,18,0xBFFFFFFF));
        b.setElevation(dp(2));
        return b;
    }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        showEdgeHandle();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_SHOW_EDGE.equals(intent.getAction())) {
            showEdgeHandle();
        } else if (panel == null) {
            showEdgeHandle();
        }
        return START_STICKY;
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void removePanel() {
        if (panel != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
            panel = null;
        }
        root = null;
    }

    private WindowManager.LayoutParams baseParams(int width, int height, int flags) {
        return new WindowManager.LayoutParams(width, height, overlayType(), flags,
            PixelFormat.TRANSLUCENT);
    }

    private void showEdgeHandle() {
        removePanel();
        EdgeHandleView handle = new EdgeHandleView();
        handle.setBackground(shape(0xBFFFFFFF,24,0xFFFFFFFF));
        handle.setElevation(dp(8));
        handle.setOnTouchListener((v,event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getRawX();
                    downY = event.getRawY();
                    startY = params == null ? Math.max(dp(80),(screenHeight()-dp(108))/2) : params.y;
                    handleDragged = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dy = event.getRawY() - downY;
                    if (Math.abs(dy) > dp(5)) handleDragged = true;
                    if (handleDragged) {
                        params.y = Math.max(dp(12),Math.min(screenHeight()-dp(124),startY+(int)dy));
                        try { wm.updateViewLayout(panel,params); } catch (Exception ignored) {}
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!handleDragged) showMenuPanel();
                    return true;
            }
            return false;
        });
        params = baseParams(dp(48),dp(48),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        params.gravity = Gravity.TOP | Gravity.RIGHT;
        params.x = 0;
        params.y = Math.max(dp(80),(screenHeight()-dp(48))/2);
        panel = handle;
        try { wm.addView(panel,params); } catch (Exception e) { stopSelf(); }
    }

    private void showMenuPanel() {
        removePanel();
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12),dp(10),dp(10),dp(7));
        root.setBackground(rightPanelShape());

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("FloatTools",18,0xFF26394D,true);
        header.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView collapse = text("›",34,0xFF35495F,false);
        collapse.setGravity(Gravity.CENTER);
        header.addView(collapse,new LinearLayout.LayoutParams(dp(38),dp(48)));
        root.addView(header);

        View divider = new View(this);
        divider.setBackgroundColor(0x445E6D83);
        root.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0,dp(10),0,dp(8));
        scroll.addView(grid);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        String[] tools = {
            "App","Translate","Browser",
            "Ask AI","Calculator","Notes",
            "Music","Gallery","Screenshot",
            "Photo Editor","Draw","Screen Record",
            "Assistive","Auto Clicker","Clock",
            "Copy","Dictionary","Color Picker",
            "QR Scanner","Document Scan","Settings"
        };

        for (int i=0;i<tools.length;i+=3) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.TOP);
            for (int j=i;j<Math.min(i+3,tools.length);j++) {
                final String name = tools[j];
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(dp(2),dp(4),dp(2),dp(6));

                ImageView icon = new ImageView(this);
                icon.setImageResource(iconFor(name));
                icon.setColorFilter(0xFF38506A);
                icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                icon.setPadding(dp(11),dp(11),dp(11),dp(11));
                icon.setBackground(shape(0xBFFFFFFF,24,0xFFFFFFFF));
                icon.setElevation(dp(2));
                cell.addView(icon,new LinearLayout.LayoutParams(dp(48),dp(48)));

                TextView label = text(name,10,0xFF27384B,true);
                label.setGravity(Gravity.CENTER);
                label.setMaxLines(2);
                label.setPadding(0,dp(5),0,0);
                cell.addView(label,new LinearLayout.LayoutParams(-1,dp(30)));
                cell.setOnClickListener(v -> onToolClick(name));
                row.addView(cell,new LinearLayout.LayoutParams(0,dp(88),1));
            }
            grid.addView(row);
        }

        ResizeGrip grip = new ResizeGrip();
        LinearLayout.LayoutParams gripLp = new LinearLayout.LayoutParams(dp(46),dp(30));
        gripLp.gravity = Gravity.LEFT;
        root.addView(grip,gripLp);
        grip.setOnTouchListener(this::resizePanel);

        panel = root;
        int maxWidth = Math.max(dp(260),screenWidth()-dp(18));
        int width = Math.min(dp(344),maxWidth);
        int height = Math.min(dp(590),screenHeight()-dp(32));
        params = baseParams(width,height,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        params.gravity = Gravity.TOP | Gravity.RIGHT;
        params.x = 0;
        params.y = dp(16);
        try { wm.addView(panel,params); } catch (Exception e) { showEdgeHandle(); }
        collapse.setOnClickListener(v -> showEdgeHandle());
    }

    private int iconFor(String name) {
        switch (name) {
            case "App": return android.R.drawable.ic_menu_view;
            case "Translate": return android.R.drawable.ic_menu_sort_alphabetically;
            case "Browser": return android.R.drawable.ic_menu_search;
            case "Ask AI": return android.R.drawable.ic_menu_send;
            case "Calculator": return android.R.drawable.ic_menu_edit;
            case "Notes": return android.R.drawable.ic_menu_edit;
            case "Music": return android.R.drawable.ic_media_play;
            case "Gallery": return android.R.drawable.ic_menu_gallery;
            case "Screenshot": return android.R.drawable.ic_menu_camera;
            case "Photo Editor": return android.R.drawable.ic_menu_crop;
            case "Draw": return android.R.drawable.ic_menu_edit;
            case "Screen Record": return android.R.drawable.ic_media_ff;
            case "Assistive": return android.R.drawable.ic_menu_directions;
            case "Auto Clicker": return android.R.drawable.ic_menu_compass;
            case "Clock": return android.R.drawable.ic_menu_recent_history;
            case "Copy": return android.R.drawable.ic_menu_set_as;
            case "Dictionary": return android.R.drawable.ic_menu_info_details;
            case "Color Picker": return android.R.drawable.ic_menu_manage;
            case "QR Scanner": return android.R.drawable.ic_menu_camera;
            case "Document Scan": return android.R.drawable.ic_menu_agenda;
            default: return android.R.drawable.ic_menu_preferences;
        }
    }

    private boolean resizePanel(View v, MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX();
                downY = event.getRawY();
                startW = params.width;
                startH = params.height;
                return true;
            case MotionEvent.ACTION_MOVE:
                int newWidth = Math.max(dp(260),Math.min(screenWidth()-dp(12),startW+(int)(downX-event.getRawX())));
                int newHeight = Math.max(dp(340),Math.min(screenHeight()-dp(24),startH+(int)(event.getRawY()-downY)));
                params.width = newWidth;
                params.height = newHeight;
                try { wm.updateViewLayout(panel,params); } catch (Exception ignored) {}
                return true;
            case MotionEvent.ACTION_UP:
                return true;
        }
        return false;
    }

    private void onToolClick(String name) {
        if ("Ask AI".equals(name)) {
            showAiPanel();
            return;
        }
        if ("Settings".equals(name)) {
            showSettingsPanel();
            return;
        }
        showEdgeHandle();
        Intent i = new Intent(this,FeatureActivity.class);
        i.putExtra("feature",name);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(i);
    }

    private void setFocusable(boolean focusable) {
        params.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
            (focusable ? 0 : WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE |
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
        wm.updateViewLayout(panel,params);
    }

    private void showAiPanel() {
        setFocusable(true);
        root.removeAllViews();

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹",30,Color.WHITE,false);
        back.setGravity(Gravity.CENTER);
        head.addView(back,new LinearLayout.LayoutParams(dp(38),dp(42)));
        TextView title = text("Ask AI · Groq",17,0xFF26394D,true);
        head.addView(title,new LinearLayout.LayoutParams(0,dp(42),1));
        TextView collapse = text("×",25,Color.WHITE,false);
        collapse.setGravity(Gravity.CENTER);
        head.addView(collapse,new LinearLayout.LayoutParams(dp(32),dp(42)));
        root.addView(head);

        TextView hint = text("API key disimpan di perangkat. Tempel lewat tombol di bawah.",12,0xFF607286,false);
        hint.setPadding(dp(5),dp(5),dp(5),dp(8));
        root.addView(hint);

        SharedPreferences prefs = getSharedPreferences(PREFS,MODE_PRIVATE);
        EditText key = edit("Groq API key (gsk_...)",true);
        key.setText(prefs.getString("api_key",""));
        LinearLayout keyRow = new LinearLayout(this);
        keyRow.setGravity(Gravity.CENTER_VERTICAL);
        keyRow.addView(key,new LinearLayout.LayoutParams(0,dp(52),1));
        Button pasteKey = button("Tempel");
        keyRow.addView(pasteKey,new LinearLayout.LayoutParams(dp(76),dp(48)));
        pasteKey.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence clip = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (clip != null) { key.setText(clip.toString().trim()); key.setSelection(key.length()); }
                else Toast.makeText(this,"Clipboard kosong.",Toast.LENGTH_SHORT).show();
            } else Toast.makeText(this,"Salin API key terlebih dahulu.",Toast.LENGTH_SHORT).show();
        });
        root.addView(keyRow,new LinearLayout.LayoutParams(-1,dp(54)));
        key.setOnFocusChangeListener((v,hasFocus) -> {
            if (hasFocus) main.postDelayed(() -> {
                android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(key,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            },120);
        });
        EditText endpoint = edit("API endpoint",false);
        endpoint.setText(prefs.getString("endpoint","https://api.groq.com/openai/v1/chat/completions"));
        root.addView(endpoint,new LinearLayout.LayoutParams(-1,dp(48)));
        EditText model = edit("Model AI",false);
        model.setText(prefs.getString("model","llama-3.3-70b-versatile"));
        root.addView(model,new LinearLayout.LayoutParams(-1,dp(48)));

        LinearLayout actions = new LinearLayout(this);
        Button save = button("Simpan API");
        Button change = button("Ganti AI / API");
        actions.addView(save,new LinearLayout.LayoutParams(0,dp(46),1));
        actions.addView(change,new LinearLayout.LayoutParams(0,dp(46),1));
        root.addView(actions);

        Button screen = button("Ambil tampilan layar");
        root.addView(screen,new LinearLayout.LayoutParams(-1,dp(42)));
        EditText prompt = edit("Tulis pertanyaan untuk AI...",false);
        prompt.setMinLines(2);
        prompt.setGravity(Gravity.TOP);
        root.addView(prompt,new LinearLayout.LayoutParams(-1,dp(78)));
        Button send = button("Kirim ke AI");
        root.addView(send,new LinearLayout.LayoutParams(-1,dp(46)));

        TextView answer = text("Jawaban AI akan muncul di sini.",13,0xFF263445,false);
        answer.setPadding(dp(10),dp(10),dp(10),dp(10));
        answer.setBackground(shape(0xAAFFFFFF,14,0x88FFFFFF));
        ScrollView resultScroll = new ScrollView(this);
        resultScroll.addView(answer);
        root.addView(resultScroll,new LinearLayout.LayoutParams(-1,0,1));

        save.setOnClickListener(v -> saveAiSettings(prefs,key,endpoint,model));
        change.setOnClickListener(v -> {
            saveAiSettings(prefs,key,endpoint,model);
            Toast.makeText(this,"Provider, API, dan model diperbarui.",Toast.LENGTH_SHORT).show();
        });
        screen.setOnClickListener(v -> {
            Intent i = new Intent(this,ScreenCapturePermissionActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        send.setOnClickListener(v -> {
            String api = key.getText().toString().trim();
            String url = endpoint.getText().toString().trim();
            String mdl = model.getText().toString().trim();
            String question = prompt.getText().toString().trim();
            if (api.isEmpty() || url.isEmpty() || mdl.isEmpty() || question.isEmpty()) {
                answer.setText("Isi API key, endpoint, model, dan pertanyaan.");
                return;
            }
            prefs.edit().putString("api_key",api).putString("endpoint",url).putString("model",mdl).apply();
            answer.setText("Menghubungkan ke AI...");
            new Thread(() -> {
                String out = askApi(api,url,mdl,question);
                main.post(() -> answer.setText(out));
            }).start();
        });
        back.setOnClickListener(v -> showMenuPanel());
        collapse.setOnClickListener(v -> showEdgeHandle());
        ResizeGrip grip = new ResizeGrip();
        root.addView(grip,new LinearLayout.LayoutParams(dp(46),dp(30)));
        grip.setOnTouchListener(this::resizePanel);
    }

    private void showSettingsPanel() {
        setFocusable(true);
        root.removeAllViews();

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹",30,Color.WHITE,false);
        back.setGravity(Gravity.CENTER);
        head.addView(back,new LinearLayout.LayoutParams(dp(38),dp(44)));
        TextView title = text("Pengaturan",17,0xFF26394D,true);
        head.addView(title,new LinearLayout.LayoutParams(0,dp(44),1));
        TextView close = text("×",25,Color.WHITE,false);
        close.setGravity(Gravity.CENTER);
        head.addView(close,new LinearLayout.LayoutParams(dp(32),dp(44)));
        root.addView(head);

        TextView note = text("Atur izin FloatTools dan koneksi AI dari panel ini.",13,0xFF607286,false);
        note.setPadding(dp(6),dp(8),dp(6),dp(12));
        root.addView(note);

        Button ai = button("Pengaturan AI / API");
        root.addView(ai,new LinearLayout.LayoutParams(-1,dp(48)));
        ai.setOnClickListener(v -> showAiPanel());

        Button overlay = button("Izin tampil di atas aplikasi");
        root.addView(overlay,new LinearLayout.LayoutParams(-1,dp(48)));
        overlay.setOnClickListener(v -> {
            Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:"+getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });

        Button privacy = button("Informasi izin dan privasi");
        root.addView(privacy,new LinearLayout.LayoutParams(-1,dp(48)));
        privacy.setOnClickListener(v -> Toast.makeText(this,
            "API key disimpan lokal. Layar hanya dikirim ke penyedia AI saat kamu mengirim pertanyaan dengan tangkapan layar aktif.",
            Toast.LENGTH_LONG).show());

        ResizeGrip grip = new ResizeGrip();
        root.addView(grip,new LinearLayout.LayoutParams(dp(46),dp(30)));
        grip.setOnTouchListener(this::resizePanel);
        back.setOnClickListener(v -> showMenuPanel());
        close.setOnClickListener(v -> showEdgeHandle());
    }

    private void saveAiSettings(SharedPreferences prefs, EditText key, EditText endpoint, EditText model) {
        prefs.edit().putString("api_key",key.getText().toString().trim())
            .putString("endpoint",endpoint.getText().toString().trim())
            .putString("model",model.getText().toString().trim()).apply();
        Toast.makeText(this,"Pengaturan AI disimpan di perangkat.",Toast.LENGTH_SHORT).show();
    }

    private String askApi(String apiKey, String endpoint, String model, String question) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection)new URL(endpoint).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(60000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization","Bearer "+apiKey);
            conn.setRequestProperty("Content-Type","application/json");

            JSONObject body = new JSONObject();
            body.put("model",model);
            JSONArray messages = new JSONArray();
            JSONObject msg = new JSONObject();
            msg.put("role","user");
            Bitmap bmp = ScreenCaptureService.latestBitmap;
            if (bmp != null) {
                int targetWidth = Math.min(900,bmp.getWidth());
                Bitmap scaled = Bitmap.createScaledBitmap(bmp,targetWidth,
                    Math.max(1,(int)(bmp.getHeight()*(targetWidth/(float)bmp.getWidth()))),true);
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                scaled.compress(Bitmap.CompressFormat.JPEG,65,bytes);
                JSONArray content = new JSONArray();
                JSONObject textPart = new JSONObject();
                textPart.put("type","text");
                textPart.put("text",question);
                content.put(textPart);
                JSONObject imagePart = new JSONObject();
                imagePart.put("type","image_url");
                JSONObject imageUrl = new JSONObject();
                imageUrl.put("url","data:image/jpeg;base64,"+Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP));
                imagePart.put("image_url",imageUrl);
                content.put(imagePart);
                msg.put("content",content);
            } else {
                msg.put("content",question);
            }
            messages.put(msg);
            body.put("messages",messages);
            body.put("temperature",0.7);
            body.put("max_tokens",2048);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes("UTF-8"));
            }
            int code = conn.getResponseCode();
            InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream,"UTF-8"));
            StringBuilder data = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) data.append(line);
            JSONObject json = new JSONObject(data.toString());
            if (code < 200 || code >= 300) {
                JSONObject error = json.optJSONObject("error");
                return "API error "+code+": "+(error == null ? json.toString() : error.optString("message"));
            }
            return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
        } catch (Exception e) {
            return "Gagal menghubungi AI: "+e.getMessage();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private final class EdgeHandleView extends View {
        private final Paint paint = new Paint(3);
        EdgeHandleView() { super(FloatingPanelService.this); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float cx=getWidth()/2f, cy=getHeight()/2f;
            paint.setColor(0xFF35495F);
            paint.setStrokeWidth(dp(2.5f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(cx-dp(8),cy-dp(5),cx+dp(8),cy-dp(5),paint);
            c.drawLine(cx-dp(8),cy+dp(1),cx+dp(8),cy+dp(1),paint);
            c.drawLine(cx-dp(8),cy+dp(7),cx+dp(8),cy+dp(7),paint);
        }
    }

    private final class ResizeGrip extends View {
        private final Paint paint = new Paint(3);
        ResizeGrip() { super(FloatingPanelService.this); setBackground(shape(0xBFFFFFFF,12,0xFFFFFFFF)); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            paint.setColor(0xFF536A82);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<3;i++) {
                float off=dp(i*5);
                RectF r=new RectF(getWidth()-dp(28)+off,getHeight()-dp(24),getWidth()-dp(6),getHeight()-dp(2)+off);
                c.drawArc(r,180,90,false,paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }
    }

    @Override public void onDestroy() {
        removePanel();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
