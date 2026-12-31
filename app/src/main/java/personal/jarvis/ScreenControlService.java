package personal.jarvis;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.view.accessibility.*;
import java.util.*;
import java.util.Locale;
public class ScreenControlService extends AccessibilityService {
 static ScreenControlService active;
 protected void onServiceConnected(){active=this;}
 public void onAccessibilityEvent(AccessibilityEvent event){} // Do not collect screens in the background.
 public void onInterrupt(){}
 public void onDestroy(){if(active==this)active=null;super.onDestroy();}
 private boolean locked(){return getSystemService(KeyguardManager.class).isDeviceLocked();}
 private boolean protectedWindow(AccessibilityNodeInfo root){String p=String.valueOf(root.getPackageName()).toLowerCase(Locale.ROOT);return p.contains("permissioncontroller")||p.equals("com.android.settings")||p.equals("com.android.systemui")||p.contains("packageinstaller")||p.contains("keyguard");}
 String read(){
  if(locked())return "Unlock the device first.";
  AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return "No accessible screen.";
  if(protectedWindow(root))return "This protected system screen is not read.";
  StringBuilder b=new StringBuilder();scan(root,b,0);return b.length()==0?"No readable screen text.":b.toString().substring(0,Math.min(2500,b.length()));
 }
 private void scan(AccessibilityNodeInfo n,StringBuilder b,int depth){
  if(n==null||depth>25||b.length()>2500||n.isPassword()||!n.isVisibleToUser())return;
  CharSequence t=n.getText();if(t==null)t=n.getContentDescription();
  if(t!=null&&!t.toString().isBlank())b.append(t).append("\n");
  for(int i=0;i<n.getChildCount();i++)scan(n.getChild(i),b,depth+1);
 }
 String speaker(String desired){
  if(locked())return "Unlock the phone first.";
  AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null||protectedWindow(root))return "Open the active call screen first.";
  String pkg=String.valueOf(root.getPackageName()).toLowerCase(Locale.ROOT);
  if(!pkg.contains("dialer")&&!pkg.contains("incall")&&!pkg.contains("phone"))return "Open the active call screen first.";
  boolean on=desired.equalsIgnoreCase("on"),off=desired.equalsIgnoreCase("off");
  if(!on&&!off&&!desired.equalsIgnoreCase("toggle"))return "Say speaker on, speaker off, or speaker toggle.";
  if(on&&tap("Turn speaker on",true)||off&&tap("Turn speaker off",true))return "Requested the speaker audio route. Verify the call screen.";
  List<AccessibilityNodeInfo> matches=new ArrayList<>();collect(root,"Speaker",matches,0);if(matches.isEmpty())collect(root,"Speakerphone",matches,0);
  if(matches.size()!=1)return "A unique speaker control is not available.";
  AccessibilityNodeInfo node=matches.get(0);
  if(on||off){if(!node.isCheckable())return "This dialer does not expose the current speaker state. Say speaker toggle if you want to toggle it manually.";if(node.isChecked()==on)return "The speaker control already reports the requested state.";}
  return tap(String.valueOf(node.getText()).equals("null")?String.valueOf(node.getContentDescription()):String.valueOf(node.getText()),true)?"Speaker control tapped; verify the route.":"Could not tap the speaker control.";
 }
 boolean tap(String label,boolean speakerOnly){
  if(locked()||label.isBlank()||label.length()>100)return false;
  AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null||protectedWindow(root))return false;
  String p=String.valueOf(root.getPackageName()).toLowerCase(Locale.ROOT);
  if(speakerOnly&&!p.contains("dialer")&&!p.contains("incall")&&!p.contains("phone"))return false;
  List<AccessibilityNodeInfo> matches=new ArrayList<>();collect(root,label,matches,0);
  if(matches.size()!=1)return false;
  AccessibilityNodeInfo n=matches.get(0);for(int i=0;i<5&&n!=null;i++,n=n.getParent())if(n.isClickable()&&n.isEnabled()&&!n.isPassword())return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
  return false;
 }
 private void collect(AccessibilityNodeInfo n,String target,List<AccessibilityNodeInfo> list,int depth){
  if(n==null||depth>25||list.size()>1||n.isPassword()||!n.isVisibleToUser())return;
  String t=String.valueOf(n.getText()),d=String.valueOf(n.getContentDescription());if(t.equalsIgnoreCase(target)||d.equalsIgnoreCase(target))list.add(n);
  for(int i=0;i<n.getChildCount();i++)collect(n.getChild(i),target,list,depth+1);
 }
}
