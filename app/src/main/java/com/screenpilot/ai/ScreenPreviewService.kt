package com.screenpilot.ai
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.*
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.ImageView
class ScreenPreviewService:Service(){
 private var projection:MediaProjection?=null;private var reader:ImageReader?=null;private var display:VirtualDisplay?=null;private var wm:WindowManager?=null;private var preview:ImageView?=null;private var thread:HandlerThread?=null;private var worker:Handler?=null;private var last=0L;private var params:WindowManager.LayoutParams?=null;private var oldBitmap:Bitmap?=null;private var captureWidth=0;private var captureHeight=0;private var captureDpi=0;private var displayManager:DisplayManager?=null;private var displayListener:DisplayManager.DisplayListener?=null
 override fun onBind(i:Intent?):IBinder?=null
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{if(i?.action=="PAUSE"){display?.setSurface(null);OverlayService.status(this,"Preview paused");return START_STICKY};if(i?.action=="RESUME"){display?.setSurface(reader?.surface);OverlayService.status(this,"Preview resumed");return START_STICKY};if(projection!=null)return START_NOT_STICKY;if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY};val code=i?.getIntExtra(CODE,0)?:0
 @Suppress("DEPRECATION") val data=if(Build.VERSION.SDK_INT>=33)i?.getParcelableExtra(DATA,Intent::class.java)else i?.getParcelableExtra(DATA) as? Intent
 if(code==0||data==null){stopSelf();return START_NOT_STICKY}
 val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager;if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("sp_capture","ScreenPilot capture",NotificationManager.IMPORTANCE_LOW))
 val b=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,"sp_capture")else Notification.Builder(this)
 val n=b.setContentTitle("ScreenPilot AI").setContentText("Screen preview active • stop from app").setSmallIcon(android.R.drawable.ic_menu_view).build()
 if(Build.VERSION.SDK_INT>=29)startForeground(10,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)else startForeground(10,n)
 try{projection=(getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(code,data);val w=resources.displayMetrics.widthPixels.coerceAtLeast(1);val h=resources.displayMetrics.heightPixels.coerceAtLeast(1);val dpi=resources.displayMetrics.densityDpi;captureWidth=w;captureHeight=h;captureDpi=dpi
 thread=HandlerThread("SP-capture").apply{start()};worker=Handler(thread!!.looper);reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);reader?.setOnImageAvailableListener({r->drawFrame(r)},worker)
 projection?.registerCallback(object:MediaProjection.Callback(){override fun onStop(){stopSelf()}},worker)
 display=projection?.createVirtualDisplay("ScreenPilotPreview",w,h,dpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader?.surface,null,worker)
 displayManager=getSystemService(DISPLAY_SERVICE) as DisplayManager;displayListener=object:DisplayManager.DisplayListener{override fun onDisplayAdded(id:Int){};override fun onDisplayRemoved(id:Int){};override fun onDisplayChanged(id:Int){if(id==Display.DEFAULT_DISPLAY)resizeCapture()}};displayManager?.registerDisplayListener(displayListener,worker)
 attach();OverlayService.status(this,"Live screen preview active")
 }catch(e:Exception){OverlayService.status(this,"Preview failed: "+e.javaClass.simpleName);stopSelf()};return START_NOT_STICKY}
 private fun attach(){
  wm=getSystemService(WINDOW_SERVICE) as WindowManager;val width=AppPrefs.previewWidth(this)
  preview=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER;setBackgroundColor(0xDD101820.toInt());contentDescription="Live screen preview";setOnTouchListener(object:View.OnTouchListener{var sx=0f;var sy=0f;var ox=0;var oy=0;override fun onTouch(v:View,e:MotionEvent):Boolean{val lp=params?:return false;when(e.action){MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;ox=lp.x;oy=lp.y;return true};MotionEvent.ACTION_MOVE->{lp.x=ox+(e.rawX-sx).toInt();lp.y=oy+(e.rawY-sy).toInt();wm?.updateViewLayout(v,lp);return true}};return true}})}
  params=WindowManager.LayoutParams(width,(width*resources.displayMetrics.heightPixels.toFloat()/resources.displayMetrics.widthPixels).toInt().coerceAtLeast(100),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.START;x=10;y=100}
  wm?.addView(preview,params)
 }
 private fun resizeCapture(){
  val dm=resources.displayMetrics;val w=dm.widthPixels.coerceAtLeast(1);val h=dm.heightPixels.coerceAtLeast(1);val dpi=dm.densityDpi
  if(w==captureWidth&&h==captureHeight)return
  val next=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);next.setOnImageAvailableListener({r->drawFrame(r)},worker)
  val old=reader
  try{display?.resize(w,h,dpi);display?.setSurface(next.surface)}catch(_:Exception){next.close();return}
  reader=next;captureWidth=w;captureHeight=h;captureDpi=dpi;old?.setOnImageAvailableListener(null,null);old?.close()
  params?.let{lp->lp.height=(lp.width*h.toFloat()/w).toInt().coerceAtLeast(100);preview?.let{v->wm?.updateViewLayout(v,lp)}}
 }
 private fun drawFrame(r:ImageReader){val img=try{r.acquireLatestImage()}catch(_:Exception){null}?:return;try{if(System.currentTimeMillis()-last<800)return;last=System.currentTimeMillis();val p=img.planes[0];val pad=(p.rowStride-p.pixelStride*img.width)/p.pixelStride;val full=Bitmap.createBitmap(img.width+pad,img.height,Bitmap.Config.ARGB_8888);p.buffer.rewind();full.copyPixelsFromBuffer(p.buffer);val crop=Bitmap.createBitmap(full,0,0,img.width,img.height);if(crop!==full)full.recycle();val ww=AppPrefs.previewWidth(this);val hh=(crop.height*ww.toFloat()/crop.width).toInt().coerceAtLeast(1);val scaled=Bitmap.createScaledBitmap(crop,ww,hh,true);if(scaled!==crop)crop.recycle();Handler(mainLooper).post{val old=oldBitmap;oldBitmap=scaled;preview?.setImageBitmap(scaled);if(old!=null&&old!==scaled&&!old.isRecycled)old.recycle()}}catch(_:Exception){}finally{img.close()}}
 override fun onDestroy(){try{displayManager?.unregisterDisplayListener(displayListener);display?.release();reader?.setOnImageAvailableListener(null,null);reader?.close();projection?.stop();preview?.let{wm?.removeView(it)};oldBitmap?.recycle()}catch(_:Exception){};thread?.quitSafely();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()}
 companion object{const val CODE="capture_code";const val DATA="capture_data"}
}