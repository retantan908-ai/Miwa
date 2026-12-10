package com.floattools.app;

import android.Manifest;
import androidx.activity.ComponentActivity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import java.io.File;
import java.util.concurrent.Executor;

public class DocumentCaptureActivity extends ComponentActivity {
    private static final int REQUEST_CAMERA=812;
    private PreviewView preview;
    private ImageCapture imageCapture;
    private Executor mainExecutor;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root=new FrameLayout(this);
        preview=new PreviewView(this);root.addView(preview,new FrameLayout.LayoutParams(-1,-1));
        Button capture=new Button(this);capture.setText("Ambil foto dokumen");
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        root.addView(capture,p);capture.setOnClickListener(v->takePhoto());
        setContentView(root);
        mainExecutor=ContextCompat.getMainExecutor(this);
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)startCamera();
        else ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.CAMERA},REQUEST_CAMERA);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
        future.addListener(()->{
            try{
                ProcessCameraProvider provider=future.get();
                Preview pv=new Preview.Builder().build();pv.setSurfaceProvider(preview.getSurfaceProvider());
                imageCapture=new ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build();
                provider.unbindAll();provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,pv,imageCapture);
            }catch(Exception e){Toast.makeText(this,"Kamera gagal dibuka: "+e.getMessage(),Toast.LENGTH_LONG).show();}
        },mainExecutor);
    }

    private void takePhoto() {
        if(imageCapture==null)return;
        File file=new File(getCacheDir(),"document_"+System.currentTimeMillis()+".jpg");
        ImageCapture.OutputFileOptions options=new ImageCapture.OutputFileOptions.Builder(file).build();
        imageCapture.takePicture(options,mainExecutor,new ImageCapture.OnImageSavedCallback(){
            @Override public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                android.content.Intent data=new android.content.Intent();data.putExtra("document_path",file.getAbsolutePath());
                setResult(RESULT_OK,data);finish();
            }
            @Override public void onError(@NonNull ImageCaptureException e) {
                Toast.makeText(DocumentCaptureActivity.this,"Gagal mengambil foto: "+e.getMessage(),Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override public void onRequestPermissionsResult(int requestCode,@NonNull String[] permissions,@NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==REQUEST_CAMERA&&grantResults.length>0&&grantResults[0]==PackageManager.PERMISSION_GRANTED)startCamera();
        else {Toast.makeText(this,"Izin kamera dibutuhkan.",Toast.LENGTH_LONG).show();finish();}
    }
}
