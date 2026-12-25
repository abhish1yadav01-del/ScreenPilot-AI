package com.screenpilot.ai
import android.app.*
import android.content.Intent
import android.os.*
import android.speech.*
class VoiceCommandService:Service(),RecognitionListener{
 private val h=Handler(Looper.getMainLooper());private var sr:SpeechRecognizer?=null;private var last="";private var at=0L
 override fun onBind(i:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager;nm.createNotificationChannel(NotificationChannel("sp_voice","ScreenPilot listening",NotificationManager.IMPORTANCE_LOW))};val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,"sp_voice")else Notification.Builder(this);startForeground(9,n.setContentTitle("ScreenPilot AI").setContentText("Voice control active").setSmallIcon(android.R.drawable.ic_btn_speak_now).build())}
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{if(i?.action=="STOP"){stop();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY};listen();return START_STICKY}
 private fun listen(){
  if(!SpeechRecognizer.isRecognitionAvailable(this)){OverlayService.status(this,"No speech recognition provider");stopSelf();return}
  if(sr==null){sr=if(Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this))SpeechRecognizer.createOnDeviceSpeechRecognizer(this)else SpeechRecognizer.createSpeechRecognizer(this);sr?.setRecognitionListener(this)}
  try{val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN");putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)};sr?.startListening(i);OverlayService.status(this,"Listening for explicit commands")}catch(e:Exception){OverlayService.status(this,"Speech start error: ${e.javaClass.simpleName}");h.postDelayed({listen()},1800)}
 }
 override fun onResults(b:Bundle?){val heard=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty();val c=CommandParser.parse(heard);if(c!=null){val now=System.currentTimeMillis();if(heard!=last||now-at>1800){last=heard;at=now;val ok=ScreenPilotAccessibilityService.execute(c);OverlayService.status(this,if(ok)"Dispatched: $heard" else "Not executed: Accessibility service unavailable")}else OverlayService.status(this,"Duplicate ignored")}else OverlayService.status(this,if(heard.isBlank())"No speech recognized" else "Unsupported command: $heard");h.postDelayed({listen()},500)}
 override fun onError(e:Int){OverlayService.status(this,"Recognition error $e; retrying");h.postDelayed({listen()},1200)}
 override fun onReadyForSpeech(p:Bundle?){};override fun onBeginningOfSpeech(){};override fun onRmsChanged(r:Float){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){};override fun onPartialResults(b:Bundle?){};override fun onEvent(t:Int,b:Bundle?){}
 private fun stop(){h.removeCallbacksAndMessages(null);sr?.destroy();sr=null}
 override fun onDestroy(){stop();super.onDestroy()}
}