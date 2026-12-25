package com.screenpilot.ai
sealed class Cmd { data class Tap(val id:String,val hold:Boolean=false):Cmd(); data class Drag(val a:String,val b:String):Cmd(); data class Swipe(val d:String):Cmd() }
object CommandParser {
 private val id=Regex("\\b([A-H])\\s*0?([1-8])\\b",RegexOption.IGNORE_CASE)
 fun parse(raw:String):Cmd? {
  val s=raw.lowercase().replace(Regex("[^a-z0-9 ]")," ").replace(Regex("\\s+")," ").trim()
  val ids=id.findAll(s).map{it.groupValues[1].uppercase()+it.groupValues[2].padStart(2,'0')}.toList()
  if(s.startsWith("drag") && ids.size==2 && s.contains(" to ")) return Cmd.Drag(ids[0],ids[1])
  if((s.startsWith("tap")||s.startsWith("click"))&&ids.size==1)return Cmd.Tap(ids[0])
  if((s.startsWith("long press")||s.startsWith("hold"))&&ids.size==1)return Cmd.Tap(ids[0],true)
  val d=listOf("up","down","left","right").firstOrNull{s=="swipe $it"||s=="scroll $it"}
  return d?.let{Cmd.Swipe(it)}
 }
}