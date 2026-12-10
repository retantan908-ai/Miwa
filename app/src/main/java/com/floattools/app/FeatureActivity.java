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
import android.view.MotionEvent;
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
    private Bitmap originalBitmap;
    private Runnable pendingCaptureAction;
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
        TextView t = new TextView(this); t.setText(text); t.setTextColor(0xFF27384B); t.setTextSize(size);
        t.setPadding(dp(8), dp(8), dp(8), dp(8)); return t;
    }
    private Button btn(String text, Runnable action) {
        Button b = new Button(this); b.setText(text); b.setAllCaps(false);
        b.setTextColor(0xFF26394D);
        android.graphics.drawable.GradientDrawable glass = new android.graphics.drawable.GradientDrawable();
        glass.setColor(0x99FFFFFF); glass.setCornerRadius(dp(18)); glass.setStroke(dp(1),0xBFFFFFFF);
        b.setBackground(glass); b.setElevation(dp(2)); b.setMinHeight(dp(42));
        b.setOnClickListener(v -> action.run()); return b;
    }
    private EditText input(String hint) {
        EditText e = new EditText(this); e.setSingleLine(false); e.setTextColor(0xFF27384B);
        e.setHintTextColor(0xFF75879A); e.setHint(hint); e.setPadding(dp(12),dp(8),dp(12),dp(8));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xBFFFFFFF); bg.setCornerRadius(dp(14)); bg.setStroke(dp(1),0xAFFFFFFF);
        e.setBackground(bg); return e;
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
        panelBg.setColor(0xDDF2F7FC);
        float radius = dp(26);
        panelBg.setCornerRadii(new float[]{radius,radius,0,0,0,0,radius,radius});
        panelBg.setStroke(dp(1),0xFFFFFFFF);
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
        status.setTextColor(0xFF62788E);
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
            bg.setColor(0xBFFFFFFF);
            bg.setCornerRadius(dp(12));
            bg.setStroke(dp(1),0xFFFFFFFF);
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

    private void captureThen(Runnable action) {
        Bitmap current = ScreenCaptureService.latestBitmap;
        if (current != null) { action.run(); return; }
        pendingCaptureAction = action;
        startActivityForResult(new Intent(this,ScreenCapturePermissionActivity.class),REQ_CAPTURE);
    }

    private void waitForFirstFrame(int attempt) {
        if (pendingCaptureAction == null) return;
        if (ScreenCaptureService.latestBitmap != null) {
            Runnable action = pendingCaptureAction;
            pendingCaptureAction = null;
            action.run();
            return;
        }
        if (attempt >= 25) {
            pendingCaptureAction = null;
            message("Izin layar aktif, tetapi gambar pertama belum diterima. Coba lagi.");
            return;
        }
        handler.postDelayed(() -> waitForFirstFrame(attempt+1),200);
    }

    private void buildTranslate() {
        add(label("Terjemahkan isi layar ke Bahasa Indonesia",16));
        add(label("Tekan tombol, izinkan berbagi layar pada dialog Android, lalu FloatTools membaca teks dari layar.",13));
        add(btn("Tangkap dan terjemahkan layar",()->captureThen(()->runOcr(true,null))));
        add(btn("Baca teks layar (OCR)",()->captureThen(()->runOcr(false,null))));
        add(label("Bahasa dideteksi otomatis. Model terjemahan mungkin perlu diunduh saat pertama digunakan.",12));
    }

    private void buildCopy() {
        add(label("Salin teks dari bagian layar yang terlihat.",16));
        add(label("FloatTools memakai OCR pada gambar layar yang kamu izinkan.",13));
        add(btn("Pindai layar dan salin teks",()->captureThen(()->runOcr(false,text -> {
            ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("FloatTools OCR",text));
            message("Teks berhasil disalin ke clipboard.");
        }))));
        add(btn("Pindai layar lalu terjemahkan",()->captureThen(()->runOcr(true,null))));
    }

    private interface TextCallback { void done(String value); }
    private void runOcr(boolean translate, TextCallback callback) {
        Bitmap bmp=ScreenCaptureService.latestBitmap;
        if(bmp==null){message("Belum ada gambar layar.");return;}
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
                if(sourceCode==null || "und".equals(source)) {
                    showTextResult("Teks layar",text+"\n\nBahasa tidak dikenali untuk terjemahan otomatis."); return;
                }
                if(TranslateLanguage.INDONESIAN.equals(sourceCode)){showTextResult("Hasil",text);return;}
                TranslatorOptions options=new TranslatorOptions.Builder()
                    .setSourceLanguage(sourceCode).setTargetLanguage(TranslateLanguage.INDONESIAN).build();
                Translator translator=Translation.getClient(options);
                translator.downloadModelIfNeeded()
                    .addOnSuccessListener(v -> translator.translate(text)
                        .addOnSuccessListener(translated->{translator.close();showTextResult("Terjemahan Indonesia",translated);})
                        .addOnFailureListener(e->{translator.close();message("Terjemahan gagal: "+e.getMessage());}))
                    .addOnFailureListener(e->{translator.close();message("Model bahasa gagal diunduh: "+e.getMessage());});
            })
            .addOnFailureListener(e->message("Deteksi bahasa gagal: "+e.getMessage()));
    }

    private void showTextResult(String title,String body) {
        if ("Terjemahan Indonesia".equals(title)) {
            Intent overlay=new Intent(this,TranslationOverlayService.class);
            overlay.putExtra("overlay_text",body);
            startService(overlay);
        }
        page.removeAllViews();
        add(label(title,18));
        EditText result=input("Hasil teks");
        result.setText(body); result.setMinLines(8); add(result);
        add(btn("Salin hasil",()->{
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(title,result.getText().toString()));
            message("Disalin.");
        }));
        add(btn("Tutup hasil",this::finish));
    }

    private void buildBrowser() {
        add(label("Browser mengambang",16));
        EditText query=input("Ketik alamat situs atau pencarian Google");
        add(query);
        WebView web=new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        add(btn("Cari di Google",()->{
            String q=query.getText().toString().trim();
            if(!q.isEmpty()) web.loadUrl("https://www.google.com/search?q="+Uri.encode(q));
        }));
        add(btn("Buka alamat situs",()->{
            String q=query.getText().toString().trim();
            if(q.isEmpty()) return;
            String url=q.startsWith("http://")||q.startsWith("https://")?q:"https://"+q;
            web.loadUrl(url);
        }));
        page.addView(web,new LinearLayout.LayoutParams(-1,dp(390)));
        add(btn("Ambil layar untuk crop visual",()->captureThen(()->showCropSelector())));
    }

    private void showCropSelector() {
        page.removeAllViews();
        add(label("Crop layar",18));
        add(label("Seret jari pada gambar untuk memilih area, lalu tekan Crop.",13));
        Bitmap source=ScreenCaptureService.latestBitmap;
        if(source==null){message("Frame layar tidak tersedia.");return;}
        ImageView preview=new ImageView(this);
        preview.setImageBitmap(source);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        page.addView(preview,new LinearLayout.LayoutParams(-1,dp(420)));
        final float[] points=new float[4];
        final boolean[] hasStart={false};
        preview.setOnTouchListener((v,e)->{
            float scale=Math.min(v.getWidth()/(float)source.getWidth(),v.getHeight()/(float)source.getHeight());
            float left=(v.getWidth()-source.getWidth()*scale)/2f;
            float top=(v.getHeight()-source.getHeight()*scale)/2f;
            float x=Math.max(0,Math.min(source.getWidth(),(e.getX()-left)/scale));
            float y=Math.max(0,Math.min(source.getHeight(),(e.getY()-top)/scale));
            if(e.getAction()==MotionEvent.ACTION_DOWN){points[0]=x;points[1]=y;hasStart[0]=true;return true;}
            if(e.getAction()==MotionEvent.ACTION_UP && hasStart[0]){points[2]=x;points[3]=y;message("Area dipilih.");return true;}
            return true;
        });
        ImageView resultView=new ImageView(this);
        resultView.setAdjustViewBounds(true);
        page.addView(resultView,new LinearLayout.LayoutParams(-1,dp(180)));
        add(btn("Crop area yang dipilih",()->{
            if(!hasStart[0]){message("Sentuh dan seret area pada gambar.");return;}
            int x=(int)Math.min(points[0],points[2]),y=(int)Math.min(points[1],points[3]);
            int w=(int)Math.abs(points[2]-points[0]),h=(int)Math.abs(points[3]-points[1]);
            if(w<12||h<12){message("Area crop terlalu kecil.");return;}
            currentBitmap=Bitmap.createBitmap(source,x,y,w,h);
            originalBitmap=currentBitmap.copy(Bitmap.Config.ARGB_8888,true);
            resultView.setImageBitmap(currentBitmap);
            message("Crop selesai.");
        }));
        add(btn("Baca teks dari crop",()->{
            if(currentBitmap==null){message("Crop dulu.");return;}
            TextRecognizer r=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            r.process(InputImage.fromBitmap(currentBitmap,0))
                .addOnSuccessListener(v->{r.close();showTextResult("Teks crop",v.getText());})
                .addOnFailureListener(e->{r.close();message("OCR gagal.");});
        }));
        add(btn("Simpan crop",()->{if(currentBitmap!=null)saveImage(currentBitmap,"FloatTools_Crop");}));
    }

    private void buildCalculator() {
        add(label("Kalkulator",18));
        EditText expr=input("Masukkan angka atau gunakan tombol");
        expr.setSingleLine(true);
        expr.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        expr.setTextSize(22);
        add(expr);
        TextView result=label("0",28);
        result.setTextColor(0xFF176A56);
        add(result);
        String[] keys={"7","8","9","÷","4","5","6","×","1","2","3","−","0",".","(",")","+","=","C","⌫"};
        for(int i=0;i<keys.length;i+=4){
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            for(int j=i;j<Math.min(i+4,keys.length);j++){
                String key=keys[j];
                Button b=btn(key,()->{
                    if("C".equals(key)){expr.setText("");result.setText("0");}
                    else if("⌫".equals(key)){
                        int n=expr.length(); if(n>0)expr.getText().delete(n-1,n);
                    } else if("=".equals(key)){
                        try{double value=new MathParser(expr.getText().toString()).parse();result.setText(String.valueOf(value));}
                        catch(Exception e){result.setText("Ekspresi tidak valid");}
                    } else {
                        expr.append("÷".equals(key)?"/":"×".equals(key)?"*":"−".equals(key)?"-":key);
                    }
                });
                row.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
            }
            add(row);
        }
        add(btn("Salin hasil",()->{
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Hasil kalkulator",result.getText()));
            message("Hasil disalin.");
        }));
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
        add(label("Catatan lokal",16));
        SharedPreferences prefs=getSharedPreferences("floattools_notes",MODE_PRIVATE);
        EditText note=input("Tulis catatan di sini...");
        note.setMinLines(10);
        note.setText(prefs.getString("body",""));
        add(note);
        TextView saved=label("Disimpan otomatis saat kamu mengetik.",12);
        saved.setTextColor(0xFF60788F);
        add(saved);
        note.addTextChangedListener(new android.text.TextWatcher(){
            private Runnable saveTask;
            @Override public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            @Override public void onTextChanged(CharSequence s,int st,int before,int count){
                if(saveTask!=null)handler.removeCallbacks(saveTask);
                String value=s.toString();
                saveTask=()->prefs.edit().putString("body",value).apply();
                handler.postDelayed(saveTask,350);
            }
            @Override public void afterTextChanged(android.text.Editable e){}
        });
        add(btn("Simpan sekarang",()->{prefs.edit().putString("body",note.getText().toString()).apply();message("Catatan tersimpan.");}));
        add(btn("Salin catatan",()->{
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Catatan",note.getText().toString()));
            message("Catatan disalin.");
        }));
        add(btn("Hapus catatan",()->{note.setText("");prefs.edit().remove("body").apply();message("Catatan dihapus.");}));
    }

    private void buildMusic() {
        add(label("Pemutar musik dari file perangkat",16));
        add(label("Pilih audio lewat pemilih file Android.",12));
        add(btn("Pilih lagu / audio",()->pick("audio/*")));
        add(btn("Putar",()->{
            if(player!=null&&playerReady){player.start();message("Musik diputar.");}
            else message("Pilih file musik dulu dan tunggu hingga siap.");
        }));
        add(btn("Jeda",()->{if(player!=null&&player.isPlaying())player.pause();}));
        add(btn("Lanjutkan",()->{if(player!=null&&playerReady&&!player.isPlaying())player.start();}));
        add(btn("Berhenti",()->{
            if(player!=null){try{player.stop();player.release();}catch(Exception ignored){}player=null;playerReady=false;}
            message("Pemutar dihentikan.");
        }));
        add(label("Saat file audio dipilih, pemutar akan menyiapkannya sebelum tombol Putar digunakan.",12));
    }

    private void buildGallery(boolean editor) {
        if(editor){
            add(label("Photo Editor",18));
            imageView=new ImageView(this);
            imageView.setAdjustViewBounds(true);
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            page.addView(imageView,new LinearLayout.LayoutParams(-1,dp(300)));
            add(btn("Pilih foto",()->pick("image/*")));
            add(btn("Putar 90°",()->transformPhoto(0)));
            add(btn("Balik horizontal",()->transformPhoto(1)));
            add(btn("Balik vertikal",()->transformPhoto(2)));
            add(btn("Filter hitam-putih",()->applyPhotoFilter(1)));
            add(btn("Filter sepia",()->applyPhotoFilter(2)));
            add(btn("Crop tengah",()->cropPhotoCenter()));
            add(btn("Reset ke foto asli",()->{
                if(originalBitmap!=null){currentBitmap=originalBitmap.copy(Bitmap.Config.ARGB_8888,true);imageView.setImageBitmap(currentBitmap);}
            }));
            add(btn("Simpan hasil edit",()->{if(currentBitmap!=null)saveImage(currentBitmap,"FloatTools_Edit");else message("Pilih foto dulu.");}));
            return;
        }
        add(label("Galeri perangkat",18));
        add(label("Izinkan akses foto untuk menampilkan thumbnail dalam panel ini.",12));
        galleryGrid = new LinearLayout(this);
        galleryGrid.setOrientation(LinearLayout.VERTICAL);
        add(galleryGrid);
        loadGallery();
        add(btn("Pilih foto lewat pemilih Android",()->pick("image/*")));
    }

    private LinearLayout galleryGrid;

    private void loadGallery() {
        if(Build.VERSION.SDK_INT>=34) {
            boolean full=checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)==android.content.pm.PackageManager.PERMISSION_GRANTED;
            boolean selected=checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")==android.content.pm.PackageManager.PERMISSION_GRANTED;
            if(!full&&!selected){requestPermissions(new String[]{android.Manifest.permission.READ_MEDIA_IMAGES,"android.permission.READ_MEDIA_VISUAL_USER_SELECTED"},912);return;}
        } else if(Build.VERSION.SDK_INT>=33) {
            if(checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                requestPermissions(new String[]{android.Manifest.permission.READ_MEDIA_IMAGES},912);return;
            }
        } else if(Build.VERSION.SDK_INT>=23) {
            if(checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},912);return;
            }
        }
        if(galleryGrid==null)return;
        galleryGrid.removeAllViews();
        android.database.Cursor cursor=null;
        try{
            String[] projection={MediaStore.Images.Media._ID};
            cursor=getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,projection,null,null,MediaStore.Images.Media.DATE_ADDED+" DESC");
            if(cursor==null||cursor.getCount()==0){galleryGrid.addView(label("Belum ada foto yang bisa ditampilkan.",13));return;}
            LinearLayout row=null;int count=0;
            int idCol=cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            while(cursor.moveToNext() && count<72){
                long id=cursor.getLong(idCol);
                Uri uri=Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,String.valueOf(id));
                if(count%3==0){row=new LinearLayout(this);row.setGravity(Gravity.CENTER);galleryGrid.addView(row);}
                ImageView thumb=new ImageView(this);
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(104),1);
                lp.setMargins(dp(3),dp(3),dp(3),dp(3));
                row.addView(thumb,lp);
                try{
                    Bitmap b;
                    if(Build.VERSION.SDK_INT>=29)b=getContentResolver().loadThumbnail(uri,new android.util.Size(180,180),null);
                    else {
                        android.graphics.BitmapFactory.Options opts=new android.graphics.BitmapFactory.Options();
                        opts.inSampleSize=4;
                        try(InputStream in=getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,opts);}
                    }
                    thumb.setImageBitmap(b);
                }catch(Exception ignored){}
                thumb.setOnClickListener(v->{
                    try(InputStream in=getContentResolver().openInputStream(uri)){
                        currentBitmap=BitmapFactory.decodeStream(in);
                        if(currentBitmap!=null){originalBitmap=currentBitmap.copy(Bitmap.Config.ARGB_8888,true);showSelectedGalleryImage(uri);}
                    }catch(Exception e){message("Foto tidak dapat dibuka.");}
                });
                count++;
            }
        }catch(Exception e){galleryGrid.addView(label("Galeri gagal dimuat: "+e.getMessage(),12));}
        finally{if(cursor!=null)cursor.close();}
    }

    private void showSelectedGalleryImage(Uri uri) {
        page.removeAllViews();
        add(label("Foto dipilih",18));
        ImageView preview=new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setImageBitmap(currentBitmap);
        page.addView(preview,new LinearLayout.LayoutParams(-1,dp(420)));
        add(btn("Sunting foto",()->{buildShell();buildGallery(true);imageView.setImageBitmap(currentBitmap);}));
        add(btn("Bagikan foto",()->{
            Intent share=new Intent(Intent.ACTION_SEND);share.setType("image/*");share.putExtra(Intent.EXTRA_STREAM,uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(share,"Bagikan foto"));
        }));
        add(btn("Kembali ke galeri",()->{buildShell();buildGallery(false);}));
    }

    private void transformPhoto(int mode) {
        if(currentBitmap==null){message("Pilih foto terlebih dahulu.");return;}
        Matrix matrix=new Matrix();
        if(mode==0)matrix.postRotate(90);
        else if(mode==1){matrix.setScale(-1,1);matrix.postTranslate(currentBitmap.getWidth(),0);}
        else {matrix.setScale(1,-1);matrix.postTranslate(0,currentBitmap.getHeight());}
        currentBitmap=Bitmap.createBitmap(currentBitmap,0,0,currentBitmap.getWidth(),currentBitmap.getHeight(),matrix,true);
        imageView.setImageBitmap(currentBitmap);
    }

    private void applyPhotoFilter(int mode) {
        if(currentBitmap==null){message("Pilih foto terlebih dahulu.");return;}
        android.graphics.ColorMatrix cm=new android.graphics.ColorMatrix();
        if(mode==1)cm.setSaturation(0);
        else cm.set(new float[]{
            0.393f,0.769f,0.189f,0,0,
            0.349f,0.686f,0.168f,0,0,
            0.272f,0.534f,0.131f,0,0,
            0,0,0,1,0
        });
        Bitmap out=Bitmap.createBitmap(currentBitmap.getWidth(),currentBitmap.getHeight(),Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas=new android.graphics.Canvas(out);
        android.graphics.Paint paint=new android.graphics.Paint(3);
        paint.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
        canvas.drawBitmap(currentBitmap,0,0,paint);
        currentBitmap=out;
        imageView.setImageBitmap(currentBitmap);
    }

    private void cropPhotoCenter() {
        if(currentBitmap==null){message("Pilih foto terlebih dahulu.");return;}
        int x=currentBitmap.getWidth()/10,y=currentBitmap.getHeight()/10;
        int w=currentBitmap.getWidth()-2*x,h=currentBitmap.getHeight()-2*y;
        currentBitmap=Bitmap.createBitmap(currentBitmap,x,y,w,h);
        imageView.setImageBitmap(currentBitmap);
    }

    private void buildScreenshot() {
        add(label("Screenshot layar Android",16));
        add(label("Tangkapan layar meminta persetujuan dialog sistem.",12));
        ImageView preview=new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        page.addView(preview,new LinearLayout.LayoutParams(-1,dp(280)));
        add(btn("Ambil screenshot",()->captureThen(()->{
            Bitmap b=ScreenCaptureService.latestBitmap;
            if(b==null){message("Frame layar belum tersedia.");return;}
            preview.setImageBitmap(b);
            saveImage(b,"FloatTools_Screenshot");
        })));
        add(btn("Perbarui preview saja",()->captureThen(()->preview.setImageBitmap(ScreenCaptureService.latestBitmap))));
        add(btn("Hentikan berbagi layar",()->stopService(new Intent(this,ScreenCaptureService.class))));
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
        add(label("Menggambar di atas aplikasi",16));
        add(label("Mode gambar menangkap sentuhan saat menggambar. Pada toolbar, pilih Sentuh agar sentuhan bisa diteruskan ke aplikasi di bawahnya.",13));
        add(btn("Mulai menggambar",()->{
            startService(new Intent(this,DrawOverlayService.class));
            message("Toolbar gambar muncul di atas layar.");
        }));
        add(btn("Hentikan gambar",()->{
            Intent stop=new Intent(this,DrawOverlayService.class);stop.setAction("STOP");startService(stop);
        }));
    }

    private void buildScreenRecord() {
        add(label("Perekam layar",16));
        add(label("Setujui dialog berbagi layar Android. FloatTools mulai merekam setelah frame pertama siap.",13));
        add(btn("Mulai merekam layar",()->captureThen(()->{
            Intent i=new Intent(this,ScreenCaptureService.class);
            i.setAction(ScreenCaptureService.ACTION_RECORD);
            startService(i);
            message("Permintaan perekaman dikirim. Lihat notifikasi untuk status.");
        })));
        add(btn("Hentikan dan simpan rekaman",()->{
            Intent i=new Intent(this,ScreenCaptureService.class);
            i.setAction(ScreenCaptureService.ACTION_STOP_RECORD);
            startService(i);
            message("Permintaan menghentikan rekaman dikirim.");
        }));
        add(label("File disimpan di folder Android/data/com.floattools.app/files/Movies/FloatTools.",12));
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
        add(label("Kamus Bahasa Indonesia dan Inggris",16));
        EditText word=input("Masukkan kata yang dicari");
        add(word);
        TextView result=label("Arti kata akan muncul di sini.",14);
        add(result);
        add(btn("Cari arti",()->{
            String q=word.getText().toString().trim();
            if(q.isEmpty())return;
            result.setText("Mencari arti...");
            new Thread(()->{
                String out=lookupWord(q);
                handler.post(()->result.setText(out));
            }).start();
        }));
        add(btn("Salin arti",()->{
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Kamus",result.getText()));
            message("Arti disalin.");
        }));
    }

    private String lookupWord(String word) {
        HttpURLConnection c=null;
        try{
            String encoded=Uri.encode(word);
            c=(HttpURLConnection)new URL("https://id.wiktionary.org/w/api.php?action=query&format=json&prop=extracts&explaintext=1&exintro=1&titles="+encoded).openConnection();
            c.setConnectTimeout(10000);c.setReadTimeout(15000);
            BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
            StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);
            JSONObject root=new JSONObject(b.toString()).getJSONObject("query").getJSONObject("pages");
            java.util.Iterator<String> ids=root.keys();
            while(ids.hasNext()){
                JSONObject p=root.getJSONObject(ids.next());
                String extract=p.optString("extract","");
                if(!extract.isEmpty())return word+"\n\n"+extract;
            }
        }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
        c=null;
        try{
            c=(HttpURLConnection)new URL("https://api.dictionaryapi.dev/api/v2/entries/en/"+Uri.encode(word)).openConnection();
            c.setConnectTimeout(10000);c.setReadTimeout(15000);
            BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
            StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);
            JSONArray a=new JSONArray(b.toString());JSONObject entry=a.getJSONObject(0);
            JSONArray meanings=entry.getJSONArray("meanings");StringBuilder out=new StringBuilder(word+" (English)\n");
            for(int i=0;i<meanings.length();i++){
                JSONObject m=meanings.getJSONObject(i);out.append("\n").append(m.optString("partOfSpeech")).append(": ");
                JSONArray defs=m.getJSONArray("definitions");
                for(int j=0;j<Math.min(3,defs.length());j++)out.append("\n• ").append(defs.getJSONObject(j).optString("definition"));
            }
            return out.toString();
        }catch(Exception e){return "Arti tidak ditemukan. Coba ejaan lain atau periksa koneksi internet.";}
        finally{if(c!=null)c.disconnect();}
    }

    private void buildColorPicker() {
        add(label("Color Picker layar",16));
        add(label("Ambil tampilan layar, lalu sentuh titik warna yang ingin diambil.",13));
        ImageView preview=new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setAdjustViewBounds(true);
        page.addView(preview,new LinearLayout.LayoutParams(-1,dp(420)));
        TextView sample=label("Sentuh gambar untuk memilih warna.",14);
        add(sample);
        View swatch=new View(this);
        android.graphics.drawable.GradientDrawable swatchBg=new android.graphics.drawable.GradientDrawable();
        swatchBg.setColor(0xFFE1E8EF);swatchBg.setCornerRadius(dp(14));swatchBg.setStroke(dp(1),0xFFFFFFFF);
        swatch.setBackground(swatchBg);
        add(swatch);
        add(btn("Ambil tampilan layar",()->captureThen(()->preview.setImageBitmap(ScreenCaptureService.latestBitmap))));
        preview.setOnTouchListener((v,e)->{
            if(e.getAction()!=MotionEvent.ACTION_UP)return true;
            Bitmap b=ScreenCaptureService.latestBitmap;
            if(b==null){message("Ambil tampilan layar terlebih dahulu.");return true;}
            float scale=Math.min(v.getWidth()/(float)b.getWidth(),v.getHeight()/(float)b.getHeight());
            float left=(v.getWidth()-b.getWidth()*scale)/2f;
            float top=(v.getHeight()-b.getHeight()*scale)/2f;
            int px=(int)((e.getX()-left)/scale),py=(int)((e.getY()-top)/scale);
            if(px<0||py<0||px>=b.getWidth()||py>=b.getHeight())return true;
            int color=b.getPixel(px,py);
            String hex=String.format(Locale.US,"#%02X%02X%02X",Color.red(color),Color.green(color),Color.blue(color));
            sample.setText(hex+"  ·  RGB "+Color.red(color)+", "+Color.green(color)+", "+Color.blue(color));
            swatch.setBackgroundColor(color);
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("FloatTools Color",hex));
            message("Kode warna disalin.");
            return true;
        });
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
        add(label("Pilih aplikasi yang terpasang. FloatTools meminta Android membuka jendela kecil (freeform) bila perangkat dan aplikasi mendukungnya. Jika tidak, Android dapat membukanya layar penuh.",13));
        try{
            Intent query=new Intent(Intent.ACTION_MAIN,null);query.addCategory(Intent.CATEGORY_LAUNCHER);
            for(android.content.pm.ResolveInfo info:getPackageManager().queryIntentActivities(query,0)){
                String name=info.loadLabel(getPackageManager()).toString();
                String pkg=info.activityInfo.packageName;
                add(btn(name+"  ·  Buka",()->{
                    Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
                    if(launch!=null) {
                        if(Build.VERSION.SDK_INT>=24) {
                            android.app.ActivityOptions options=android.app.ActivityOptions.makeBasic();
                            android.util.DisplayMetrics dm=new android.util.DisplayMetrics();
                            getWindowManager().getDefaultDisplay().getRealMetrics(dm);
                            android.graphics.Rect bounds=new android.graphics.Rect(dm.widthPixels/5,dm.heightPixels/8,dm.widthPixels*4/5,dm.heightPixels*7/8);
                            options.setLaunchBounds(bounds);
                            try{startActivity(launch,options.toBundle());}
                            catch(Exception ex){startActivity(launch);}
                        } else startActivity(launch);
                    } else message("Aplikasi tidak dapat dibuka.");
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
            try { currentBitmap=BitmapFactory.decodeFile(path); if(imageView!=null)imageView.setImageBitmap(currentBitmap);
                originalBitmap=currentBitmap.copy(Bitmap.Config.ARGB_8888,true); message("Foto dokumen siap dipindai."); }
            catch(Exception e){message("Foto dokumen tidak dapat dibuka.");}
            return;
        }
        if(requestCode==REQ_CAPTURE && resultCode==RESULT_OK){
            message("Berbagi layar aktif. Menunggu gambar pertama...");
            waitForFirstFrame(0);
            return;
        }
        if(requestCode==REQ_CAPTURE && resultCode!=RESULT_OK){
            pendingCaptureAction=null;
            message("Izin tangkap layar dibatalkan.");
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

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==912) {
            boolean granted=false;
            for(int result:grantResults) if(result==android.content.pm.PackageManager.PERMISSION_GRANTED) granted=true;
            if(granted) loadGallery();
            else message("Izin foto belum diberikan. Pakai tombol pemilih foto sebagai alternatif.");
        }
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
            startService(restore);
        } catch(Exception ignored) {}
        super.onDestroy();
    }
}
