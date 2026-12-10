package com.floattools.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.ContentValues;
import android.net.Uri;
import android.provider.MediaStore;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.content.pm.ServiceInfo;
import android.os.Environment;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ScreenCaptureService extends Service {
    public static final String EXTRA_RESULT_CODE = "projection_result_code";
    public static final String EXTRA_DATA = "projection_data";
    public static final String ACTION_RECORD = "com.floattools.RECORD";
    public static final String ACTION_STOP_RECORD = "com.floattools.STOP_RECORD";
    public static volatile Bitmap latestBitmap;

    private MediaProjection projection;
    private ImageReader reader;
    private VirtualDisplay captureDisplay;
    private MediaRecorder recorder;
    private int width, height, density;
    private String lastVideoPath = "";

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP_RECORD.equals(intent.getAction())) { stopRecording(); return START_STICKY; }
        if (intent != null && ACTION_RECORD.equals(intent.getAction())) { startRecording(); return START_STICKY; }
        if (projection == null && intent != null) startProjection(intent);
        return START_STICKY;
    }

    private void startProjection(Intent intent) {
        createChannel();
        if (Build.VERSION.SDK_INT >= 29) startForeground(7102, notification("Berbagi layar aktif"), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        else startForeground(7102, notification("Berbagi layar aktif"));
        int code = intent.getIntExtra(EXTRA_RESULT_CODE, 0);
        Intent data;
        if (Build.VERSION.SDK_INT >= 33) data = intent.getParcelableExtra(EXTRA_DATA, Intent.class);
        else data = intent.getParcelableExtra(EXTRA_DATA);
        if (data == null) { stopSelf(); return; }
        MediaProjectionManager manager = (MediaProjectionManager)getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        projection = manager.getMediaProjection(code, data);
        if (projection == null) { stopSelf(); return; }
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager window = (WindowManager)getSystemService(WINDOW_SERVICE);
        window.getDefaultDisplay().getRealMetrics(metrics);
        width = metrics.widthPixels; height = metrics.heightPixels; density = metrics.densityDpi;
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3);
        reader.setOnImageAvailableListener(r -> {
            Image image = null;
            try {
                image = r.acquireLatestImage();
                if (image == null) return;
                Image.Plane plane = image.getPlanes()[0];
                ByteBuffer buffer = plane.getBuffer();
                int pixelStride = plane.getPixelStride();
                int rowStride = plane.getRowStride();
                int rowPadding = rowStride - pixelStride * width;
                Bitmap full = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888);
                full.copyPixelsFromBuffer(buffer);
                latestBitmap = Bitmap.createBitmap(full, 0, 0, width, height);
                full.recycle();
            } catch (Exception ignored) {
            } finally { if (image != null) image.close(); }
        }, null);
        projection.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { stopRecording(); stopSelf(); }
        }, null);
        captureDisplay = projection.createVirtualDisplay("FloatToolsCapture", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, null);
    }

    private void startRecording() {
        if (projection == null || recorder != null) { updateNotification("Perekaman tidak tersedia / sudah berjalan"); return; }
        try {
            File dir = new File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "FloatTools");
            if (!dir.exists()) dir.mkdirs();
            lastVideoPath = new File(dir, "FloatTools_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".mp4").getAbsolutePath();
            recorder = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(this) : new MediaRecorder();
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            recorder.setVideoSize(width, height);
            recorder.setVideoFrameRate(30);
            recorder.setVideoEncodingBitRate(5_000_000);
            recorder.setOutputFile(lastVideoPath);
            recorder.prepare();
            captureDisplay.setSurface(recorder.getSurface());
            recorder.start();
            updateNotification("Merekam layar. Video disimpan di " + lastVideoPath);
        } catch (Exception e) {
            stopRecording();
            updateNotification("Gagal merekam: " + e.getMessage());
        }
    }

    private void stopRecording() {
        if (recorder != null) {
            try { recorder.stop(); } catch (Exception ignored) {}
            try { recorder.reset(); recorder.release(); } catch (Exception ignored) {}
            recorder = null;
            if (captureDisplay != null && reader != null) { try { captureDisplay.setSurface(reader.getSurface()); } catch (Exception ignored) {} }
            String galleryMessage = copyVideoToGallery();
            updateNotification(galleryMessage);
        }
    }

    private String copyVideoToGallery() {
        if (lastVideoPath == null || lastVideoPath.isEmpty()) return "Rekaman dihentikan.";
        File source = new File(lastVideoPath);
        if (!source.exists() || source.length() == 0) return "File rekaman tidak ditemukan.";
        if (Build.VERSION.SDK_INT < 29) {
            return "Rekaman disimpan di: " + lastVideoPath;
        }
        Uri uri = null;
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Video.Media.DISPLAY_NAME, source.getName());
            values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            values.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/FloatTools");
            values.put(MediaStore.Video.Media.IS_PENDING, 1);
            uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new Exception("Tidak dapat menambahkan video ke Galeri.");
            try (FileInputStream in = new FileInputStream(source);
                 OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new Exception("Tidak dapat membuka tujuan penyimpanan.");
                byte[] buffer = new byte[64 * 1024];
                int n;
                while ((n = in.read(buffer)) >= 0) out.write(buffer, 0, n);
                out.flush();
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.Video.Media.IS_PENDING, 0);
            getContentResolver().update(uri, ready, null, null);
            return "Video tersimpan di Galeri > Movies/FloatTools.";
        } catch (Exception e) {
            if (uri != null) {
                try { getContentResolver().delete(uri, null, null); } catch (Exception ignored) {}
            }
            return "Video tersimpan di folder aplikasi: " + lastVideoPath;
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel("floattools_capture", "FloatTools screen", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private Notification notification(String text) {
        if (Build.VERSION.SDK_INT >= 26) return new Notification.Builder(this, "floattools_capture")
            .setContentTitle("FloatTools").setContentText(text).setSmallIcon(android.R.drawable.ic_menu_camera).setOngoing(true).build();
        return new Notification.Builder(this).setContentTitle("FloatTools").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_camera).setOngoing(true).build();
    }
    private void updateNotification(String text) {
        try { ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(7102, notification(text)); } catch(Exception ignored) {}
    }

    @Override public void onDestroy() {
        stopRecording();
        if (captureDisplay != null) captureDisplay.release();
        if (reader != null) reader.close();
        if (projection != null) { try { projection.stop(); } catch(Exception ignored) {} }
        projection = null; latestBitmap = null;
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
