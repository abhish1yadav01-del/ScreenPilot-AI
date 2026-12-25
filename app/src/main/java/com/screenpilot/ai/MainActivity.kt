package com.screenpilot.ai
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
class MainActivity:Activity(){
 private lateinit var status:TextView;private lateinit var history:TextView
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val root=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_HORIZONTAL;setPadding(20,24,20,24)}
 root.addView(TextView(this).apply{text="ScreenPilot AI";textSize=28f});status=TextView(this).apply{text="Grant permissions, enable Accessibility, then start preview and voice control.";setPadding(0,14,0,14)};root.addView(status)
 fun btn(t:String,f:()->Unit){root.addView(Button(this).apply{text=t;setOnClickListener{f()}})}
 btn("Grant microphone permission"){requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),1)}
 btn("Allow floating overlay"){startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))}
 btn("Enable Accessibility service"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
 btn("Show ID grid"){if(Settings.canDrawOverlays(this))startService(Intent(this,OverlayService::class.java))else status.text="Allow overlay permission first."}
 btn("Start live screen preview"){if(!Settings.canDrawOverlays(this))status.text="Allow overlay permission first." else{val m=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager;startActivityForResult(m.createScreenCaptureIntent(),4102)}}
 btn("Stop screen preview"){stopService(Intent(this,ScreenPreviewService::class.java))}
 btn("Start voice listener"){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=0)status.text="Grant microphone permission first." else{val i=Intent(this,VoiceCommandService::class.java);if(Build.VERSION.SDK_INT>=26)startForegroundService(i)else startService(i);status.text="Voice listener starting."}}
 btn("Stop voice listener"){startService(Intent(this,VoiceCommandService::class.java).setAction("STOP"))}
 btn("EMERGENCY STOP all services"){stopService(Intent(this,VoiceCommandService::class.java));stopService(Intent(this,ScreenPreviewService::class.java));stopService(Intent(this,OverlayService::class.java));status.text="All ScreenPilot services stopped."}
 btn("Clear history"){ActionLog.clear(this);refresh()}
 root.addView(TextView(this).apply{text="Commands: Tap ID A01 • Long press ID B02 • Drag ID B02 to ID C03 • Swipe up/down/left/right\n\nScreen capture needs Android approval. Gesture completion does not prove app acceptance.";setPadding(0,16,0,14)})
 root.addView(TextView(this).apply{text="Recent action history";textSize=18f});history=TextView(this).apply{textSize=13f};root.addView(history)
 val scroll=ScrollView(this);scroll.addView(root);setContentView(scroll);refresh()}
 @Deprecated("Android compatibility") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==4102){if(resultCode==RESULT_OK&&data!=null){val i=Intent(this,ScreenPreviewService::class.java).putExtra(ScreenPreviewService.CODE,resultCode).putExtra(ScreenPreviewService.DATA,data);if(Build.VERSION.SDK_INT>=26)startForegroundService(i)else startService(i);status.text="Screen capture approved; preview starting."}else status.text="Screen capture not approved."}}
 override fun onResume(){super.onResume();if(::history.isInitialized)refresh()}
 private fun refresh(){history.text=ActionLog.read(this).take(20).joinToString("\n"){val a=it.split("|",limit=3);if(a.size==3)"[${a[0]}] ${a[1]} — ${a[2]}" else it}.ifBlank{"No actions yet."}}
}