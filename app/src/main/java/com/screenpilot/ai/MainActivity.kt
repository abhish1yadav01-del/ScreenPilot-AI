package com.screenpilot.ai
import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
class MainActivity:Activity(){
 private lateinit var status:TextView
 private lateinit var history:TextView
 private lateinit var targets:TextView
 private lateinit var checklist:TextView
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_HORIZONTAL;setPadding(20,24,20,24)}
  root.addView(TextView(this).apply{text="ScreenPilot AI";textSize=28f})
  status=TextView(this).apply{text=if(BuildConfig.FULL_AUTOMATION)"Welcome. Complete the permission checklist, then enable the grid and voice listener." else "ScreenPilot Lite: local screen preview and OCR only. Gesture automation and microphone control are not included.";setPadding(0,14,0,14)}
  root.addView(status)
  checklist=TextView(this).apply{textSize=13f}
  root.addView(checklist)
  fun btn(t:String,f:()->Unit){root.addView(Button(this).apply{text=t;setOnClickListener{f()}})}
  fun section(t:String){root.addView(TextView(this).apply{text=t;textSize=18f;setPadding(0,18,0,8)})}
  section("Permissions and controls")
  if(BuildConfig.FULL_AUTOMATION)btn("Grant microphone permission"){requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),1)}
  btn("Allow floating overlay"){startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))}
  if(BuildConfig.FULL_AUTOMATION)btn("Enable Accessibility service"){showAccessibilityDisclosure()}
  if(Build.VERSION.SDK_INT>=33)btn("Allow notifications"){requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),2)}
  btn("Show ID grid and detected UI labels"){if(Settings.canDrawOverlays(this))startService(Intent(this,OverlayService::class.java))else status.text="Allow overlay permission first."}
  if(BuildConfig.FULL_AUTOMATION)btn("Refresh visible UI targets"){targets.text=ScreenPilotAccessibilityService.executeRefresh(this);status.text="Visible UI target list refreshed."}
  btn("Start live screen preview"){if(!Settings.canDrawOverlays(this))status.text="Allow overlay permission first." else{val m=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager;startActivityForResult(m.createScreenCaptureIntent(),4102)}}
  btn("Pause screen preview"){startService(Intent(this,ScreenPreviewService::class.java).setAction("PAUSE"))}
  btn("Resume screen preview"){startService(Intent(this,ScreenPreviewService::class.java).setAction("RESUME"))}
  btn("Stop screen preview"){stopService(Intent(this,ScreenPreviewService::class.java))}
  btn("Hide ID grid"){stopService(Intent(this,OverlayService::class.java))}
  if(BuildConfig.FULL_AUTOMATION){btn("Start voice listener"){showVoiceDisclosure()};btn("Stop voice listener"){startService(Intent(this,VoiceCommandService::class.java).setAction("STOP"))}}
  btn("EMERGENCY STOP all services"){stopService(Intent(this,VoiceCommandService::class.java));stopService(Intent(this,ScreenPreviewService::class.java));stopService(Intent(this,OverlayService::class.java));status.text="All ScreenPilot services stopped."}
  section("Settings")
  root.addView(TextView(this).apply{text="Grid size (4–12)";textSize=14f})
  root.addView(SeekBar(this).apply{max=8;progress=AppPrefs.grid(this@MainActivity)-4;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,u:Boolean){if(u){AppPrefs.setGrid(this@MainActivity,v+4);status.text="Grid size set to ${v+4} × ${v+4}."}};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})})
  root.addView(TextView(this).apply{text="Speech language";textSize=14f})
  val langs=listOf("English (India)" to "en-IN","Hindi (India)" to "hi-IN","English (US)" to "en-US")
  root.addView(Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,langs.map{it.first});setSelection(langs.indexOfFirst{it.second==AppPrefs.language(this@MainActivity)}.coerceAtLeast(0));onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:android.widget.AdapterView<*>?){};override fun onItemSelected(p:android.widget.AdapterView<*>?,v:android.view.View?,pos:Int,id:Long){AppPrefs.setLanguage(this@MainActivity,langs[pos].second)}}})
  root.addView(CheckBox(this).apply{text="Prefer offline speech recognition (provider may still use network)";isChecked=AppPrefs.offline(this@MainActivity);setOnCheckedChangeListener{_,v->AppPrefs.setOffline(this@MainActivity,v)}})
  root.addView(TextView(this).apply{text="Gesture sensitivity";textSize=14f})
  root.addView(SeekBar(this).apply{max=9;progress=AppPrefs.sensitivity(this@MainActivity)-1;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,u:Boolean){if(u)AppPrefs.setSensitivity(this@MainActivity,v+1)};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})})
  root.addView(TextView(this).apply{text="Swipe duration";textSize=14f})
  root.addView(SeekBar(this).apply{max=850;progress=AppPrefs.swipeDuration(this@MainActivity)-250;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,u:Boolean){if(u)AppPrefs.setSwipeDuration(this@MainActivity,v+250)};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})})
  root.addView(TextView(this).apply{text="Preview width";textSize=14f})
  root.addView(SeekBar(this).apply{max=340;progress=AppPrefs.previewWidth(this@MainActivity)-180;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,u:Boolean){if(u)AppPrefs.setPreviewWidth(this@MainActivity,v+180)};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})})
  section("Supported spoken commands")
  root.addView(TextView(this).apply{text="Tap ID A01 • Long press ID B02 • Drag ID B02 to ID C03 • Swipe up/down/left/right • Tap ID UI01 • Tap ID TXT01 • Tap button Save\nHindi: टैप आईडी ए शून्य एक • स्वाइप ऊपर";setPadding(0,8,0,12)})
  section("Detected interface elements")
  targets=TextView(this).apply{textSize=12f};root.addView(targets)
  section("Recent action history")
  history=TextView(this).apply{textSize=12f};root.addView(history)
  btn("Clear history"){ActionLog.clear(this);refresh()}
  btn("Read privacy policy"){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/abhish1yadav01-del/ScreenPilot-AI/blob/main/PRIVACY.md")))}catch(_:Exception){status.text="Could not open privacy policy."}}
  section("Privacy and limitations")
  root.addView(TextView(this).apply{text="ScreenPilot does not connect to Gemini or upload screen images itself. Screen capture is processed in memory for the preview and local on-device OCR; OCR is not a visual reasoning model. Speech is handled by the Android speech provider selected in settings. Accessibility access can read visible UI text and controls in apps you use; enable it only while you want ScreenPilot active. Protected content may be hidden. Screen changes are signals, not proof that the intended action succeeded."})
  val scroll=ScrollView(this);scroll.addView(root);setContentView(scroll)
  refresh();refreshTargets();updateChecklist()
 }
 @Deprecated("Android compatibility")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==4102){if(resultCode==RESULT_OK&&data!=null){val i=Intent(this,ScreenPreviewService::class.java).putExtra(ScreenPreviewService.CODE,resultCode).putExtra(ScreenPreviewService.DATA,data);if(Build.VERSION.SDK_INT>=26)startForegroundService(i)else startService(i);status.text="Screen capture approved; preview starting."}else status.text="Screen capture not approved."}}
 override fun onResume(){super.onResume();if(::history.isInitialized){refresh();refreshTargets();updateChecklist()}}
 private fun showAccessibilityDisclosure(){
  AlertDialog.Builder(this)
   .setTitle("ScreenPilot Accessibility access")
   .setMessage("If you continue, Android will let ScreenPilot inspect visible text, labels and control positions in the app currently on screen. ScreenPilot uses this only to show temporary UI IDs and carry out supported commands after you deliberately start the voice listener. The service may receive any text or labels exposed by the active app, which can include sensitive information. ScreenPilot does not intentionally collect passwords, but it cannot guarantee that other apps hide them from Android accessibility APIs. Current target labels and screen bounds are stored locally on this device. Do not use ScreenPilot on banking, payment, password or other sensitive screens. You can stop the listener and disable this service at any time in Android Settings. Continue only if you understand and agree.")
   .setNegativeButton("Cancel",null)
   .setPositiveButton("Continue to Android settings"){_,_->startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
   .show()
 }
 private fun showVoiceDisclosure(){
  AlertDialog.Builder(this)
   .setTitle("ScreenPilot microphone use")
   .setMessage("While the voice listener is running, ScreenPilot uses the microphone to recognize spoken commands. Recognition is handled by the speech-recognition provider on your Android device; depending on that provider and its settings, audio may be processed on-device or sent to its service. ScreenPilot stores a short local action history that can include recognized command text. Tap Stop voice listener when finished. Start only when you intend ScreenPilot to listen.")
   .setNegativeButton("Cancel",null)
   .setPositiveButton("Continue"){_,_->
    if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)status.text="Grant microphone permission first."
    else{val i=Intent(this,VoiceCommandService::class.java);if(Build.VERSION.SDK_INT>=26)startForegroundService(i)else startService(i);status.text="Voice listener starting."}
   }.show()
 }
 private fun updateChecklist(){
  val enabled=Settings.Secure.getString(contentResolver,Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
  val component=ComponentName(this,ScreenPilotAccessibilityService::class.java).flattenToString()
  val accessibility=BuildConfig.FULL_AUTOMATION && enabled.split(":").any{it.equals(component,true)}
  val mic=if(!BuildConfig.FULL_AUTOMATION)"Not included in Lite" else if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)"Granted" else "Needed"
  val overlay=if(Settings.canDrawOverlays(this))"Granted" else "Needed"
  val a11y=if(!BuildConfig.FULL_AUTOMATION)"Not included in Lite" else if(accessibility)"Enabled" else "Needed"
  checklist.text="Permission checklist\nMicrophone: $mic\nOverlay: $overlay\nAccessibility: $a11y\nScreen capture: approve when starting preview."
 }
 private fun refresh(){history.text=ActionLog.read(this).take(30).joinToString("\n"){val a=it.split("|",limit=3);if(a.size==3)"[${a[0]}] ${a[1]} — ${a[2]}" else it}.ifBlank{"No actions yet."}}
 private fun refreshTargets(){targets.text=NodeCatalog.allTargets(this).joinToString("\n"){"${it.id} • ${it.label}"}.ifBlank{"No UI elements detected yet. Open another app and refresh."}}
}