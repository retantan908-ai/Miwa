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

public class TranslationOverlayService extends Service {
    private WindowManager manager;
    private View panel;
    private WindowManager.LayoutParams params;
    private float downX,downY;
    private int baseX,baseY;

    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable bg(){GradientDrawable d=new GradientDrawable();d.setColor(0xCCEFF5FB);d.setCornerRadius(dp(18));d.setStroke(dp(1),0x88FFFFFF);return d;}
    private TextView txt(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(0xFF293B50);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String value=intent==null?"":intent.getStringExtra("overlay_text");
        if(manager==null)manager=(WindowManager)getSystemService(WINDOW_SERVICE);
        if(panel!=null){try{manager.removeView(panel);}catch(Exception ignored){}panel=null;}
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(12),dp(8),dp(12),dp(10));root.setBackground(bg());
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=txt("Terjemahan FloatTools",14,true);head.addView(title,new LinearLayout.LayoutParams(0,dp(34),1));
        TextView close=txt("×",22,false); close.setTextColor(0xFF293B50);close.setGravity(Gravity.CENTER);head.addView(close,new LinearLayout.LayoutParams(dp(30),dp(34)));
        root.addView(head);
        TextView result=txt(value,13,false);result.setPadding(dp(6),dp(5),dp(6),dp(5));
        ScrollView scroll=new ScrollView(this);scroll.addView(result);root.addView(scroll,new LinearLayout.LayoutParams(-1,dp(190)));
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        params=new WindowManager.LayoutParams(dp(300),dp(245),type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.LEFT;params.x=dp(12);params.y=dp(160);
        panel=root;manager.addView(panel,params);
        close.setOnClickListener(v->stopSelf());
        title.setOnTouchListener((v,e)->drag(e));
        return START_NOT_STICKY;
    }
    private boolean drag(MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getRawX();downY=e.getRawY();baseX=params.x;baseY=params.y;return true;}
        if(e.getAction()==MotionEvent.ACTION_MOVE){params.x=baseX+(int)(e.getRawX()-downX);params.y=baseY+(int)(e.getRawY()-downY);try{manager.updateViewLayout(panel,params);}catch(Exception ignored){}return true;}
        return e.getAction()==MotionEvent.ACTION_UP;
    }
    @Override public void onDestroy(){if(panel!=null){try{manager.removeView(panel);}catch(Exception ignored){}panel=null;}super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
