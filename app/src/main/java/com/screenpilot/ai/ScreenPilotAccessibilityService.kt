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
import java.util.concurrent.atomic.AtomicBoolean
class ScreenPilotAccessibilityService:AccessibilityService(){
 private val handler=Handler(Looper.getMainLooper());private var lastTreeHash=0
 override fun onAccessibilityEvent(event:AccessibilityEvent?){if(event==null)return;if(event.eventType==AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED||event.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||event.eventType==AccessibilityEvent.TYPE_VIEW_SCROLLED){handler.removeCallbacks(scanRunnable);handler.postDelayed(scanRunnable,220)}}
 private val scanRunnable=Runnable{try{val list=NodeCatalog.scan(this);lastTreeHash=treeHash();OverlayService.setTargets(this,list)}catch(_:Exception){}}
 override fun onInterrupt(){OverlayService.status(this,"Accessibility interrupted")}
 override fun onServiceConnected(){instance=this;handler.post(scanRunnable);OverlayService.status(this,"UI discovery ready")}
 override fun onDestroy(){handler.removeCallbacksAndMessages(null);if(instance===this)instance=null;super.onDestroy()}
 private fun treeHash():Int{val root=rootInActiveWindow?:return 0
  fun walk(n:AccessibilityNodeInfo,d:Int):Int{if(d>15)return 0;var h=31*(n.text?.toString()?.hashCode()?:0)+(n.contentDescription?.toString()?.hashCode()?:0);h=31*h+n.childCount;for(i in 0 until n.childCount){val child=n.getChild(i)?:continue;try{h=31*h+walk(child,d+1)}finally{child.recycle()}};return h}
  val h=walk(root,0);root.recycle();return h
 }
 private fun findNode(target:NodeCatalog.Target):AccessibilityNodeInfo?{val root=rootInActiveWindow?:return null;val bounds=target.bounds
  fun walk(n:AccessibilityNodeInfo,d:Int):AccessibilityNodeInfo?{if(d>18)return null;val b=Rect();n.getBoundsInScreen(b);val label=n.text?.toString().orEmpty().ifBlank{n.contentDescription?.toString().orEmpty()}.ifBlank{n.viewIdResourceName?.substringAfterLast("/")?:if(n.isClickable)"Clickable control" else "UI element"}
   if(b==bounds&&label.replace("|"," ").take(42)==target.label)return AccessibilityNodeInfo.obtain(n)
   for(i in 0 until n.childCount){val child=n.getChild(i)?:continue;try{val out=walk(child,d+1);if(out!=null)return out}finally{child.recycle()}};return null}
  val out=walk(root,0);root.recycle();return out
 }
 private fun tapUi(query:String,hold:Boolean=false):Boolean{
  val q=query.trim().lowercase()
  val all=NodeCatalog.allTargets(this)
  val matches=if(q.matches(Regex("(ui|txt)[0-9]{2}")))all.filter{it.id.lowercase()==q}else all.filter{it.label.equals(q,true)||it.label.contains(q,true)}
  if(matches.size!=1){ActionLog.add(this,"REJECTED",if(matches.isEmpty())"No current target matched: "+query else "Ambiguous target: "+query);return false}
  val target=matches.first()
  if(target.nodePath=="OCR"){
   val x=target.bounds.exactCenterX();val y=target.bounds.exactCenterY()
   if(x<0||y<0||x>resources.displayMetrics.widthPixels||y>resources.displayMetrics.heightPixels)return false
   val path=Path().apply{moveTo(x,y)}
   OverlayService.pointer(this,x,y,-1f,-1f)
   ActionLog.add(this,"DISPATCHED","OCR coordinate tap "+target.id+": "+target.label)
   return dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,if(hold)850L else 90L)).build(),object:GestureResultCallback(){
    override fun onCompleted(g:GestureDescription?){ActionLog.add(this@ScreenPilotAccessibilityService,"COMPLETED","Android accepted OCR tap; verify result")}
    override fun onCancelled(g:GestureDescription?){ActionLog.add(this@ScreenPilotAccessibilityService,"CANCELLED","OCR tap cancelled")}
   },null)
  }
  val before=treeHash();val node=findNode(target)
  if(node==null){ActionLog.add(this,"STALE_TARGET","UI target disappeared; refresh and retry");NodeCatalog.scan(this);return false}
  val clicked=try{node.performAction(if(hold)AccessibilityNodeInfo.ACTION_LONG_CLICK else AccessibilityNodeInfo.ACTION_CLICK)}finally{node.recycle()}
  if(clicked){ActionLog.add(this,"DISPATCHED","Accessibility action "+target.id+": "+target.label);OverlayService.pointer(this,target.bounds.centerX().toFloat(),target.bounds.centerY().toFloat(),-1f,-1f);handler.postDelayed({val changed=treeHash()!=before;ActionLog.add(this,if(changed)"SCREEN_CHANGED" else "NO_VISIBLE_CHANGE",if(changed)"UI tree changed; verify intended outcome" else "No UI tree change detected");NodeCatalog.scan(this)},900)}
  return clicked
 }
 fun run(cmd:Cmd):Boolean{
  if(cmd is Cmd.UiTap)return tapUi(cmd.target,cmd.hold)
  val dm=DisplayMetrics()
  @Suppress("DEPRECATION")
  (getSystemService(WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(dm)
  val w=dm.widthPixels.toFloat();val h=dm.heightPixels.toFloat();val n=AppPrefs.grid(this);val content=getSharedPreferences("sp_ui",0).getString("content_bounds","").orEmpty().split(",").mapNotNull{it.toFloatOrNull()};val l=content.getOrNull(0)?:0f;val t=content.getOrNull(1)?:0f;val r=content.getOrNull(2)?:w;val b=content.getOrNull(3)?:h
  fun p(id:String):Pair<Float,Float>?{if(!Regex("^[A-L](0[1-9]|1[0-2])$").matches(id))return null;val row=id[0]-'A';val col=id.substring(1).toInt()-1;if(row !in 0 until n||col !in 0 until n)return null;return Pair(l+(col+.5f)*(r-l)/n,t+(row+.5f)*(b-t)/n)}
  val path=Path();var sx=w/2;var sy=h/2;var ex=sx;var ey=sy;val ms:Long
  when(cmd){is Cmd.Tap->{val a=p(cmd.id)?:return false;sx=a.first;sy=a.second;ex=sx;ey=sy;path.moveTo(sx,sy);ms=if(cmd.hold)850 else 80}
   is Cmd.Drag->{val a=p(cmd.a)?:return false;val b=p(cmd.b)?:return false;sx=a.first;sy=a.second;ex=b.first;ey=b.second;path.moveTo(sx,sy);path.lineTo(ex,ey);ms=650}
   is Cmd.Swipe->{val a=when(cmd.d){"up"->Pair(w/2,h*.8f);"down"->Pair(w/2,h*.2f);"left"->Pair(w*.8f,h/2);else->Pair(w*.2f,h/2)};val b=when(cmd.d){"up"->Pair(w/2,h*.2f);"down"->Pair(w/2,h*.8f);"left"->Pair(w*.2f,h/2);else->Pair(w*.8f,h/2)};sx=a.first;sy=a.second;ex=b.first;ey=b.second;path.moveTo(sx,sy);path.lineTo(ex,ey);ms=(600-AppPrefs.sensitivity(this)*35).toLong().coerceIn(250,565)}
   is Cmd.UiTap->return tapUi(cmd.target,cmd.hold)}
  val before=treeHash();ActionLog.add(this,"DISPATCHED",cmd.toString());OverlayService.pointer(this,sx,sy,ex,ey)
  val gesture=GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,ms)).build()
  val finished=AtomicBoolean(false);val accepted=dispatchGesture(gesture,object:GestureResultCallback(){
   override fun onCompleted(g:GestureDescription?){if(!finished.compareAndSet(false,true))return;ActionLog.add(this@ScreenPilotAccessibilityService,"COMPLETED","OS accepted gesture; app outcome pending");OverlayService.status(this@ScreenPilotAccessibilityService,"Gesture sent • checking screen");handler.postDelayed({val after=treeHash();ActionLog.add(this@ScreenPilotAccessibilityService,if(after!=before)"SCREEN_CHANGED" else "NO_VISIBLE_CHANGE",if(after!=before)"Accessibility tree changed; intended result not guaranteed" else "No accessibility-tree change detected");NodeCatalog.scan(this@ScreenPilotAccessibilityService)},900)}
   override fun onCancelled(g:GestureDescription?){if(!finished.compareAndSet(false,true))return;ActionLog.add(this@ScreenPilotAccessibilityService,"CANCELLED","Gesture cancelled");OverlayService.status(this@ScreenPilotAccessibilityService,"Gesture cancelled")}
   },null);handler.postDelayed({if(finished.compareAndSet(false,true)){ActionLog.add(this,"TIMEOUT","No accessibility callback within 3.5 seconds");OverlayService.status(this,"Gesture callback timed out")}},3500);return accepted
 }
 companion object{@Volatile private var instance:ScreenPilotAccessibilityService?=null;fun execute(cmd:Cmd)=instance?.run(cmd)?:false;fun executeRefresh(c:android.content.Context):String{val list=instance?.let{NodeCatalog.scan(it)}?:NodeCatalog.targets(c);return list.joinToString("\n"){"${it.id} • ${it.label}"}.ifBlank{"No exposed accessibility elements. Open another app and refresh."}}}
}