package com.screenpilot.ai
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
class OverlayService:Service(){
 private var wm:WindowManager?=null;private var grid:View?=null;private var badge:TextView?=null
 override fun onBind(i:Intent?):IBinder?=null
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{
  if(i?.action=="STATUS"){badge?.text=i.getStringExtra("msg")?:"ScreenPilot";return START_STICKY}
  if(grid!=null)return START_STICKY
  if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY}
  wm=getSystemService(WINDOW_SERVICE) as WindowManager
  grid=Grid(this)
  val gp=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.START}
  wm?.addView(grid,gp)
  badge=TextView(this).apply{text="ScreenPilot • READY";setTextColor(Color.WHITE);textSize=12f;setPadding(16,9,16,9);setBackgroundColor(0xDD202A38.toInt())}
  val bp=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.END;x=10;y=90}
  wm?.addView(badge,bp);return START_STICKY
 }
 override fun onDestroy(){try{grid?.let{wm?.removeView(it)};badge?.let{wm?.removeView(it)}}catch(_:Exception){};super.onDestroy()}
 private class Grid(c:android.content.Context):View(c){
  private val p=Paint().apply{color=0x6678D7FF;strokeWidth=1f;style=Paint.Style.STROKE}
  private val t=Paint().apply{color=0xCCFFFFFF.toInt();textSize=22f;textAlign=Paint.Align.CENTER}
  override fun onDraw(c:Canvas){val cw=width/8f;val ch=height/8f;for(r in 0..7)for(col in 0..7){val x=col*cw;val y=r*ch;c.drawRect(x,y,x+cw,y+ch,p);c.drawText("${'A'+r}${(col+1).toString().padStart(2,'0')}",x+cw/2,y+ch/2,t)}}
 }
 companion object{fun status(c:android.content.Context,s:String){c.startService(Intent(c,OverlayService::class.java).setAction("STATUS").putExtra("msg",s))}}
}