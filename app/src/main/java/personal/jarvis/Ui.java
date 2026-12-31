package personal.jarvis;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Context;
import android.view.Gravity;
import android.widget.*;

final class Ui {
 static final int BG=0xff06101d,PANEL=0xff102033,CYAN=0xff69e5f5,TEXT=0xffe7f4fa,MUTED=0xff91aabb,STROKE=0xff285467;
 static int dp(Context c,float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 static GradientDrawable bg(Context c,int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));if(stroke!=0)d.setStroke(dp(c,1),stroke);return d;}
 static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
 static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 static TextView label(Context c,String text,int size,int color){TextView t=new TextView(c);t.setText(text);t.setTextSize(size);t.setTextColor(color);return t;}
 static TextView title(Context c,String text,int size){TextView t=label(c,text,size,TEXT);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
 static Button button(Context c,String label,Runnable action,boolean accent){Button b=new Button(c);b.setAllCaps(false);b.setText(label);b.setTextSize(13);b.setTextColor(accent?BG:TEXT);b.setBackground(bg(c,accent?CYAN:PANEL,accent?0:STROKE,14));b.setPadding(dp(c,12),dp(c,11),dp(c,12),dp(c,11));b.setOnClickListener(v->action.run());return b;}
 static void add(LinearLayout parent,android.view.View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(parent.getContext(),top);parent.addView(v,p);}
 static EditText field(Context c,String hint){EditText e=new EditText(c);e.setSingleLine(true);e.setTextSize(15);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setHint(hint);e.setPadding(dp(c,14),dp(c,10),dp(c,14),dp(c,10));e.setBackground(bg(c,PANEL,STROKE,12));return e;}
 static void shell(Activity a){a.getWindow().setStatusBarColor(BG);a.getWindow().setNavigationBarColor(BG);}
}
