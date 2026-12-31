package personal.jarvis;
import android.content.Context;
import android.graphics.*;
import android.provider.Settings;
import android.view.*;

final class RimOverlay {
 private final Context ctx;private final WindowManager wm;private View view;
 RimOverlay(Context c){ctx=c;wm=c.getSystemService(WindowManager.class);}
 void show(String state){
  if(!Settings.canDrawOverlays(ctx))return;
  hide();
  try {
   view=new View(ctx){
    final Paint p=new Paint(3);
    protected void onDraw(Canvas c){super.onDraw(c);
     float d=getResources().getDisplayMetrics().density;RectF r=new RectF(4*d,4*d,getWidth()-4*d,getHeight()-4*d);
     p.setStyle(Paint.Style.STROKE);p.setColor(0x2265e8ff);p.setStrokeWidth(13*d);c.drawRoundRect(r,24*d,24*d,p);
     p.setColor(state.equals("Speaking")?0xffb0aaff:0xff5ce9ff);p.setStrokeWidth(2.5f*d);c.drawRoundRect(r,24*d,24*d,p);
     p.setStyle(Paint.Style.FILL);p.setColor(0xe5091726);c.drawRoundRect(new RectF(getWidth()/2f-75*d,12*d,getWidth()/2f+75*d,46*d),18*d,18*d,p);
     p.setColor(0xffa7f3ff);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(12*d);c.drawText("JARVIS • "+state,getWidth()/2f,33*d,p);
    }};
   WindowManager.LayoutParams params=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
   // Android limits obscuring overlays. Keep it low-opacity and non-interactive.
   params.alpha=.75f;wm.addView(view,params);
  }catch(Exception e){view=null;}
 }
 void hide(){if(view!=null){try{wm.removeViewImmediate(view);}catch(Exception ignored){}view=null;}}
}
