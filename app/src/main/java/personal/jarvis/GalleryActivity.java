package personal.jarvis;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.WindowManager;
import android.widget.*;
import java.io.*;
import java.util.*;

public class GalleryActivity extends Activity {
 private LinearLayout list;private TextView status;private String mode,query;private File pendingCopy;private Uri pendingUri;private boolean restoreInProgress=false;
 private record Photo(String name,Uri uri){}
 private final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newSingleThreadExecutor();
 @Override public void onCreate(Bundle b){super.onCreate(b);Ui.shell(this);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  mode=getIntent().getStringExtra("mode");if(mode==null)mode="gallery";query=getIntent().getStringExtra("query");if(query==null)query="";
  if(b!=null){String p=b.getString("copy");if(p!=null){pendingCopy=new File(p);String u=b.getString("uri");if(u!=null)pendingUri=Uri.parse(u);}}
  LinearLayout frame=Ui.col(this);frame.setBackgroundColor(Ui.BG);frame.setPadding(Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,16),Ui.dp(this,16));Ui.add(frame,Ui.title(this,mode.equals("vault")?"Private vault":"Photo manager",25),0);
  status=Ui.label(this,mode.equals("vault")?"Hidden images are stored in this app's private storage.":"Select the exact image. Android will ask before removing gallery originals.",14,Ui.MUTED);Ui.add(frame,status,9);
  ScrollView s=new ScrollView(this);list=Ui.col(this);s.addView(list);frame.addView(s,new LinearLayout.LayoutParams(-1,0,1));Ui.add(frame,Ui.button(this,"Open private vault",()->{mode="vault";load();},false),8);Ui.add(frame,Ui.button(this,"Back",this::finish,false),8);setContentView(frame);
  if(mode.equals("vault"))load();else if(checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.READ_MEDIA_IMAGES},61);else load();
 }
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(pendingCopy!=null)b.putString("copy",pendingCopy.getAbsolutePath());if(pendingUri!=null)b.putString("uri",pendingUri.toString());}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==61&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)load();else status.setText("Gallery permission denied or limited. Enable photo access in Settings.");}
 private File vault(){File d=new File(getFilesDir(),"private_vault");if(!d.exists())d.mkdirs();return d;}
 private void load(){
  list.removeAllViews();
  if(mode.equals("vault")){File[] files=vault().listFiles(File::isFile);if(files==null||files.length==0){Ui.add(list,Ui.label(this,"Vault is empty.",15,Ui.MUTED),9);return;}for(File f:files)addVault(f);return;}
  if(checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)!=PackageManager.PERMISSION_GRANTED){status.setText("Read photos permission required.");return;}
  String[] columns={MediaStore.Images.Media._ID,MediaStore.Images.Media.DISPLAY_NAME};
  List<Photo> results=new ArrayList<>();
  try(Cursor c=getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,columns,null,null,MediaStore.Images.Media.DATE_ADDED+" DESC")){
   if(c!=null)while(c.moveToNext()&&results.size()<60){
    String name=c.getString(1);if(name==null)name="Image "+c.getLong(0);
    if(query.isBlank()||query.equalsIgnoreCase("latest")||name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))){results.add(new Photo(name,ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,c.getLong(0))));if(query.equalsIgnoreCase("latest"))break;}
   }
  }catch(Exception e){status.setText("Gallery query failed: "+e.getMessage());return;}
  if(results.isEmpty()){Ui.add(list,Ui.label(this,"No matching photos, or photo access is limited.",14,Ui.MUTED),9);return;}
  for(Photo p:results)addPhoto(p);
 }
 private void addPhoto(Photo p){
  LinearLayout row=Ui.row(this);row.setPadding(0,Ui.dp(this,6),0,Ui.dp(this,6));ImageView img=new ImageView(this);img.setScaleType(ImageView.ScaleType.CENTER_CROP);row.addView(img,new LinearLayout.LayoutParams(Ui.dp(this,76),Ui.dp(this,76)));
  LinearLayout content=Ui.col(this);content.setPadding(Ui.dp(this,10),0,0,0);Ui.add(content,Ui.label(this,p.name(),14,Ui.TEXT),0);LinearLayout buttons=Ui.row(this);
  if(mode.equals("delete_photo"))buttons.addView(Ui.button(this,"Delete permanently",()->confirmDelete(p),false),new LinearLayout.LayoutParams(0,-2,1));else if(!mode.equals("hide_photo"))buttons.addView(Ui.button(this,"Trash",()->confirmTrash(p,false),false),new LinearLayout.LayoutParams(0,-2,1));
  if(!mode.equals("trash_photo")&&!mode.equals("delete_photo"))buttons.addView(Ui.button(this,"Hide",()->confirmTrash(p,true),false),new LinearLayout.LayoutParams(0,-2,1));
  Ui.add(content,buttons,5);row.addView(content,new LinearLayout.LayoutParams(0,-2,1));Ui.add(list,row,7);
  io.execute(()->{try{Bitmap b=getContentResolver().loadThumbnail(p.uri(),new android.util.Size(180,180),null);runOnUiThread(()->{if(!isDestroyed())img.setImageBitmap(b);});}catch(Exception ignored){}});
 }
 private void confirmDelete(Photo p){if(pendingUri!=null)return;new AlertDialog.Builder(this).setTitle("Permanently delete this exact photo?").setMessage(p.name()+"\nThis cannot be undone.").setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{try{pendingUri=p.uri();startIntentSenderForResult(MediaStore.createDeleteRequest(getContentResolver(),List.of(p.uri())).getIntentSender(),63,null,0,0,0);}catch(Exception e){pendingUri=null;status.setText("Android deletion error: "+e.getMessage());}}).show();}
 private void confirmTrash(Photo p,boolean hide){
  if(pendingUri!=null){status.setText("Finish the previous Android confirmation first.");return;}
  new AlertDialog.Builder(this).setTitle(hide?"Hide this photo?":"Move this photo to trash?").setMessage(p.name()+(hide?"\nA private copy will be created first; the original is moved to Android trash only if you approve the system prompt.":"\nThis uses Android's recoverable trash.")).setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{if(hide)copyAndTrash(p);else requestTrash(p.uri(),null);}).show();
 }
 private void copyAndTrash(Photo p){
  status.setText("Creating a private copy…");io.execute(()->{
   File temp=null;try{
    String name=p.name().replaceAll("[^a-zA-Z0-9._-]","_");if(name.length()>100)name=name.substring(name.length()-100);temp=new File(vault(),UUID.randomUUID()+"_"+name+".pending");
    try(InputStream in=getContentResolver().openInputStream(p.uri());OutputStream out=new FileOutputStream(temp)){if(in==null)throw new IOException("Image unavailable");byte[] b=new byte[8192];long count=0;int n;while((n=in.read(b))!=-1){count+=n;if(count>100_000_000)throw new IOException("Photo exceeds 100 MB");out.write(b,0,n);}if(count==0)throw new IOException("Empty photo");}
    File done=temp;runOnUiThread(()->{if(isFinishing()||isDestroyed()){done.delete();return;}requestTrash(p.uri(),done);});
   }catch(Exception e){if(temp!=null)temp.delete();runOnUiThread(()->status.setText("Could not hide photo: "+e.getMessage()));}
  });
 }
 private void requestTrash(Uri uri,File copy){
  try{
   pendingUri=uri;pendingCopy=copy;PendingIntent request=MediaStore.createTrashRequest(getContentResolver(),List.of(uri),true);startIntentSenderForResult(request.getIntentSender(),62,null,0,0,0);
  }catch(Exception e){if(copy!=null)copy.delete();pendingCopy=null;pendingUri=null;status.setText("Android trash unavailable: "+e.getMessage());}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(request==63){pendingUri=null;status.setText(result==RESULT_OK?"Android reports the photo was deleted.":"Deletion cancelled.");load();return;}if(request!=62)return;
  if(result==RESULT_OK){
   if(pendingCopy!=null){File finalCopy=new File(vault(),pendingCopy.getName().replaceFirst("\\.pending$",""));if(pendingCopy.renameTo(finalCopy))status.setText("Private copy saved. Original moved to Android trash.");else status.setText("Original moved to trash. Private copy remains as a pending recovery file.");}
   else status.setText("Photo moved to Android trash.");
  }else{if(pendingCopy!=null)pendingCopy.delete();status.setText("Cancelled; original not removed by JARVIS.");}
  pendingCopy=null;pendingUri=null;load();
 }
 private void addVault(File f){
  LinearLayout card=Ui.col(this);card.setBackground(Ui.bg(this,Ui.PANEL,Ui.STROKE,12));card.setPadding(Ui.dp(this,12),Ui.dp(this,10),Ui.dp(this,12),Ui.dp(this,10));
  Ui.add(card,Ui.label(this,(f.getName().endsWith(".pending")?"Pending recovery copy — original status not verified: ":"")+f.getName(),13,Ui.TEXT),0);
  Ui.add(card,Ui.button(this,"View",()->{BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=4;Bitmap b=BitmapFactory.decodeFile(f.getAbsolutePath(),o);ImageView v=new ImageView(this);v.setImageBitmap(b);v.setAdjustViewBounds(true);AlertDialog dialog=new AlertDialog.Builder(this).setView(v).setPositiveButton("Close",null).create();dialog.show();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);},false),6);
  Ui.add(card,Ui.button(this,"Restore to gallery",()->{if(restoreInProgress)return;new AlertDialog.Builder(this).setTitle("Restore a gallery copy?").setMessage("The private copy will remain until you delete it separately.").setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,w)->restore(f)).show();},false),6);
  Ui.add(card,Ui.button(this,"Delete private copy",()->new AlertDialog.Builder(this).setTitle("Permanently delete this private copy?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{status.setText(f.delete()?"Private copy deleted.":"Deletion failed.");load();}).show(),false),6);Ui.add(list,card,8);
 }
 private void restore(File f){
  restoreInProgress=true;io.execute(()->{Uri outUri=null;String reply;
   try{
    String name=f.getName().replaceFirst("^[0-9a-fA-F-]{36}_","").replaceFirst("\\.pending$","");String ext=name.toLowerCase(Locale.ROOT);String mime=ext.endsWith(".png")?"image/png":ext.endsWith(".webp")?"image/webp":ext.endsWith(".heic")?"image/heic":"image/jpeg";
    ContentValues v=new ContentValues();v.put(MediaStore.Images.Media.DISPLAY_NAME,name);v.put(MediaStore.Images.Media.MIME_TYPE,mime);v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/JARVIS");v.put(MediaStore.Images.Media.IS_PENDING,1);
    outUri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);if(outUri==null)throw new IOException("Cannot create gallery entry");
    try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(outUri)){if(out==null)throw new IOException("Gallery write unavailable");in.transferTo(out);}
    ContentValues done=new ContentValues();done.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(outUri,done,null,null);reply="Gallery copy restored.";
   }catch(Exception e){if(outUri!=null)try{getContentResolver().delete(outUri,null,null);}catch(Exception ignored){}reply="Restore failed: "+e.getMessage();}
   String message=reply;runOnUiThread(()->{restoreInProgress=false;status.setText(message);});
  });
 }
 @Override protected void onDestroy(){io.shutdown();super.onDestroy();}
}
