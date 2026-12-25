package com.screenpilot.ai
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
object ActionLog{
 private const val P="sp_history";private const val K="items"
 @Synchronized fun add(c:Context,s:String,m:String){val p=c.getSharedPreferences(P,0);val t=SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(Date());val a=p.getString(K,"").orEmpty().lineSequence().filter{it.isNotBlank()}.toMutableList();a.add(0,"$t|$s|"+m.replace("|","/").replace("\n"," ").take(160));p.edit().putString(K,a.take(50).joinToString("\n")).apply()}
 fun read(c:Context)=c.getSharedPreferences(P,0).getString(K,"").orEmpty().lineSequence().filter{it.isNotBlank()}.toList()
 fun clear(c:Context){c.getSharedPreferences(P,0).edit().remove(K).apply()}
}