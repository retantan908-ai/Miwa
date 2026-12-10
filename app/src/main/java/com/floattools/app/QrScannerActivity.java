package com.floattools.app;

import android.Manifest;
import androidx.activity.ComponentActivity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Size;
import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.common.InputImage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class QrScannerActivity extends ComponentActivity {
    private static final int REQUEST_CAMERA = 811;
    private PreviewView previewView;
    private TextView result;
    private ExecutorService executor;
    private BarcodeScanner scanner;
    private final AtomicBoolean found = new AtomicBoolean(false);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root=new FrameLayout(this);
        previewView=new PreviewView(this);
        root.addView(previewView,new FrameLayout.LayoutParams(-1,-1));
        result=new TextView(this);result.setText("Arahkan kamera ke QR / barcode");
        result.setTextColor(0xFFFFFFFF);result.setTextSize(16);result.setPadding(22,18,22,18);
        result.setBackgroundColor(0xCC101722);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        root.addView(result,lp);setContentView(root);
        executor=Executors.newSingleThreadExecutor();
        scanner=BarcodeScanning.getClient();
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) startCamera();
        else ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.CAMERA},REQUEST_CAMERA);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);
        future.addListener(()->{
            try{
                ProcessCameraProvider provider=future.get();
                Preview preview=new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                ImageAnalysis analysis=new ImageAnalysis.Builder()
                    .setTargetResolution(new Size(1280,720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
                analysis.setAnalyzer(executor,imageProxy->{
                    if(found.get()){imageProxy.close();return;}
                    android.media.Image media=imageProxy.getImage();
                    if(media==null){imageProxy.close();return;}
                    InputImage input=InputImage.fromMediaImage(media,imageProxy.getImageInfo().getRotationDegrees());
                    scanner.process(input).addOnSuccessListener(codes->{
                        if(!codes.isEmpty()&&found.compareAndSet(false,true)){
                            String value=codes.get(0).getRawValue();
                            runOnUiThread(()->{
                                result.setText("Hasil scan:\n"+value+"\n\nKetuk hasil untuk menyalin.");
                                result.setOnClickListener(v->{
                                    android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("QR",value));
                                    Toast.makeText(this,"Hasil disalin",Toast.LENGTH_SHORT).show();
                                });
                            });
                        }
                    }).addOnCompleteListener(task->imageProxy.close());
                });
                provider.unbindAll();
                provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,preview,analysis);
            }catch(Exception e){Toast.makeText(this,"Kamera gagal dibuka: "+e.getMessage(),Toast.LENGTH_LONG).show();}
        },ContextCompat.getMainExecutor(this));
    }

    @Override public void onRequestPermissionsResult(int requestCode,@NonNull String[] permissions,@NonNull int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQUEST_CAMERA&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startCamera();
        else {Toast.makeText(this,"Izin kamera diperlukan untuk scan QR.",Toast.LENGTH_LONG).show();finish();}
    }
    @Override protected void onDestroy(){if(executor!=null)executor.shutdown();if(scanner!=null)scanner.close();super.onDestroy();}
}
