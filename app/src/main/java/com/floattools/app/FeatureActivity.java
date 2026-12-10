package com.floattools.app;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.media.MediaPlayer;
import android.media.AudioAttributes;
import android.content.res.Configuration;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Calendar;

public class FeatureActivity extends Activity {
    private static final int REQ_PICK = 301;
    private static final int REQ_CAPTURE = 302;
    private static final int REQ_DOCUMENT_CAMERA = 303;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout page;
    private String feature = "";
    private ImageView imageView;
    private Bitmap currentBitmap;
    private MediaPlayer player;
    private boolean playerReady = false;
    private TextView status;
    private int rotation = 0;
    private long stopwatchStart = 0;
    private long stopwatchElapsed = 0;
    private Runnable clockTicker;
    private Runnable worldTicker;

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView label(String text, int size) {
        TextView t = new TextView(this); t.setText(text); t.setTextColor(Color.WHITE); t.setTextSize(size);
        t.setPadding(dp(8), dp(8), dp(8), dp(8)); return t;
    }
    private Button btn(String text, Runnable action) {
        Button b = new Button(this); b.setText(text); b.setAllCaps(false);
        b.setOnClickListener(v -> action.run()); return b;
    }
    private EditText input(String hint) {
        EditText e = new EditText(this); e.setSingleLine(false); e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF9CA3AF); e.setHint(hint); e.setPadding(dp(12),dp(8),dp(12),dp(8));
        e.setBackgroundColor(0xFF273142); return e;
    }
    private void add(View v) { page.addView(v, new LinearLayout.LayoutParams(-1, -2)); }
    private void addGap() { View v=new View(this); page.addView(v,new LinearLayout.LayoutParams(1,dp(8))); }
    private void message(String s) { if(status!=null) status.setText(s); Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        feature=getIntent().getStringExtra("feature");
        if(feature==null) feature="FloatTools";
        buildShell();
        switch(feature) {
            case "App": buildApps(); break;
            case "Translate": buildTranslate(); break;
            case "Browser": buildBrowser(); break;
            case "Calculator": buildCalculator(); break;
            case "Notes": buildNotes(); break;
            case "Music": buildMusic(); break;
            case "Gallery": buildGallery(false); break;
            case "Screenshot": buildScreenshot(); break;
            case "Photo Editor": buildGallery(true); break;
            case "Draw": buildDraw(); break;
            case "Screen Record": buildScreenRecord(); break;
            case "Assistive": buildAssistive(); break;
            case "Auto Clicker": buildAutoClicker(); break;
            case "Clock": buildClock(); break;
            case "Copy": buildCopy(); break;
            case "Dictionary": buildDictionary(); break;
            case "Color Picker": buildColorPicker(); break;
            case "QR Scanner": startActivity(new Intent(this,QrScannerActivity.class)); finish(); break;
            case "Document Scan": buildDocumentScan(); break;
            default: add(label("Pilih fitur dari panel FloatTools.",15));
        }
    }

    private void buildShell() {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(Color.TRANSPARENT);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(14),dp(12),dp(14),dp(24));

        android.graphics.drawable.GradientDrawable panelBg = new android.graphics.drawable.GradientDrawable();
        panelBg.setColor(0xFF111722);
        float radius = dp(26);
        panelBg.setCornerRadii(new float[]{radius,radius,0,0,0,0,radius,radius});
        panelBg.setStroke(dp(1),0x556F829B);
        page.setBackground(panelBg);

        scroll.addView(page);
        outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        ResizeGrip grip = new ResizeGrip();
        outer.addView(grip,new LinearLayout.LayoutParams(dp(46),dp(34)));
        grip.setOnTouchListener((v,event)->resizeFeatureWindow(event));

        setContentView(outer);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("FloatTools  /  "+feature,17);
        title.setTypeface(null,1);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button close = btn("Tutup",this::finish);
        header.addView(close);
        add(header);

        status = label("Siap",12);
        status.setTextColor(0xFF9BAAC0);
        add(status);
        View line = new View(this);
        line.setBackgroundColor(0xFF364152);
        add(line);
        addGap();

        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(dm);
        int maxWidth = Math.max(dp(250),dm.widthPixels-dp(12));
        int windowWidth = Math.min(dp(360),maxWidth);
        int windowHeight = Math.min(dp(660),dm.heightPixels-dp(28));
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        getWindow().setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        getWindow().setDimAmount(0f);
        getWindow().setLayout(windowWidth,windowHeight);
    }

    private boolean resizeFeatureWindow(MotionEvent event) {
        android.view.Window window = getWindow();
        android.view.WindowManager.LayoutParams lp = window.getAttributes();
        switch(event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                resizeDownX = event.getRawX();
                resizeDownY = event.getRawY();
                resizeStartW = lp.width;
                resizeStartH = lp.height;
                return true;
            case MotionEvent.ACTION_MOVE:
                android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
                getWindowManager().getDefaultDisplay().getRealMetrics(dm);
                int minW = dp(250);
                int minH = dp(360);
                lp.width = Math.max(minW,Math.min(dm.widthPixels-dp(12),resizeStartW+(int)(resizeDownX-event.getRawX())));
                lp.height = Math.max(minH,Math.min(dm.heightPixels-dp(24),resizeStartH+(int)(event.getRawY()-resizeDownY)));
                window.setAttributes(lp);
                return true;
            case MotionEvent.ACTION_UP:
                return true;
        }
        return false;
    }

    private float resizeDownX, resizeDownY;
    private int resizeStartW, resizeStartH;

    private final class ResizeGrip extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(3);
        ResizeGrip() {
            super(FeatureActivity.this);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(0xFF263243);
            bg.setCornerRadius(dp(12));
            bg.setStroke(dp(1),0x557B8BA2);
            setBackground(bg);
        }
        @Override protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            paint.setColor(0xFFD3DDEA);
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.8f));
            paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            for(int i=0;i<3;i++) {
                float off=dp(i*5);
                android.graphics.RectF r=new android.graphics.RectF(getWidth()-dp(28)+off,getHeight()-dp(24),getWidth()-dp(6),getHeight()-dp(2)+off);
                canvas.drawArc(r,180,90,false,paint);
            }
            paint.setStyle(android.graphics.Paint.Style.FILL);
        }
    }

    private void requestScreenShare() {
        if (ScreenCaptureService.latestBitmap != null) { message("Berbagi layar sudah aktif."); return; }
        startActivityForResult(new Intent(this,ScreenCapturePermissionActivity.class),REQ_CAPTURE);
    }
    private void onCaptureReady(Runnable action) {
        handler.postDelayed(() -> {
            if (ScreenCaptureService.latestBitmap == null) message("Belum ada gambar layar. Coba lagi setelah tampilan berubah.");
            else action.run();
        }, 1200);
    }

    private void buildTranslate() {
        add(label("Terjemahkan teks di layar ke Bahasa Indonesia",16));
        add(btn("Aktifkan berbagi layar",this::requestScreenShare));
        add(btn("Tangkap layar dan terjemahkan",()->{
            if(ScreenCaptureService.latestBitmap==null){requestScreenShare();return;}
            runOcr(true,null);
        }));
        add(btn("Tampilkan teks layar (OCR)",()->{
            if(ScreenCaptureService.latestBitmap==null){requestScreenShare();return;}
            runOcr(false,null);
        }));
        add(label("Terjemahan memakai pengenalan teks di perangkat. Unduhan model bahasa mungkin diperlukan saat pertama kali.",12));
    }

    private void buildCopy() {
        add(label("Ambil teks yang terlihat di layar lalu salin.",16));
        add(btn("Aktifkan berbagi layar",this::requestScreenShare));
        add(btn("Pindai teks layar",()->{
            if(ScreenCaptureService.latestBitmap==null){requestScreenShare();return;}
            runOcr(false, text -> {
                ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("FloatTools OCR",text));
                message("Teks berhasil disalin.");
            });
        }));
    }

    private interface TextCallback { void done(String value); }
    private void runOcr(boolean translate, TextCallback callback) {
        Bitmap bmp=ScreenCaptureService.latestBitmap;
        if(bmp==null){message("Belum ada hasil berbagi layar.");return;}
        TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        recognizer.process(InputImage.fromBitmap(bmp,0))
            .addOnSuccessListener(result -> {
                String text=result.getText();
                recognizer.close();
                if(text.trim().isEmpty()){message("Tidak ditemukan teks pada layar.");return;}
                if(callback!=null){callback.done(text);return;}
                if(!translate){showTextResult("Teks layar",text);return;}
                translateText(text);
            })
            .addOnFailureListener(e->{recognizer.close();message("OCR gagal: "+e.getMessage());});
    }
    private void translateText(String text) {
        LanguageIdentification.getClient().identifyLanguage(text)
            .addOnSuccessListener(source -> {
                String sourceCode=TranslateLanguage.fromLanguageTag(source);
                if(sourceCode==null || "und".equals(source)) { showTextResult("Teks layar",text+"\n\nBahasa tidak dikenali untuk terjemahan otomatis."); return; }
                if(TranslateLanguage.INDONESIAN.equals(sourceCode)){showTextResult("Hasil",text);return;}
                TranslatorOptions options=new TranslatorOptions.Builder()
                    .setSourceLanguage(sourceCode).setTargetLanguage(TranslateLanguage.INDONESIAN).build();
                Translator translator=Translation.getClient(options);
                translator.downloadModelIfNeeded()
                    .addOnSuccessListener(v -> translator.translate(text)
                        .addOnSuccessListener(translated->{translator.close();showTextResult("Terjemahan Indonesia",translated);})
                        .addOnFailureListener(e->{translator.close();message("Terjemahan gagal: "+e.getMessage());}))
                    .addOnFailureListener(e->{translator.close();message("Gagal mengunduh model bahasa: "+e.getMessage());});
            })
            .addOnFailureListener(e->message("Deteksi bahasa gagal: "+e.getMessage()));
    }
    private void showTextResult(String title,String body) {
        if ("Terjemahan Indonesia".equals(title)) {
            Intent overlay=new Intent(this,TranslationOverlayService.class);
            overlay.putExtra("overlay_text",body);
            startService(overlay);
        }
        page.removeAllViews(); add(label(title,18));
        EditText text=input("Hasil"); text.setText(body); text.setMinLines(8); add(text);
        add(btn("Salin hasil",()->{
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(title,text.getText().toString()));
            message("Disalin.");
        }));
        add(btn("Kembali",()->{finish();}));
    }

    private void buildBrowser() {
        add(label("Pencarian Google di dalam FloatTools",16));
        EditText query=input("Cari di Google..."); add(query);
        WebView web=new WebView(this); web.getSettings().setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient());
        add(btn("Cari",()->{
            String q=query.getText().toString().trim();
            if(q.isEmpty())return;
            web.loadUrl("https://www.google.com/search?q="+Uri.encode(q));
        }));
        add(btn("Buka situs melalui alamat",()->{
            String q=query.getText().toString().trim();
            if(q.isEmpty())return;
            String url=q.startsWith("http://")||q.startsWith("https://")?q:"https://"+q;
            web.loadUrl(url);
        }));
        page.addView(web,new LinearLayout.LayoutParams(-1,dp(520)));
        add(btn("Aktifkan berbagi layar",this::requestScreenShare));
        EditText cx=input("Crop X");cx.setInputType(2);add(cx);
        EditText cy=input("Crop Y");cy.setInputType(2);add(cy);
        EditText cw=input("Lebar crop");cw.setInputType(2);add(cw);
        EditText ch=input("Tinggi crop");ch.setInputType(2);add(ch);
        ImageView cropImage=new ImageView(this);cropImage.setAdjustViewBounds(true);
        page.addView(cropImage,new LinearLayout.LayoutParams(-1,dp(220)));
        add(btn("Crop area layar",()->{
            Bitmap source=ScreenCaptureService.latestBitmap;
            if(source==null){message("Aktifkan berbagi layar dulu.");return;}
            try{
                int x=Integer.parseInt(cx.getText().toString()),y=Integer.parseInt(cy.getText().toString());
                int w=Integer.parseInt(cw.getText().toString()),h=Integer.parseInt(ch.getText().toString());
                if(x<0||y<0||w<1||h<1||x+w>source.getWidth()||y+h>source.getHeight())throw new Exception();
                currentBitmap=Bitmap.createBitmap(source,x,y,w,h);cropImage.setImageBitmap(currentBitmap);message("Area layar berhasil dipotong.");
            }catch(Exception e){message("Koordinat crop tidak valid atau di luar layar.");}
        }));
        add(btn("OCR hasil crop",()->{
            if(currentBitmap==null){message("Crop layar terlebih dahulu.");return;}
            TextRecognizer r=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            r.process(InputImage.fromBitmap(currentBitmap,0)).addOnSuccessListener(v->{r.close();showTextResult("Teks crop",v.getText());})
                .addOnFailureListener(e->{r.close();message("OCR gagal.");});
        }));
    }

    private void buildCalculator() {
        add(label("Kalkulator",18));
        EditText expr=input("Contoh: (12 + 5) * 3 / 2"); add(expr);
        TextView result=label("Hasil: ",20); result.setTextColor(0xFF8DE1B3); add(result);
        add(btn("Hitung",()->{
            try { result.setText("Hasil: "+new MathParser(expr.getText().toString()).parse()); }
            catch(Exception e){result.setText("Periksa kembali perhitungannya.");}
        }));
        String[] keys={"7","8","9","÷","4","5","6","×","1","2","3","−","0",".","(",")","+","=","C"};
        for(int i=0;i<keys.length;i+=4){
            LinearLayout row=new LinearLayout(this);
            for(int j=i;j<Math.min(i+4,keys.length);j++){
                String k=keys[j]; Button b=btn(k,()->{
                    if("C".equals(k))expr.setText("");
                    else if("=".equals(k)){try{result.setText("Hasil: "+new MathParser(expr.getText().toString()).parse());}catch(Exception ex){result.setText("Ekspresi tidak valid.");}}
                    else expr.append("÷".equals(k)?"/":"×".equals(k)?"*":"−".equals(k)?"-":k);
                });
                row.addView(b,new LinearLayout.LayoutParams(0,dp(50),1));
            }
            add(row);
        }
    }

    private static class MathParser {
        private final String s; private int p=0;
        MathParser(String s){this.s=s.replace(" ","");}
        double parse(){double v=expression();if(p<s.length())throw new IllegalArgumentException();return v;}
        double expression(){double v=term();while(p<s.length()){char c=s.charAt(p);if(c!='+'&&c!='-')break;p++;double n=term();v=c=='+'?v+n:v-n;}return v;}
        double term(){double v=factor();while(p<s.length()){char c=s.charAt(p);if(c!='*'&&c!='/')break;p++;double n=factor();if(c=='/'&&n==0)throw new ArithmeticException();v=c=='*'?v*n:v/n;}return v;}
        double factor(){if(p<s.length()&&s.charAt(p)=='-'){p++;return -factor();}if(p<s.length()&&s.charAt(p)=='('){p++;double v=expression();if(p>=s.length()||s.charAt(p++)!=')')throw new IllegalArgumentException();return v;}int start=p;while(p<s.length()&&(Character.isDigit(s.charAt(p))||s.charAt(p)=='.'))p++;if(start==p)throw new IllegalArgumentException();return Double.parseDouble(s.substring(start,p));}
    }

    private void buildNotes() {
        add(label("Catatan tersimpan di perangkat ini",16));
        SharedPreferences prefs=getSharedPreferences("floattools_notes",MODE_PRIVATE);
        EditText note=input("Tulis catatan..."); note.setMinLines(12); note.setText(prefs.getString("body","")); add(note);
        add(btn("Simpan catatan",()->{prefs.edit().putString("body",note.getText().toString()).apply();message("Catatan tersimpan.");}));
        add(btn("Hapus catatan",()->{note.setText("");prefs.edit().remove("body").apply();}));
    }

    private void buildMusic() {
        add(label("Pemutar musik dari file di perangkat",16));
        add(btn("Pilih file musik",()->pick("audio/*")));
        add(btn("Putar",()->{if(player!=null&&playerReady)player.start();else message("Pilih file musik dulu atau tunggu persiapan selesai.");}));
        add(btn("Jeda",()->{if(player!=null&&player.isPlaying())player.pause();}));
        add(btn("Berhenti",()->{if(player!=null){player.stop();player.release();player=null;}}));
    }

    private void buildGallery(boolean editor) {
        add(label(editor?"Photo Editor sederhana":"Galeri di dalam FloatTools",16));
        imageView=new ImageView(this); imageView.setAdjustViewBounds(true); imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        page.addView(imageView,new LinearLayout.LayoutParams(-1,dp(350)));
        add(btn("Pilih foto dari perangkat",()->pick("image/*")));
        if(editor){
            add(btn("Putar 90°",()->{
                if(currentBitmap==null)return;
                Matrix m=new Matrix();m.postRotate(90);
                currentBitmap=Bitmap.createBitmap(currentBitmap,0,0,currentBitmap.getWidth(),currentBitmap.getHeight(),m,true);
                imageView.setImageBitmap(currentBitmap);
            }));
            add(btn("Simpan hasil edit",()->{if(currentBitmap!=null)saveImage(currentBitmap,"FloatTools_Edit");}));
        }
    }

    private void buildScreenshot() {
        add(label("Tangkapan layar menggunakan izin berbagi layar Android.",16));
        add(btn("Mulai berbagi layar",this::requestScreenShare));
        add(btn("Ambil dan simpan screenshot",()->{
            Bitmap b=ScreenCaptureService.latestBitmap;
            if(b==null){requestScreenShare();return;}
            saveImage(b,"FloatTools_Screenshot");
        }));
        add(btn("Hentikan berbagi layar",()->stopService(new Intent(this,ScreenCaptureService.class))));
    }

    private void buildDraw() {
        add(label("Mode gambar overlay",16));
        add(label("Catatan: lapisan gambar menerima sentuhan pada area layar ketika sedang aktif. Matikan mode gambar untuk kembali menyentuh aplikasi di bawahnya.",13));
        add(btn("Mulai menggambar di layar",()->{
            Intent i=new Intent(this,DrawOverlayService.class);
            startService(i);
            message("Lapisan gambar aktif. Kembali ke FloatTools untuk menghentikannya.");
        }));
        add(btn("Hentikan mode gambar",()->stopService(new Intent(this,DrawOverlayService.class))));
    }

    private void buildScreenRecord() {
        add(label("Perekam layar Android",16));
        add(btn("Aktifkan berbagi layar",this::requestScreenShare));
        add(btn("Mulai rekam layar",()->{
            if(ScreenCaptureService.latestBitmap==null){requestScreenShare();return;}
            Intent i=new Intent(this,ScreenCaptureService.class);i.setAction(ScreenCaptureService.ACTION_RECORD);startService(i);
            message("Permintaan rekam dikirim.");
        }));
        add(btn("Hentikan rekaman",()->{
            Intent i=new Intent(this,ScreenCaptureService.class);i.setAction(ScreenCaptureService.ACTION_STOP_RECORD);startService(i);
        }));
        add(label("Video disimpan dalam folder Android/data/com.floattools.app/files/Movies/FloatTools.",12));
    }

    private void buildAssistive() {
        add(label("Tombol bantuan perangkat",16));
        if (getResources().getBoolean(R.bool.has_accessibility_service)) {
            add(label("Accessibility hanya dipakai saat kamu menekan tombol navigasi atau memulai auto-clicker. FloatTools tidak membaca isi jendela aplikasi.",13));
            add(btn("Aktifkan izin aksesibilitas",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
            add(btn("Kembali",()->{if(!AssistiveActions.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK))message("Aktifkan aksesibilitas FloatTools dulu.");}));
            add(btn("Beranda",()->{if(!AssistiveActions.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME))message("Aktifkan aksesibilitas FloatTools dulu.");}));
            add(btn("Aplikasi terbaru",()->{if(!AssistiveActions.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS))message("Aktifkan aksesibilitas FloatTools dulu.");}));
            if(Build.VERSION.SDK_INT>=24)add(btn("Layar terpisah",()->{
                if(!AssistiveActions.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN))message("Fitur split screen tidak tersedia pada perangkat ini.");
            }));
            add(btn("Panel notifikasi",()->AssistiveActions.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)));
            add(btn("Panel pengaturan cepat",()->AssistiveActions.globalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)));
        } else {
            add(label("Navigasi Back/Home, panel sistem, dan auto-clicker dinonaktifkan pada APK instalasi langsung. Fitur ini memerlukan Accessibility Service dan tersedia pada varian lengkap.",13));
        }
        add(btn("Aktifkan izin kamera untuk senter",()->requestPermissions(new String[]{android.Manifest.permission.CAMERA},818)));
        add(btn("Senter ON / OFF",()->toggleTorch()));
    }

    private boolean torchOn=false;
    private void toggleTorch() {
        if(Build.VERSION.SDK_INT>=23){
            if(checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                requestPermissions(new String[]{android.Manifest.permission.CAMERA},818);return;
            }
            try{
                android.hardware.camera2.CameraManager cm=(android.hardware.camera2.CameraManager)getSystemService(CAMERA_SERVICE);
                for(String id:cm.getCameraIdList()){
                    android.hardware.camera2.CameraCharacteristics c=cm.getCameraCharacteristics(id);
                    Boolean flash=c.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    if(Boolean.TRUE.equals(flash)){torchOn=!torchOn;cm.setTorchMode(id,torchOn);message(torchOn?"Senter menyala":"Senter mati");return;}
                }
                message("Flash tidak tersedia.");
            }catch(Exception e){message("Tidak dapat mengubah senter: "+e.getMessage());}
        }
    }

    private void buildAutoClicker() {
        add(label("Auto Clicker",16));
        if (!getResources().getBoolean(R.bool.has_accessibility_service)) {
            add(label("Fitur ini dinonaktifkan pada APK instalasi langsung karena memerlukan Accessibility Service. Gunakan hanya pada varian lengkap yang ditinjau dan didistribusikan sesuai kebijakan Google.",13));
            return;
        }
        add(label("Klik hanya dijalankan setelah kamu menekan Mulai dan dapat dihentikan kapan saja.",13));
        EditText x=input("Koordinat X (contoh 540)");x.setInputType(2);add(x);
        EditText y=input("Koordinat Y (contoh 960)");y.setInputType(2);add(y);
        EditText delay=input("Jeda antar klik dalam ms (minimal 120)");delay.setInputType(2);delay.setText("500");add(delay);
        add(btn("Aktifkan izin aksesibilitas",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        add(btn("Mulai auto click",()->{
            try {
                int px=Integer.parseInt(x.getText().toString()),py=Integer.parseInt(y.getText().toString()),ms=Integer.parseInt(delay.getText().toString());
                if(!AssistiveActions.startAutoClick(px,py,ms))message("Aktifkan FloatTools Accessibility Service dulu.");
                else message("Auto click aktif. Kembali ke sini untuk menghentikan.");
            }catch(Exception e){message("Isi koordinat X, Y, dan jeda dengan angka.");}
        }));
        add(btn("Hentikan auto click",AssistiveActions::stopAutoClicker));
    }

    private void buildClock() {
        TextView time=label("",26); add(time);
        clockTicker=new Runnable(){@Override public void run(){
            time.setText(new SimpleDateFormat("EEEE, dd MMM yyyy\nHH:mm:ss",new Locale("id","ID")).format(new Date()));
            handler.postDelayed(this,1000);
        }};handler.post(clockTicker);

        add(label("Alarm",17));
        EditText alarmTime=input("Jam alarm format HH:mm"); add(alarmTime);
        EditText alarmTitle=input("Nama alarm (opsional)"); add(alarmTitle);
        add(btn("Simpan alarm",()->{
            try{
                String[] parts=alarmTime.getText().toString().trim().split(":");
                int h=Integer.parseInt(parts[0]),m=Integer.parseInt(parts[1]);
                if(h<0||h>23||m<0||m>59)throw new Exception();
                Calendar c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,h);c.set(Calendar.MINUTE,m);c.set(Calendar.SECOND,0);
                if(c.getTimeInMillis()<=System.currentTimeMillis())c.add(Calendar.DAY_OF_YEAR,1);
                Intent ai=new Intent(this,AlarmReceiver.class);ai.putExtra("title",alarmTitle.getText().toString().trim());
                PendingIntent pi=PendingIntent.getBroadcast(this,4401,ai,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);
                if(Build.VERSION.SDK_INT>=23)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,c.getTimeInMillis(),pi);
                else am.set(AlarmManager.RTC_WAKEUP,c.getTimeInMillis(),pi);
                message("Alarm disetel untuk "+String.format(Locale.US,"%02d:%02d",h,m)+".");
            }catch(Exception e){message("Isi waktu alarm dengan format HH:mm.");}
        }));

        add(label("Stopwatch",17));
        TextView watch=label("00:00.0",22);add(watch);
        final Runnable[] watchTick=new Runnable[1];
        watchTick[0]=new Runnable(){@Override public void run(){
            if(stopwatchStart>0){
                long total=stopwatchElapsed+System.currentTimeMillis()-stopwatchStart;
                watch.setText(String.format(Locale.US,"%02d:%02d.%d",total/60000,(total/1000)%60,(total/100)%10));
                handler.postDelayed(this,100);
            }
        }};
        add(btn("Mulai / jeda stopwatch",()->{
            if(stopwatchStart==0){stopwatchStart=System.currentTimeMillis();handler.post(watchTick[0]);}
            else {stopwatchElapsed+=System.currentTimeMillis()-stopwatchStart;stopwatchStart=0;handler.removeCallbacks(watchTick[0]);
                long total=stopwatchElapsed;watch.setText(String.format(Locale.US,"%02d:%02d.%d",total/60000,(total/1000)%60,(total/100)%10));}
        }));
        add(btn("Reset stopwatch",()->{stopwatchStart=0;stopwatchElapsed=0;handler.removeCallbacks(watchTick[0]);watch.setText("00:00.0");}));

        add(label("Timer dan fokus",17));
        EditText seconds=input("Durasi timer dalam detik");seconds.setInputType(2);add(seconds);
        TextView timer=label("Timer belum berjalan",16);add(timer);
        add(btn("Mulai timer",()->startCountdown(seconds,timer)));
        add(btn("Fokus 25 menit",()->{
            seconds.setText("1500");startCountdown(seconds,timer);
        }));

        add(label("Jam dunia",17));
        TextView world=label("",14);add(world);
        worldTicker=new Runnable(){@Override public void run(){
            String[] zones={"Asia/Jakarta","Asia/Tokyo","Europe/London","America/New_York"};
            StringBuilder b=new StringBuilder();
            for(String z:zones)b.append(z).append(": ").append(new SimpleDateFormat("HH:mm",Locale.US){{setTimeZone(java.util.TimeZone.getTimeZone(z));}}.format(new Date())).append("\n");
            world.setText(b.toString());handler.postDelayed(this,30000);
        }};handler.post(worldTicker);
    }

    private void startCountdown(EditText seconds,TextView timer) {
        try{
            int value=Integer.parseInt(seconds.getText().toString());
            if(value<1||value>86400)throw new Exception();
            final long end=System.currentTimeMillis()+value*1000L;
            Runnable tick=new Runnable(){public void run(){
                long left=(end-System.currentTimeMillis())/1000;
                if(left<=0){timer.setText("Waktu habis");return;}
                timer.setText("Sisa "+(left/60)+" menit "+(left%60)+" detik");
                handler.postDelayed(this,1000);
            }};handler.post(tick);
        }catch(Exception e){message("Masukkan timer 1 sampai 86400 detik.");}
    }

    private void buildDictionary() {
        add(label("Kamus kata (pencarian definisi online)",16));
        EditText word=input("Masukkan kata Bahasa Inggris");add(word);
        TextView result=label("Definisi akan muncul di sini.",14);add(result);
        add(btn("Cari arti",()->{
            String q=word.getText().toString().trim();
            if(q.isEmpty())return;
            result.setText("Mencari...");
            new Thread(()->{
                String out=lookupWord(q);
                handler.post(()->result.setText(out));
            }).start();
        }));
    }
    private String lookupWord(String word) {
        HttpURLConnection c=null;
        try{
            c=(HttpURLConnection)new URL("https://api.dictionaryapi.dev/api/v2/entries/en/"+Uri.encode(word)).openConnection();
            c.setConnectTimeout(10000);c.setReadTimeout(15000);
            BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
            StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);
            JSONArray a=new JSONArray(b.toString());JSONObject entry=a.getJSONObject(0);
            JSONArray meanings=entry.getJSONArray("meanings");StringBuilder out=new StringBuilder(word+"\n");
            for(int i=0;i<meanings.length();i++){
                JSONObject m=meanings.getJSONObject(i);out.append("\n").append(m.optString("partOfSpeech")).append(": ");
                JSONArray defs=m.getJSONArray("definitions");
                for(int j=0;j<Math.min(3,defs.length());j++)out.append("\n• ").append(defs.getJSONObject(j).optString("definition"));
            }
            return out.toString();
        }catch(Exception e){return "Kata tidak ditemukan atau koneksi gagal.";}
        finally{if(c!=null)c.disconnect();}
    }

    private void buildColorPicker() {
        add(label("Pilih warna dari tangkapan layar menggunakan koordinat piksel.",16));
        add(btn("Aktifkan berbagi layar",this::requestScreenShare));
        EditText x=input("Posisi X (piksel)");x.setInputType(2);add(x);
        EditText y=input("Posisi Y (piksel)");y.setInputType(2);add(y);
        TextView color=label("HEX: belum dipilih",18);add(color);
        add(btn("Ambil warna pada koordinat",()->{
            Bitmap b=ScreenCaptureService.latestBitmap;if(b==null){message("Aktifkan berbagi layar dulu.");return;}
            try{
                int px=Integer.parseInt(x.getText().toString()),py=Integer.parseInt(y.getText().toString());
                if(px<0||py<0||px>=b.getWidth()||py>=b.getHeight())throw new Exception();
                int c=b.getPixel(px,py);String hex=String.format(Locale.US,"#%08X",c);color.setText("HEX: "+hex);
                ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Color",hex));
                message("Kode warna disalin.");
            }catch(Exception e){message("Koordinat di luar ukuran layar atau tidak valid.");}
        }));
    }

    private void buildDocumentScan() {
        add(label("Pemindai dokumen: pilih gambar dari kamera / file, lalu OCR.",16));
        imageView=new ImageView(this);imageView.setAdjustViewBounds(true);imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        page.addView(imageView,new LinearLayout.LayoutParams(-1,dp(300)));
        add(btn("Ambil foto melalui kamera",()->startActivityForResult(new Intent(this,DocumentCaptureActivity.class),REQ_DOCUMENT_CAMERA)));
        add(btn("Pilih foto dokumen dari file",()->pick("image/*")));
        add(btn("Baca teks dokumen (OCR)",()->{
            if(currentBitmap==null){message("Pilih gambar dokumen dulu.");return;}
            TextRecognizer r=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            r.process(InputImage.fromBitmap(currentBitmap,0)).addOnSuccessListener(v->{r.close();showTextResult("Hasil scan dokumen",v.getText());})
                .addOnFailureListener(e->{r.close();message("Scan gagal.");});
        }));
    }

    private void buildApps() {
        add(label("Daftar aplikasi yang terpasang. Android tidak mengizinkan APK lain berjalan sebagai jendela terpisah di dalam FloatTools; tombol Buka akan menjalankan aplikasi melalui sistem.",13));
        try{
            Intent query=new Intent(Intent.ACTION_MAIN,null);query.addCategory(Intent.CATEGORY_LAUNCHER);
            for(android.content.pm.ResolveInfo info:getPackageManager().queryIntentActivities(query,0)){
                String name=info.loadLabel(getPackageManager()).toString();
                String pkg=info.activityInfo.packageName;
                add(btn(name+"  ·  Buka",()->{
                    Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
                    if(launch!=null)startActivity(launch);else message("Aplikasi tidak dapat dibuka.");
                }));
            }
        }catch(Exception e){add(label("Daftar aplikasi tidak dapat dimuat.",13));}
    }

    private void pick(String type) {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);startActivityForResult(i,REQ_PICK);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQ_DOCUMENT_CAMERA && resultCode==RESULT_OK && data!=null){
            String path=data.getStringExtra("document_path");
            try { currentBitmap=BitmapFactory.decodeFile(path); if(imageView!=null)imageView.setImageBitmap(currentBitmap); message("Foto dokumen siap dipindai."); }
            catch(Exception e){message("Foto dokumen tidak dapat dibuka.");}
            return;
        }
        if(requestCode==REQ_CAPTURE && resultCode==RESULT_OK){
            message("Berbagi layar aktif.");
            return;
        }
        if(requestCode!=REQ_PICK||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try{
            if("Music".equals(feature)){
                if(player!=null){player.release();player=null;} playerReady=false;
                player=new MediaPlayer();
                player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                android.os.ParcelFileDescriptor pfd=getContentResolver().openFileDescriptor(uri,"r");
                player.setDataSource(pfd.getFileDescriptor());pfd.close();
                player.setOnPreparedListener(mp->{playerReady=true;mp.start();message("Musik diputar.");});
                player.setOnErrorListener((mp,what,extra)->{message("File musik tidak dapat diputar.");return true;});
                player.prepareAsync();
            }else{
                try(InputStream in=getContentResolver().openInputStream(uri)){currentBitmap=BitmapFactory.decodeStream(in);}
                if(currentBitmap==null){message("Format file gambar tidak didukung.");return;}
                if(imageView!=null)imageView.setImageBitmap(currentBitmap);
            }
        }catch(Exception e){message("File tidak dapat dibuka: "+e.getMessage());}
    }

    private void saveImage(Bitmap bitmap,String base) {
        try{
            ContentValues v=new ContentValues();v.put(MediaStore.Images.Media.DISPLAY_NAME,base+"_"+System.currentTimeMillis()+".png");
            v.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            if(Build.VERSION.SDK_INT>=29)v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/FloatTools");
            Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
            if(uri==null)throw new Exception("Gagal membuat file");
            try(OutputStream out=getContentResolver().openOutputStream(uri)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}
            message("Gambar disimpan di Pictures/FloatTools.");
        }catch(Exception e){message("Gagal menyimpan gambar: "+e.getMessage());}
    }

    @Override protected void onDestroy() {
        if(clockTicker!=null)handler.removeCallbacks(clockTicker);
        if(worldTicker!=null)handler.removeCallbacks(worldTicker);
        if(player!=null){try{player.release();}catch(Exception ignored){}player=null;} playerReady=false;
        try {
            Intent restore = new Intent(this,FloatingPanelService.class);
            restore.setAction(FloatingPanelService.ACTION_SHOW_EDGE);
            if(Build.VERSION.SDK_INT>=26) startForegroundService(restore); else startService(restore);
        } catch(Exception ignored) {}
        super.onDestroy();
    }
}
