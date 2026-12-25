package com.screenpilot.ai
import android.app.*
import android.content.Intent
import android.os.*
import android.speech.*
class VoiceCommandService:Service(),RecognitionListener{
 private val h=Handler(Looper.getMainLooper());private var sr:SpeechRecognizer?=null;private var last="";private var at=0L;private var stopped=false;private var retry=700L
 override fun onBind(i:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager;nm.createNotificationChannel(NotificationChannel("sp_voice","ScreenPilot listening",NotificationManager.IMPORTANCE_LOW))};val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,"sp_voice")else Notification.Builder(this);startForeground(9,n.setContentTitle("ScreenPilot AI").setContentText("Voice control active").setSmallIcon(android.R.drawable.ic_btn_speak_now).build())}
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{if(i?.action=="STOP"){stopped=true;stop();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY};stopped=false;listen();return START_NOT_STICKY}
 private fun listen(){if(stopped)return
  if(!SpeechRecognizer.isRecognitionAvailable(this)){ActionLog.add(this,"FAILED","No speech recognition provider");OverlayService.status(this,"No speech recognition provider");stopSelf();return}
  if(sr==null){sr=if(Build.VERSION.SDK_INT>=31&&AppPrefs.offline(this)&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this))SpeechRecognizer.createOnDeviceSpeechRecognizer(this)else SpeechRecognizer.createSpeechRecognizer(this);sr?.setRecognitionListener(this)}
  try{val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,AppPrefs.language(this@VoiceCommandService));putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,AppPrefs.offline(this@VoiceCommandService))};sr?.startListening(i);OverlayService.status(this,"Listening • "+AppPrefs.language(this))}
  catch(e:Exception){scheduleRetry()}
 }
 private fun scheduleRetry(){if(!stopped){h.removeCallbacks(retryTask);h.postDelayed(retryTask,retry);retry=(retry*1.5).toLong().coerceAtMost(6000)}}
 private val retryTask=Runnable{try{sr?.cancel()}catch(_:Exception){};listen()}
 override fun onResults(b:Bundle?){retry=700L;val results=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty();val heard=results.firstOrNull().orEmpty();ActionLog.add(this,"HEARD",heard.ifBlank{"No speech recognized"});val cmd=results.firstNotNullOfOrNull{CommandParser.parse(it)}
  if(cmd!=null){ActionLog.add(this,"PARSED",cmd.toString());val now=System.currentTimeMillis();if(heard!=last||now-at>2200){last=heard;at=now;val ok=ScreenPilotAccessibilityService.execute(cmd);if(!ok){ActionLog.add(this,"FAILED","Accessibility unavailable, target missing or dispatch rejected");OverlayService.status(this,"Not executed • check Accessibility / UI ID")}else OverlayService.status(this,"Command sent")}else ActionLog.add(this,"IGNORED","Duplicate speech suppressed")}
  else if(heard.isNotBlank()){ActionLog.add(this,"REJECTED",heard);OverlayService.status(this,"Unsupported command • ignored")}
  h.postDelayed({listen()},650)}
 override fun onError(e:Int){ActionLog.add(this,"VOICE_ERROR","Speech recognizer error $e");OverlayService.status(this,"Recognition paused • retrying");scheduleRetry()}
 override fun onReadyForSpeech(p:Bundle?){retry=700L};override fun onBeginningOfSpeech(){};override fun onRmsChanged(r:Float){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){};override fun onPartialResults(b:Bundle?){};override fun onEvent(t:Int,b:Bundle?){}
 private fun stop(){h.removeCallbacksAndMessages(null);try{sr?.cancel();sr?.destroy()}catch(_:Exception){};sr=null}
 override fun onDestroy(){stopped=true;stop();super.onDestroy()}
}