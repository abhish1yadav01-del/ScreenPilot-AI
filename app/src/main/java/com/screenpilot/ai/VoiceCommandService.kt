package com.screenpilot.ai
import android.app.*
import android.content.Intent
import android.os.*
import android.speech.*
class VoiceCommandService:Service(),RecognitionListener{
 private val h=Handler(Looper.getMainLooper());private var sr:SpeechRecognizer?=null;private var last="";private var at=0L;private var stopped=false
 override fun onBind(i:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager;nm.createNotificationChannel(NotificationChannel("sp_voice","ScreenPilot listening",NotificationManager.IMPORTANCE_LOW))};val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,"sp_voice")else Notification.Builder(this);startForeground(9,n.setContentTitle("ScreenPilot AI").setContentText("Voice control active").setSmallIcon(android.R.drawable.ic_btn_speak_now).build())}
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{if(i?.action=="STOP"){stopped=true;stop();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY};stopped=false;listen();return START_NOT_STICKY}
 private fun listen(){if(stopped)return
  if(!SpeechRecognizer.isRecognitionAvailable(this)){ActionLog.add(this,"FAILED","No speech recognition provider");OverlayService.status(this,"No speech recognition provider");stopSelf();return}
  if(sr==null){sr=if(Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this))SpeechRecognizer.createOnDeviceSpeechRecognizer(this)else SpeechRecognizer.createSpeechRecognizer(this);sr?.setRecognitionListener(this)}
  try{val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN");putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)};sr?.startListening(i);OverlayService.status(this,"Listening for explicit commands")}catch(e:Exception){h.postDelayed({listen()},1600)}
 }
 override fun onResults(b:Bundle?){val heard=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty();ActionLog.add(this,"HEARD",heard.ifBlank{"No speech recognized"});val cmd=CommandParser.parse(heard)
  if(cmd!=null){ActionLog.add(this,"PARSED",cmd.toString());val now=System.currentTimeMillis();if(heard!=last||now-at>2200){last=heard;at=now;val ok=ScreenPilotAccessibilityService.execute(cmd);if(!ok){ActionLog.add(this,"FAILED","Accessibility unavailable or dispatch rejected");OverlayService.status(this,"Not executed • enable Accessibility")}else OverlayService.status(this,"Command dispatched")}else ActionLog.add(this,"IGNORED","Duplicate speech suppressed")}
  else if(heard.isNotBlank()){ActionLog.add(this,"REJECTED",heard);OverlayService.status(this,"Unsupported command • ignored")}
  h.postDelayed({listen()},550)}
 override fun onError(e:Int){OverlayService.status(this,"Recognition error $e • retry");if(!stopped)h.postDelayed({listen()},1200)}
 override fun onReadyForSpeech(p:Bundle?){};override fun onBeginningOfSpeech(){};override fun onRmsChanged(r:Float){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){};override fun onPartialResults(b:Bundle?){};override fun onEvent(t:Int,b:Bundle?){}
 private fun stop(){h.removeCallbacksAndMessages(null);try{sr?.cancel();sr?.destroy()}catch(_:Exception){};sr=null}
 override fun onDestroy(){stopped=true;stop();super.onDestroy()}
}
