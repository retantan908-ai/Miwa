package com.floattools.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

public class DrawOverlayService extends Service {
    private WindowManager wm;
    private DrawView view;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (view == null) {
            wm = (WindowManager)getSystemService(WINDOW_SERVICE);
            view = new DrawView();
            int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.LEFT;
            try { wm.addView(view, p); }
            catch (Exception e) { Toast.makeText(this, "Izin overlay belum tersedia", Toast.LENGTH_SHORT).show(); stopSelf(); }
        }
        return START_STICKY;
    }

    private class DrawView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        DrawView() { super(DrawOverlayService.this); paint.setColor(Color.RED); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(7f); paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND); setBackgroundColor(Color.TRANSPARENT); }
        @Override protected void onDraw(Canvas canvas) { super.onDraw(canvas); canvas.drawPath(path, paint); }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float x=e.getX(), y=e.getY();
            if (e.getAction()==MotionEvent.ACTION_DOWN) { path.moveTo(x,y); invalidate(); return true; }
            if (e.getAction()==MotionEvent.ACTION_MOVE) { path.lineTo(x,y); invalidate(); return true; }
            return e.getAction()==MotionEvent.ACTION_UP;
        }
    }

    @Override public void onDestroy() { if (view!=null && wm!=null) { try { wm.removeView(view); } catch(Exception ignored) {} view=null; } super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
