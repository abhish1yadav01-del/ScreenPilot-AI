package com.screenpilot.ai
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
class ScreenPilotAccessibilityService:AccessibilityService(){
 private val handler=Handler(Looper.getMainLooper());private var lastTreeHash=0
 override fun onAccessibilityEvent(event:AccessibilityEvent?){if(event==null)return;if(event.eventType==AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED||event.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||event.eventType==AccessibilityEvent.TYPE_VIEW_SCROLLED){handler.removeCallbacks(scanRunnable);handler.postDelayed(scanRunnable,220)}}
 private val scanRunnable=Runnable{try{val list=NodeCatalog.scan(this);lastTreeHash=treeHash();OverlayService.setTargets(this,list)}catch(_:Exception){}}
 override fun onInterrupt(){OverlayService.status(this,"Accessibility interrupted")}
 override fun onServiceConnected(){instance=this;handler.post(scanRunnable);OverlayService.status(this,"UI discovery ready")}
 override fun onDestroy(){handler.removeCallbacksAndMessages(null);if(instance===this)instance=null;super.onDestroy()}
 private fun treeHash():Int{val root=rootInActiveWindow?:return 0
  fun walk(n:AccessibilityNodeInfo,d:Int):Int{if(d>15)return 0;var h=31*(n.text?.toString()?.hashCode()?:0)+(n.contentDescription?.toString()?.hashCode()?:0);h=31*h+n.childCount;for(i in 0 until n.childCount){val child=n.getChild(i)?:continue;h=31*h+walk(child,d+1);child.recycle()};return h}
  val h=walk(root,0);root.recycle();return h
 }
 private fun findNode(target:NodeCatalog.Target):AccessibilityNodeInfo?{val root=rootInActiveWindow?:return null;val bounds=target.bounds
  fun walk(n:AccessibilityNodeInfo,d:Int):AccessibilityNodeInfo?{if(d>18)return null;val b=Rect();n.getBoundsInScreen(b);val label=n.text?.toString().orEmpty().ifBlank{n.contentDescription?.toString().orEmpty()}.ifBlank{n.viewIdResourceName?.substringAfterLast("/")?:if(n.isClickable)"Clickable control" else "UI element"}
   if(b==bounds&&label.replace("|"," ").take(42)==target.label)return AccessibilityNodeInfo.obtain(n)
   for(i in 0 until n.childCount){val child=n.getChild(i)?:continue;val out=walk(child,d+1);child.recycle();if(out!=null)return out};return null}
  val out=walk(root,0);root.recycle();return out
 }
 private fun tapUi(query:String):Boolean{val q=query.trim().lowercase();val target=NodeCatalog.targets(this).firstOrNull{if(q.matches(Regex("ui[0-9]{2}")))it.id.lowercase()==q else it.label.lowercase().contains(q)}
  if(target==null){ActionLog.add(this,"FAILED","No visible UI element matched: $query");return false}
  val node=findNode(target)?:return false;val clicked=try{node.performAction(AccessibilityNodeInfo.ACTION_CLICK)}finally{node.recycle()}
  if(clicked){ActionLog.add(this,"DISPATCHED","Accessibility click ${target.id}: ${target.label}");OverlayService.pointer(this,target.bounds.centerX().toFloat(),target.bounds.centerY().toFloat(),-1f,-1f);handler.postDelayed({val changed=treeHash()!=lastTreeHash;ActionLog.add(this,if(changed)"SCREEN_CHANGED" else "NO_VISIBLE_CHANGE","UI action accepted; visual outcome is not guaranteed");NodeCatalog.scan(this)},850)}
  return clicked
 }
 fun run(cmd:Cmd):Boolean{
  if(cmd is Cmd.UiTap)return tapUi(cmd.target)
  val dm=DisplayMetrics()
  @Suppress("DEPRECATION")
  (getSystemService(WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(dm)
  val w=dm.widthPixels.toFloat();val h=dm.heightPixels.toFloat();val n=AppPrefs.grid(this)
  fun p(id:String):Pair<Float,Float>?{if(!Regex("^[A-L]\\d{2}$").matches(id))return null;val row=id[0]-'A';val col=id.substring(1).toInt()-1;if(row !in 0 until n||col !in 0 until n)return null;return Pair((col+.5f)*w/n,(row+.5f)*h/n)}
  val path=Path();var sx=w/2;var sy=h/2;var ex=sx;var ey=sy;val ms:Long
  when(cmd){is Cmd.Tap->{val a=p(cmd.id)?:return false;sx=a.first;sy=a.second;ex=sx;ey=sy;path.moveTo(sx,sy);ms=if(cmd.hold)850 else 80}
   is Cmd.Drag->{val a=p(cmd.a)?:return false;val b=p(cmd.b)?:return false;sx=a.first;sy=a.second;ex=b.first;ey=b.second;path.moveTo(sx,sy);path.lineTo(ex,ey);ms=650}
   is Cmd.Swipe->{val a=when(cmd.d){"up"->Pair(w/2,h*.8f);"down"->Pair(w/2,h*.2f);"left"->Pair(w*.8f,h/2);else->Pair(w*.2f,h/2)};val b=when(cmd.d){"up"->Pair(w/2,h*.2f);"down"->Pair(w/2,h*.8f);"left"->Pair(w*.2f,h/2);else->Pair(w*.8f,h/2)};sx=a.first;sy=a.second;ex=b.first;ey=b.second;path.moveTo(sx,sy);path.lineTo(ex,ey);ms=(600-AppPrefs.sensitivity(this)*35).toLong().coerceIn(250,565)}
   is Cmd.UiTap->return tapUi(cmd.target)}
  val before=treeHash();ActionLog.add(this,"DISPATCHED",cmd.toString());OverlayService.pointer(this,sx,sy,ex,ey)
  val gesture=GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,ms)).build()
  return dispatchGesture(gesture,object:GestureResultCallback(){
   override fun onCompleted(g:GestureDescription?){ActionLog.add(this@ScreenPilotAccessibilityService,"COMPLETED","OS accepted gesture; app outcome pending");OverlayService.status(this@ScreenPilotAccessibilityService,"Gesture sent • checking screen");handler.postDelayed({val after=treeHash();ActionLog.add(this@ScreenPilotAccessibilityService,if(after!=before)"SCREEN_CHANGED" else "NO_VISIBLE_CHANGE",if(after!=before)"Accessibility tree changed; intended result not guaranteed" else "No accessibility-tree change detected");NodeCatalog.scan(this@ScreenPilotAccessibilityService)},900)}
   override fun onCancelled(g:GestureDescription?){ActionLog.add(this@ScreenPilotAccessibilityService,"CANCELLED","Gesture cancelled");OverlayService.status(this@ScreenPilotAccessibilityService,"Gesture cancelled")}
  },null)
 }
 companion object{@Volatile private var instance:ScreenPilotAccessibilityService?=null;fun execute(cmd:Cmd)=instance?.run(cmd)?:false;fun executeRefresh(c:android.content.Context):String{val list=instance?.let{NodeCatalog.scan(it)}?:NodeCatalog.targets(c);return list.joinToString("\n"){"${it.id} • ${it.label}"}.ifBlank{"No exposed accessibility elements. Open another app and refresh."}}}
}