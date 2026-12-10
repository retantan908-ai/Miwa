package com.floattools.app;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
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
    private WindowManager wm;
    private View panel;
    private WindowManager.LayoutParams params;
    private float downX, downY;
    private int startX, startY;
    private LinearLayout root;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String PREFS = "floattools_local";

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
        if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private TextView text(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private EditText edit(String hint,boolean secret) {
        EditText e=new EditText(this);e.setSingleLine(false);e.setTextSize(14);e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF9BA4B5);e.setHint(hint);e.setPadding(dp(12),dp(8),dp(12),dp(8));
        e.setBackground(shape(0xFF252C3A,12,0xFF414B5D));
        if(secret)e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }
    private Button button(String label) { Button b=new Button(this);b.setText(label);b.setTextSize(12);b.setAllCaps(false);return b; }

    @Override public void onCreate() { super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);showPanel(); }

    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if(panel==null)showPanel();
        return START_STICKY;
    }

    private void showPanel() {
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10),dp(8),dp(10),dp(10));root.setBackground(shape(0xF21A1D25,25,0x77FFFFFF));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView grip=text("⠿",22,Color.WHITE,false);grip.setGravity(Gravity.CENTER);
        header.addView(grip,new LinearLayout.LayoutParams(dp(30),dp(38)));
        TextView title=text("FloatTools",15,Color.WHITE,true);title.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(title,new LinearLayout.LayoutParams(0,dp(38),1));
        TextView minimize=text("−",25,Color.WHITE,false);minimize.setGravity(Gravity.CENTER);
        header.addView(minimize,new LinearLayout.LayoutParams(dp(32),dp(38)));
        TextView close=text("×",24,Color.WHITE,false);close.setGravity(Gravity.CENTER);
        header.addView(close,new LinearLayout.LayoutParams(dp(30),dp(38)));
        root.addView(header);
        View line=new View(this);line.setBackgroundColor(0x55FFFFFF);root.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
        ScrollView scroll=new ScrollView(this);
        LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0,dp(8),0,0);scroll.addView(grid);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,dp(490)));
        String[][] tools={
            {"🤖","App"},{"🌐","Translate"},{"🌍","Browser"},
            {"✨","Ask AI"},{"🧮","Calculator"},{"📝","Notes"},
            {"🎵","Music"},{"🖼️","Gallery"},{"📸","Screenshot"},
            {"🎨","Photo Editor"},{"🖌️","Draw"},{"🎥","Screen Record"},
            {"📱","Assistive"},{"🖱️","Auto Clicker"},{"🕒","Clock"},
            {"📋","Copy"},{"📖","Dictionary"},{"🎨","Color Picker"},
            {"🔲","QR Scanner"},{"📄","Document Scan"},{"⚙️","Settings"}
        };
        for(int i=0;i<tools.length;i+=3){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.TOP);
            for(int j=i;j<Math.min(i+3,tools.length);j++){
                final String name=tools[j][1];
                LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);cell.setPadding(dp(3),dp(3),dp(3),dp(7));
                TextView icon=text(tools[j][0],27,Color.WHITE,false);icon.setGravity(Gravity.CENTER);
                icon.setBackground(shape(0xFF454B58,17,0));cell.addView(icon,new LinearLayout.LayoutParams(dp(58),dp(58)));
                TextView label=text(name,11,Color.WHITE,true);label.setGravity(Gravity.CENTER);
                label.setPadding(0,dp(5),0,0);cell.addView(label);
                cell.setOnClickListener(v->onToolClick(name));
                row.addView(cell,new LinearLayout.LayoutParams(0,dp(98),1));
            }
            grid.addView(row);
        }
        minimize.setOnClickListener(v->{
            boolean visible=scroll.getVisibility()!=View.VISIBLE;
            scroll.setVisibility(visible?View.VISIBLE:View.GONE);
            minimize.setText(visible?"−":"+");
            params.height=dp(visible?545:62);wm.updateViewLayout(panel,params);
        });
        close.setOnClickListener(v->stopSelf());
        grip.setOnTouchListener((v,e)->drag(e));
        title.setOnTouchListener((v,e)->drag(e));
        panel=root;
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        params=new WindowManager.LayoutParams(dp(300),dp(545),type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.LEFT;params.x=dp(16);params.y=dp(100);
        try{wm.addView(panel,params);}catch(Exception e){stopSelf();}
    }

    private void onToolClick(String name) {
        if("Ask AI".equals(name)){showAiPanel();return;}
        if("Settings".equals(name)){
            Intent i=new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);return;
        }
        Intent i=new Intent(this,FeatureActivity.class);i.putExtra("feature",name);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private boolean drag(MotionEvent event) {
        switch(event.getAction()){
            case MotionEvent.ACTION_DOWN:downX=event.getRawX();downY=event.getRawY();startX=params.x;startY=params.y;return true;
            case MotionEvent.ACTION_MOVE:
                params.x=startX+(int)(event.getRawX()-downX);params.y=startY+(int)(event.getRawY()-downY);
                try{wm.updateViewLayout(panel,params);}catch(Exception ignored){}return true;
            case MotionEvent.ACTION_UP:return true;
        }
        return false;
    }

    private void setFocusable(boolean focusable) {
        params.flags=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|
            (focusable?WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL:WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        wm.updateViewLayout(panel,params);
    }

    private void showAiPanel() {
        setFocusable(true);root.removeAllViews();
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=text("‹",28,Color.WHITE,false);back.setPadding(dp(8),0,dp(14),0);
        TextView title=text("Ask AI · Groq",17,Color.WHITE,true);head.addView(back);
        head.addView(title,new LinearLayout.LayoutParams(0,dp(42),1));
        TextView minimize=text("−",24,Color.WHITE,false);head.addView(minimize);root.addView(head);
        TextView hint=text("Isi API key Groq saat pertama kali. Key disimpan di perangkat.",12,0xFFB8C2D3,false);
        hint.setPadding(dp(5),dp(5),dp(5),dp(8));root.addView(hint);
        SharedPreferences prefs=getSharedPreferences(PREFS,MODE_PRIVATE);
        EditText key=edit("Groq API key (gsk_...)",true);key.setText(prefs.getString("api_key",""));
        root.addView(key,new LinearLayout.LayoutParams(-1,dp(48)));
        EditText endpoint=edit("API endpoint",false);
        endpoint.setText(prefs.getString("endpoint","https://api.groq.com/openai/v1/chat/completions"));
        root.addView(endpoint,new LinearLayout.LayoutParams(-1,dp(48)));
        EditText model=edit("Model AI",false);model.setText(prefs.getString("model","llama-3.3-70b-versatile"));
        root.addView(model,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout actions=new LinearLayout(this);
        Button save=button("Simpan API");Button change=button("Ganti AI / API");
        actions.addView(save,new LinearLayout.LayoutParams(0,dp(46),1));actions.addView(change,new LinearLayout.LayoutParams(0,dp(46),1));
        root.addView(actions);
        Button screen=button("Ambil tampilan layar");root.addView(screen,new LinearLayout.LayoutParams(-1,dp(42)));
        EditText prompt=edit("Tulis pertanyaan untuk AI...",false);prompt.setMinLines(2);prompt.setGravity(Gravity.TOP);
        root.addView(prompt,new LinearLayout.LayoutParams(-1,dp(78)));
        Button send=button("Kirim ke AI");root.addView(send,new LinearLayout.LayoutParams(-1,dp(46)));
        TextView answer=text("Jawaban AI akan muncul di sini.",13,Color.WHITE,false);
        answer.setPadding(dp(10),dp(10),dp(10),dp(10));answer.setBackground(shape(0xFF252C3A,12,0));
        ScrollView resultScroll=new ScrollView(this);resultScroll.addView(answer);
        root.addView(resultScroll,new LinearLayout.LayoutParams(-1,0,1));
        save.setOnClickListener(v->saveAiSettings(prefs,key,endpoint,model));
        change.setOnClickListener(v->{saveAiSettings(prefs,key,endpoint,model);Toast.makeText(this,"Provider, API, dan model diperbarui.",Toast.LENGTH_SHORT).show();});
        screen.setOnClickListener(v->{
            Intent i=new Intent(this,ScreenCapturePermissionActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);
        });
        send.setOnClickListener(v->{
            String api=key.getText().toString().trim(),url=endpoint.getText().toString().trim();
            String mdl=model.getText().toString().trim(),question=prompt.getText().toString().trim();
            if(api.isEmpty()||url.isEmpty()||mdl.isEmpty()||question.isEmpty()){answer.setText("Isi API key, endpoint, model, dan pertanyaan.");return;}
            prefs.edit().putString("api_key",api).putString("endpoint",url).putString("model",mdl).apply();
            answer.setText("Menghubungkan ke Groq...");
            new Thread(()->{String out=askApi(api,url,mdl,question);main.post(()->answer.setText(out));}).start();
        });
        back.setOnClickListener(v->reopenMainPanel());
        minimize.setOnClickListener(v->{setFocusable(false);params.height=dp(62);root.removeAllViews();
            TextView reopen=text("FloatTools   +",16,Color.WHITE,true);reopen.setGravity(Gravity.CENTER);
            root.addView(reopen,new LinearLayout.LayoutParams(-1,dp(44)));reopen.setOnClickListener(w->reopenMainPanel());});
        params.height=dp(560);wm.updateViewLayout(panel,params);
    }

    private void saveAiSettings(SharedPreferences prefs,EditText key,EditText endpoint,EditText model) {
        prefs.edit().putString("api_key",key.getText().toString().trim())
            .putString("endpoint",endpoint.getText().toString().trim())
            .putString("model",model.getText().toString().trim()).apply();
        Toast.makeText(this,"Pengaturan AI disimpan di perangkat.",Toast.LENGTH_SHORT).show();
    }

    private void reopenMainPanel() {
        try{setFocusable(false);}catch(Exception ignored){}
        if(panel!=null){try{wm.removeView(panel);}catch(Exception ignored){}panel=null;}
        showPanel();
    }

    private String askApi(String apiKey,String endpoint,String model,String question) {
        HttpURLConnection conn=null;
        try{
            conn=(HttpURLConnection)new URL(endpoint).openConnection();
            conn.setRequestMethod("POST");conn.setConnectTimeout(20000);conn.setReadTimeout(60000);conn.setDoOutput(true);
            conn.setRequestProperty("Authorization","Bearer "+apiKey);conn.setRequestProperty("Content-Type","application/json");
            JSONObject body=new JSONObject();body.put("model",model);
            JSONArray messages=new JSONArray();JSONObject msg=new JSONObject();msg.put("role","user");
            Bitmap bmp=ScreenCaptureService.latestBitmap;
            if(bmp!=null){
                Bitmap scaled=Bitmap.createScaledBitmap(bmp,Math.min(900,bmp.getWidth()),
                    Math.max(1,(int)(bmp.getHeight()*(Math.min(900,bmp.getWidth())/(float)bmp.getWidth()))),true);
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();scaled.compress(Bitmap.CompressFormat.JPEG,65,bytes);
                JSONArray content=new JSONArray();
                JSONObject textPart=new JSONObject();textPart.put("type","text");textPart.put("text",question);content.put(textPart);
                JSONObject imagePart=new JSONObject();imagePart.put("type","image_url");
                JSONObject imageUrl=new JSONObject();imageUrl.put("url","data:image/jpeg;base64,"+Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP));
                imagePart.put("image_url",imageUrl);content.put(imagePart);msg.put("content",content);
            }else msg.put("content",question);
            messages.put(msg);body.put("messages",messages);body.put("temperature",0.7);body.put("max_tokens",2048);
            try(OutputStream os=conn.getOutputStream()){os.write(body.toString().getBytes("UTF-8"));}
            int code=conn.getResponseCode();InputStream stream=code>=200&&code<300?conn.getInputStream():conn.getErrorStream();
            BufferedReader reader=new BufferedReader(new InputStreamReader(stream,"UTF-8"));
            StringBuilder data=new StringBuilder();String line;while((line=reader.readLine())!=null)data.append(line);
            JSONObject json=new JSONObject(data.toString());
            if(code<200||code>=300){JSONObject error=json.optJSONObject("error");return "API error "+code+": "+(error==null?json.toString():error.optString("message"));}
            return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
        }catch(Exception e){return "Gagal menghubungi AI: "+e.getMessage();}
        finally{if(conn!=null)conn.disconnect();}
    }

    @Override public void onDestroy(){
        if(panel!=null){try{wm.removeView(panel);}catch(Exception ignored){}panel=null;}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
