package com.screenpilot.ai
import android.app.*
import android.content.Intent
import android.os.*
import android.speech.*
class VoiceCommandService:Service(),RecognitionListener{
 private val h=Handler(Looper.getMainLooper());private var sr:SpeechRecognizer?=null;private var last="";private var at=0L;private var stopped=false;private var retry=700L
 override fun onBind(i:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager;nm.createNotificationChannel(NotificationChannel("sp_voice","ScreenPilot listening",NotificationManager.IMPORTANCE_LOW))};val n=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,"sp_voice")else Notification.Builder(this);startForeground(9,n.setContentTitle("ScreenPilot AI").setContentText("Voice control active").setSmallIcon(android.R.drawable.ic_btn_speak_now).build())}
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{if(i?.action=="STOP"){stopped=true;stop();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY};stopped=false;listen();return START_STICKY}
 private fun listen(){if(stopped)return
  if(!SpeechRecognizer.isRecognitionAvailable(this)){ActionLog.add(this,"FAILED","No speech recognition provider");OverlayService.status(this,"No speech recognition provider");stopSelf();return}
  if(sr==null){sr=if(Build.VERSION.SDK_INT>=31&&AppPrefs.offline(this)&&SpeechRecognizer.isOnDeviceRecognitionAvailable(this))SpeechRecognizer.createOnDeviceSpeechRecognizer(this)else SpeechRecognizer.createSpeechRecognizer(this);sr?.setRecognitionListener(this)}
  try{val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,AppPrefs.language(this@VoiceCommandService));putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,AppPrefs.offline(this@VoiceCommandService))};sr?.startListening(i);OverlayService.status(this,"Listening • "+AppPrefs.language(this))}
  catch(e:Exception){scheduleRetry()}
 }
 private fun scheduleRetry(){if(!stopped){h.removeCallbacks(retryTask);h.postDelayed(retryTask,retry);retry=(retry*1.5).toLong().coerceAtMost(6000)}}
 private val retryTask=Runnable{try{sr?.cancel()}catch(_:Exception){};listen()}
 override fun onResults(b:Bundle?){
  retry=700L
  val candidates=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
  val parsed=candidates.mapNotNull{phrase->CommandParser.parse(phrase)?.let{phrase to it}}
  val distinct=parsed.distinctBy{it.second}
  when{
   distinct.isEmpty()->{val heard=candidates.firstOrNull().orEmpty();if(heard.isNotBlank())ActionLog.add(this,"IGNORED","Not an explicit supported command: "+heard);OverlayService.status(this,"No explicit command • ignored")}
   distinct.size>1->{ActionLog.add(this,"AMBIGUOUS","Speech alternatives produced different commands; no action taken");OverlayService.status(this,"Ambiguous speech • say command again")}
   else->{val (heard,cmd)=distinct.first();val now=System.currentTimeMillis()
    if(heard.equals(last,true)&&now-at<3000L)ActionLog.add(this,"IGNORED","Duplicate command suppressed")
    else{last=heard;at=now;ActionLog.add(this,"HEARD",heard);ActionLog.add(this,"PARSED",cmd.toString());val accepted=ScreenPilotAccessibilityService.execute(cmd)
     if(!accepted){ActionLog.add(this,"REJECTED","Controller unavailable or target not current");OverlayService.status(this,"Not executed • refresh target / check Accessibility")}
     else OverlayService.status(this,"Command dispatched • verify on screen")
    }
   }
  }
  h.postDelayed({listen()},700)
 }
 override fun onError(e:Int){ActionLog.add(this,"VOICE_ERROR","Speech recognizer error $e");OverlayService.status(this,"Recognition paused • retrying");scheduleRetry()}
 override fun onReadyForSpeech(p:Bundle?){retry=700L};override fun onBeginningOfSpeech(){};override fun onRmsChanged(r:Float){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){};override fun onPartialResults(b:Bundle?){};override fun onEvent(t:Int,b:Bundle?){}
 private fun stop(){h.removeCallbacksAndMessages(null);try{sr?.cancel();sr?.destroy()}catch(_:Exception){};sr=null}
 override fun onDestroy(){stopped=true;stop();super.onDestroy()}
}