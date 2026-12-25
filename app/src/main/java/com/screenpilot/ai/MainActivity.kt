package com.screenpilot.ai
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
class MainActivity:Activity(){
 private lateinit var status:TextView
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val l=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_HORIZONTAL;setPadding(24,30,24,24)}
 l.addView(TextView(this).apply{text="ScreenPilot AI";textSize=28f})
 status=TextView(this).apply{text="Grant permissions, enable Accessibility, then start the overlay and listener.";setPadding(0,20,0,20)};l.addView(status)
 fun button(t:String,f:()->Unit){l.addView(Button(this).apply{text=t;setOnClickListener{f()}})}
 button("Grant microphone"){requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),1)}
 button("Allow overlay"){startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))}
 button("Enable Accessibility"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
 button("Show ID grid"){if(Settings.canDrawOverlays(this))startService(Intent(this,OverlayService::class.java))else status.text="Grant overlay permission first"}
 button("Start voice listener"){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=0){status.text="Grant microphone first";return@button};try{if(Build.VERSION.SDK_INT>=26)startForegroundService(Intent(this,VoiceCommandService::class.java))else startService(Intent(this,VoiceCommandService::class.java));status.text="Listening service requested"}catch(e:Exception){status.text="Start failed: ${e.message}"}}
 button("Stop voice listener"){startService(Intent(this,VoiceCommandService::class.java).setAction("STOP"))}
 button("Hide overlay"){stopService(Intent(this,OverlayService::class.java))}
 l.addView(TextView(this).apply{text="Commands: tap ID A01; long press ID B02; drag ID B02 to ID C03; swipe up/down/left/right. Gesture completion does not prove app acceptance.";setPadding(0,20,0,0)})
 setContentView(l)}
}