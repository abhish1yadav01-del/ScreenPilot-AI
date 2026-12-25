package com.screenpilot.ai
import android.content.Context
object AppPrefs {
 private fun p(c:Context)=c.getSharedPreferences("screenpilot_settings",0)
 fun grid(c:Context)=p(c).getInt("grid",8).coerceIn(4,12)
 fun setGrid(c:Context,v:Int)=p(c).edit().putInt("grid",v.coerceIn(4,12)).apply()
 fun language(c:Context)=p(c).getString("language","en-IN")?:"en-IN"
 fun setLanguage(c:Context,v:String)=p(c).edit().putString("language",v).apply()
 fun offline(c:Context)=p(c).getBoolean("offline",true)
 fun setOffline(c:Context,v:Boolean)=p(c).edit().putBoolean("offline",v).apply()
 fun sensitivity(c:Context)=p(c).getInt("sensitivity",5).coerceIn(1,10)
 fun setSensitivity(c:Context,v:Int)=p(c).edit().putInt("sensitivity",v.coerceIn(1,10)).apply()
 fun previewWidth(c:Context)=p(c).getInt("preview_width",320).coerceIn(180,520)
 fun setPreviewWidth(c:Context,v:Int)=p(c).edit().putInt("preview_width",v.coerceIn(180,520)).apply()
 fun swipeDuration(c:Context)=p(c).getInt("swipe_duration",600).coerceIn(250,1100)
 fun setSwipeDuration(c:Context,v:Int)=p(c).edit().putInt("swipe_duration",v.coerceIn(250,1100)).apply()
}
