package com.floattools.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.graphics.Color;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        WebView web = new WebView(this);
        web.setBackgroundColor(Color.rgb(12, 15, 24));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.loadDataWithBaseURL(null, page(), "text/html", "UTF-8", null);
        setContentView(web);
    }

    private String page() {
        return "<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1'>" +
        "<style>body{margin:0;background:#0c0f18;color:#f5f7ff;font:16px Arial;padding:22px}" +
        "h2{margin:8px 0 4px}.sub{color:#9da8bc;font-size:13px;margin-bottom:22px}" +
        ".grid{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}" +
        ".item{background:#171e2d;border:1px solid #29354b;border-radius:17px;padding:18px 12px;text-align:center}" +
        ".ico{font-size:26px;margin-bottom:8px}.item small{display:block;color:#9da8bc;margin-top:5px}" +
        ".note{margin-top:20px;color:#aab5c8;font-size:12px;line-height:1.5}</style></head><body>" +
        "<h2>FloatTools</h2><div class='sub'>Panel alat praktis</div><div class='grid'>" +
        tile("🌐","Browser","Pencarian web") + tile("🧮","Kalkulator","Hitung cepat") +
        tile("📝","Catatan","Catatan lokal") + tile("📷","Pemindai","Persiapan kamera & QR") +
        tile("🔎","Penerjemah","OCR dan terjemahan") + tile("🎨","Gambar","Alat gambar") +
        tile("🎵","Musik","File audio lokal") + tile("⚙️","Pengaturan","Izin aplikasi") +
        "</div><div class='note'>Ini adalah fondasi awal FloatTools. Fitur yang membutuhkan akses layar, kamera, mikrofon, atau jendela mengambang akan ditambahkan dan diuji secara bertahap.</div></body></html>";
    }
    private String tile(String icon, String name, String desc) {
        return "<div class='item'><div class='ico'>"+icon+"</div><b>"+name+"</b><small>"+desc+"</small></div>";
    }
}
