package com.darshan.assistant;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Build;
import android.util.DisplayMetrics;
public class PhoneAccess extends AccessibilityService {
 static volatile PhoneAccess instance;
 @Override protected void onServiceConnected(){instance=this;}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
 boolean global(int action){return performGlobalAction(action);}
 boolean scroll(boolean down){
   AccessibilityNodeInfo root=getRootInActiveWindow();
   if(root!=null){boolean ok=scrollNode(root,down);root.recycle();if(ok)return true;}
   DisplayMetrics dm=getResources().getDisplayMetrics();Path p=new Path();
   p.moveTo(dm.widthPixels*.5f,dm.heightPixels*(down?.76f:.28f));p.lineTo(dm.widthPixels*.5f,dm.heightPixels*(down?.28f:.76f));
   return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,400)).build(),null,null);
 }
 private boolean scrollNode(AccessibilityNodeInfo n,boolean down){
   if(n.isScrollable()&&n.performAction(down?AccessibilityNodeInfo.ACTION_SCROLL_FORWARD:AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))return true;
   for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo ch=n.getChild(i);if(ch!=null){boolean ok=scrollNode(ch,down);ch.recycle();if(ok)return true;}}return false;
 }
 boolean tapLabel(String label){
   if(label.trim().isEmpty())return false;
   AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return false;
   String pkg=String.valueOf(root.getPackageName());
   // Do not automate system permission dialogs, security settings, payment confirmations or message sending.
   if(pkg.equals("com.android.settings")||pkg.contains("permissioncontroller")||pkg.contains("packageinstaller")||label.matches("(?i).*(pay|send|allow|install|delete|confirm|transfer|purchase|મોકલ|ચુકવ|भेज|भुगतान|अनुमति|पुष्टि).*")){root.recycle();return false;}
   boolean result=tap(root,label.trim());root.recycle();return result;
 }
 private boolean tap(AccessibilityNodeInfo n,String name){
  String text=String.valueOf(n.getText()),desc=String.valueOf(n.getContentDescription());
  if(text.equalsIgnoreCase(name)||desc.equalsIgnoreCase(name)){if(n.isClickable()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;AccessibilityNodeInfo p=n.getParent();if(p!=null){boolean ok=p.isClickable()&&p.performAction(AccessibilityNodeInfo.ACTION_CLICK);p.recycle();if(ok)return true;}}
  for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null){boolean ok=tap(c,name);c.recycle();if(ok)return true;}}return false;
 }
}
