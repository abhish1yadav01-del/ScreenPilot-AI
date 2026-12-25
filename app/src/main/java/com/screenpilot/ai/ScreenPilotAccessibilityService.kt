package com.screenpilot.ai
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent
class ScreenPilotAccessibilityService:AccessibilityService(){
 override fun onAccessibilityEvent(event:AccessibilityEvent?)=Unit
 override fun onInterrupt(){OverlayService.status(this,"Accessibility interrupted")}
 override fun onServiceConnected(){instance=this;OverlayService.status(this,"Gesture service connected")}
 override fun onDestroy(){if(instance===this)instance=null;super.onDestroy()}
 fun run(cmd:Cmd):Boolean{
  val dm=DisplayMetrics();@Suppress("DEPRECATION")(getSystemService(WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(dm)
  val w=dm.widthPixels.toFloat();val h=dm.heightPixels.toFloat()
  fun p(id:String):Pair<Float,Float>?{if(!Regex("^[A-H]0[1-8]$").matches(id))return null;val row=id[0]-'A';val col=id.substring(1).toInt()-1;return Pair((col+.5f)*w/8,(row+.5f)*h/8)}
  val path=Path();var sx=w/2;var sy=h/2;var ex=sx;var ey=sy;val ms:Long
  when(cmd){
   is Cmd.Tap->{val a=p(cmd.id)?:return false;sx=a.first;sy=a.second;ex=sx;ey=sy;path.moveTo(sx,sy);ms=if(cmd.hold)850 else 80}
   is Cmd.Drag->{val a=p(cmd.a)?:return false;val b=p(cmd.b)?:return false;sx=a.first;sy=a.second;ex=b.first;ey=b.second;path.moveTo(sx,sy);path.lineTo(ex,ey);ms=650}
   is Cmd.Swipe->{val a=when(cmd.d){"up"->Pair(w/2,h*.8f);"down"->Pair(w/2,h*.2f);"left"->Pair(w*.8f,h/2);else->Pair(w*.2f,h/2)};val b=when(cmd.d){"up"->Pair(w/2,h*.2f);"down"->Pair(w/2,h*.8f);"left"->Pair(w*.2f,h/2);else->Pair(w*.8f,h/2)};sx=a.first;sy=a.second;ex=b.first;ey=b.second;path.moveTo(sx,sy);path.lineTo(ex,ey);ms=450}
  }
  ActionLog.add(this,"DISPATCHED",cmd.toString());OverlayService.pointer(this,sx,sy,ex,ey)
  val gesture=GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,ms)).build()
  return dispatchGesture(gesture,object:GestureResultCallback(){
   override fun onCompleted(g:GestureDescription?){ActionLog.add(this@ScreenPilotAccessibilityService,"COMPLETED","Gesture callback; app response not verified");OverlayService.status(this@ScreenPilotAccessibilityService,"Gesture completed • app response not verified")}
   override fun onCancelled(g:GestureDescription?){ActionLog.add(this@ScreenPilotAccessibilityService,"CANCELLED","Gesture cancelled");OverlayService.status(this@ScreenPilotAccessibilityService,"Gesture cancelled")}
  },null)
 }
 companion object{@Volatile private var instance:ScreenPilotAccessibilityService?=null;fun execute(c:Cmd)=instance?.run(c)?:false}
}
