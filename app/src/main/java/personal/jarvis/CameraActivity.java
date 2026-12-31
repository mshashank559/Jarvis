package personal.jarvis;
import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.WindowManager;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import java.util.concurrent.Executor;
import java.text.SimpleDateFormat;
import java.util.*;

public class CameraActivity extends ComponentActivity {
 private PreviewView view;private TextView status;private ImageCapture capture;private boolean captured=false,autoCapture=true;private ProcessCameraProvider provider;
 @Override public void onCreate(Bundle b){super.onCreate(b);if(b!=null)captured=b.getBoolean("captured");Ui.shell(this);autoCapture=!"preview".equals(getIntent().getStringExtra("mode"));getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  LinearLayout base=Ui.col(this);base.setBackgroundColor(Ui.BG);base.setPadding(Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,16));
  Ui.add(base,Ui.title(this,"Camera",24),0);status=Ui.label(this,autoCapture?"Preparing camera. Photo will be taken once preview is ready.":"Camera preview. Tap Capture to take a photo.",14,Ui.MUTED);Ui.add(base,status,7);
  view=new PreviewView(this);base.addView(view,new LinearLayout.LayoutParams(-1,0,1));
  Ui.add(base,Ui.button(this,"Capture",()->{captured=false;take();},true),8);Ui.add(base,Ui.button(this,"Close camera",this::finish,false),8);setContentView(base);
  if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.CAMERA},44);else startCamera();
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==44&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startCamera();else status.setText("Camera permission denied.");}
 private void startCamera(){
  var future=ProcessCameraProvider.getInstance(this);
  future.addListener(()->{try{
   if(isFinishing()||isDestroyed())return;provider=future.get();Preview preview=new Preview.Builder().build();preview.setSurfaceProvider(view.getSurfaceProvider());capture=new ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build();provider.unbindAll();provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,preview,capture);
   view.getPreviewStreamState().observe(this,s->{if(autoCapture&&s==PreviewView.StreamState.STREAMING&&!captured){view.postDelayed(()->{if(!captured&&getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))take();},800);}});
  }catch(Exception e){status.setText("Camera unavailable: "+e.getMessage());}},getMainExecutor());
 }
 private void take(){
  if(capture==null||captured)return;captured=true;status.setText("Capturing…");
  ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"JARVIS_"+new SimpleDateFormat("yyyyMMdd_HHmmss_SSS",Locale.ROOT).format(new Date())+".jpg");values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/JARVIS");
  ImageCapture.OutputFileOptions opts=new ImageCapture.OutputFileOptions.Builder(getContentResolver(),MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values).build();
  capture.takePicture(opts,getMainExecutor(),new ImageCapture.OnImageSavedCallback(){
   public void onImageSaved(ImageCapture.OutputFileResults r){status.setText("Photo saved to Pictures/JARVIS.");}
   public void onError(ImageCaptureException e){captured=false;status.setText("Photo capture failed: "+e.getMessage());}
  });
 }
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("captured",captured);}
 @Override protected void onDestroy(){if(provider!=null)provider.unbindAll();super.onDestroy();}
}
