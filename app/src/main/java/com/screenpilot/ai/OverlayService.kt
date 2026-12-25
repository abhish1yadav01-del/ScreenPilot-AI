package com.screenpilot.ai
import android.animation.ValueAnimator
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.TextView
class OverlayService:Service(){
 private var wm:WindowManager?=null;private var grid:Grid?=null;private var badge:TextView?=null;private val main=Handler(Looper.getMainLooper())
 override fun onCreate(){super.onCreate();instance=this}
 override fun onBind(i:Intent?):IBinder?=null
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{
  if(i?.action=="STATUS"){badge?.text=i.getStringExtra("msg")?:"ScreenPilot";return START_STICKY}
  if(i?.action=="POINTER"){grid?.show(i.getFloatExtra("x1",-1f),i.getFloatExtra("y1",-1f),i.getFloatExtra("x2",-1f),i.getFloatExtra("y2",-1f));return START_STICKY}
  if(grid!=null){grid?.invalidate();return START_STICKY}
  if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY}
  wm=getSystemService(WINDOW_SERVICE) as WindowManager;grid=Grid(this)
  val gp=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.START}
  wm?.addView(grid,gp)
  badge=TextView(this).apply{text="ScreenPilot • READY";setTextColor(Color.WHITE);textSize=12f;setPadding(16,9,16,9);setBackgroundColor(0xDD202A38.toInt())}
  val bp=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.END;x=10;y=90}
  wm?.addView(badge,bp);return START_STICKY
 }
 override fun onDestroy(){try{grid?.let{wm?.removeView(it)};badge?.let{wm?.removeView(it)}}catch(_:Exception){};grid=null;badge=null;if(instance===this)instance=null;super.onDestroy()}
 private class Grid(c:Context):View(c){
  private val p=Paint().apply{color=0x6678D7FF;strokeWidth=1f;style=Paint.Style.STROKE}
  private val t=Paint().apply{color=0xCCFFFFFF.toInt();textSize=20f;textAlign=Paint.Align.CENTER}
  private val box=Paint(3).apply{color=0xCC42E6A4.toInt();style=Paint.Style.STROKE;strokeWidth=3f}
  private val label=Paint(3).apply{color=Color.WHITE;textSize=24f;style=Paint.Style.FILL}
  private val ring=Paint(3).apply{color=Color.YELLOW;style=Paint.Style.STROKE;strokeWidth=5f}
  private val pathPaint=Paint(3).apply{color=Color.CYAN;strokeWidth=7f;style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND}
  private var x1=-1f;private var y1=-1f;private var x2=-1f;private var y2=-1f;private var radius=18f
  private val h=Handler(Looper.getMainLooper());private val clear=Runnable{x1=-1f;y1=-1f;x2=-1f;y2=-1f;invalidate()}
  fun show(a:Float,b:Float,c:Float,d:Float){h.removeCallbacks(clear);x1=a;y1=b;x2=c;y2=d;radius=16f;ValueAnimator.ofFloat(16f,48f).apply{duration=420;addUpdateListener{radius=it.animatedValue as Float;invalidate()};start()};h.postDelayed(clear,1250);invalidate()}
  override fun onDraw(c:Canvas){super.onDraw(c);val n=AppPrefs.grid(context);val raw=context.getSharedPreferences("sp_ui",0).getString("content_bounds","").orEmpty().split(",").mapNotNull{it.toFloatOrNull()};val left=raw.getOrNull(0)?:0f;val top=raw.getOrNull(1)?:0f;val right=raw.getOrNull(2)?:width.toFloat();val bottom=raw.getOrNull(3)?:height.toFloat();val cw=(right-left)/n;val ch=(bottom-top)/n
   for(r in 0 until n)for(col in 0 until n){val x=left+col*cw;val y=top+r*ch;c.drawRect(x,y,x+cw,y+ch,p);c.drawText("${'A'+r}${(col+1).toString().padStart(2,'0')}",x+cw/2,y+ch/2,t)}
   NodeCatalog.allTargets(context).forEach{target->val b=target.bounds;c.drawRect(b,box);c.drawText(target.id+" "+target.label.take(18),b.left.toFloat()+4,(b.top-5).coerceAtLeast(24).toFloat(),label)}
   if(x1>=0&&y1>=0){if(x2>=0&&y2>=0&&(x1!=x2||y1!=y2)){c.drawLine(x1,y1,x2,y2,pathPaint);c.drawCircle(x2,y2,14f,ring)};c.drawCircle(x1,y1,radius,ring)}
  }
 }
 companion object{
  @Volatile private var instance:OverlayService?=null
  fun status(c:Context,s:String){val service=instance;if(service!=null){service.main.post{service.badge?.text=s};return};try{c.startService(Intent(c,OverlayService::class.java).setAction("STATUS").putExtra("msg",s))}catch(_:Exception){}}
  fun pointer(c:Context,x1:Float,y1:Float,x2:Float,y2:Float){val service=instance;if(service!=null){service.main.post{service.grid?.show(x1,y1,x2,y2)};return};try{c.startService(Intent(c,OverlayService::class.java).setAction("POINTER").putExtra("x1",x1).putExtra("y1",y1).putExtra("x2",x2).putExtra("y2",y2))}catch(_:Exception){}}
  fun setTargets(c:Context,list:List<NodeCatalog.Target>){val service=instance;if(service!=null){service.main.post{service.grid?.invalidate()};return};try{c.startService(Intent(c,OverlayService::class.java).setAction("TARGETS"))}catch(_:Exception){}}
 }
}