package com.floattools.app;

import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Environment;
import android.os.IBinder;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.io.OutputStream;

public class DrawOverlayService extends Service {
    private WindowManager wm;
    private DrawView drawView;
    private View toolbar;
    private WindowManager.LayoutParams drawParams;
    private boolean touchThrough=false;
    private int colorIndex=0;
    private final int[] colors={Color.RED,Color.BLUE,Color.GREEN,Color.YELLOW,Color.WHITE,Color.BLACK};

    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        if(intent!=null && "STOP".equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(drawView==null) {
            wm=(WindowManager)getSystemService(WINDOW_SERVICE);
            drawView=new DrawView();
            int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
            drawParams=new WindowManager.LayoutParams(-1,-1,type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
            drawParams.gravity=Gravity.TOP|Gravity.LEFT;
            try{wm.addView(drawView,drawParams);addToolbar(type);}
            catch(Exception e){Toast.makeText(this,"Izin overlay belum tersedia.",Toast.LENGTH_SHORT).show();stopSelf();}
        }
        return START_STICKY;
    }

    private GradientDrawable glass(){
        GradientDrawable d=new GradientDrawable();d.setColor(0xDDF1F6FC);d.setCornerRadius(dp(24));d.setStroke(dp(1),0xFFFFFFFF);return d;
    }

    private void addToolbar(int type){
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(dp(4),dp(3),dp(4),dp(3));
        bar.setBackground(glass());
        Button toggle=small("Gambar");
        Button clear=small("Hapus");
        Button color=small("Warna");
        Button save=small("Simpan");
        Button close=small("Tutup");
        bar.addView(toggle);bar.addView(clear);bar.addView(color);bar.addView(save);bar.addView(close);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;p.y=dp(34);
        toolbar=bar;wm.addView(toolbar,p);
        toggle.setOnClickListener(v->{
            touchThrough=!touchThrough;
            if(touchThrough){
                drawParams.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                toggle.setText("Sentuh");
            }else{
                drawParams.flags&=~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                toggle.setText("Gambar");
            }
            wm.updateViewLayout(drawView,drawParams);
        });
        clear.setOnClickListener(v->drawView.clear());
        color.setOnClickListener(v->{colorIndex=(colorIndex+1)%colors.length;drawView.setColor(colors[colorIndex]);});
        save.setOnClickListener(v->saveDrawing());
        close.setOnClickListener(v->stopSelf());
    }

    private int dp(float value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}
    private Button small(String t){
        Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setTextSize(10);b.setTextColor(0xFF24354A);b.setBackground(glass());return b;
    }

    private void saveDrawing(){
        if(drawView==null||drawView.getWidth()<1||drawView.getHeight()<1)return;
        Bitmap bitmap=Bitmap.createBitmap(drawView.getWidth(),drawView.getHeight(),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);
        drawView.drawOn(canvas);
        try{
            ContentValues values=new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME,"FloatTools_Draw_"+System.currentTimeMillis()+".png");
            values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            if(Build.VERSION.SDK_INT>=29)values.put(MediaStore.Images.Media.RELATIVE_PATH,Environment.DIRECTORY_PICTURES+"/FloatTools");
            android.net.Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
            if(uri==null)throw new Exception("Tidak bisa membuat file.");
            try(OutputStream out=getContentResolver().openOutputStream(uri)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}
            Toast.makeText(this,"Gambar disimpan di Pictures/FloatTools.",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(this,"Gagal menyimpan gambar.",Toast.LENGTH_SHORT).show();}
        finally{bitmap.recycle();}
    }

    private class DrawView extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        DrawView(){super(DrawOverlayService.this);paint.setColor(colors[colorIndex]);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(6f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);setBackgroundColor(Color.TRANSPARENT);}
        void setColor(int c){paint.setColor(c);}
        void clear(){path.reset();invalidate();}
        void drawOn(Canvas c){c.drawPath(path,paint);}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);drawOn(canvas);}
        @Override public boolean onTouchEvent(MotionEvent e){
            if(touchThrough)return false;
            float x=e.getX(),y=e.getY();
            if(e.getAction()==MotionEvent.ACTION_DOWN){path.moveTo(x,y);invalidate();return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE){path.lineTo(x,y);invalidate();return true;}
            return e.getAction()==MotionEvent.ACTION_UP;
        }
    }

    @Override public void onDestroy(){
        if(toolbar!=null){try{wm.removeView(toolbar);}catch(Exception ignored){}toolbar=null;}
        if(drawView!=null){try{wm.removeView(drawView);}catch(Exception ignored){}drawView=null;}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
