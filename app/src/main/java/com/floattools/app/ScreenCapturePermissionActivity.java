package com.floattools.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

public class ScreenCapturePermissionActivity extends Activity {
    private static final int REQUEST_CAPTURE = 921;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        MediaProjectionManager manager = (MediaProjectionManager)getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            Intent service = new Intent(this, ScreenCaptureService.class);
            service.putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode);
            service.putExtra(ScreenCaptureService.EXTRA_DATA, data);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service); else startService(service);
            setResult(RESULT_OK);
            Toast.makeText(this, "Berbagi layar aktif. Gunakan tombol tangkap layar di FloatTools.", Toast.LENGTH_LONG).show();
        } else {
            setResult(RESULT_CANCELED);
            Toast.makeText(this, "Izin berbagi layar dibatalkan.", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
