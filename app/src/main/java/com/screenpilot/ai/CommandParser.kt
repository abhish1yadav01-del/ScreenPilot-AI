package com.screenpilot.ai
sealed class Cmd { data class Tap(val id:String,val hold:Boolean=false):Cmd(); data class UiTap(val target:String,val hold:Boolean=false):Cmd(); data class Drag(val a:String,val b:String):Cmd(); data class Swipe(val d:String):Cmd() }
object CommandParser {
 private val digits=mapOf("zero" to "0","oh" to "0","one" to "1","two" to "2","three" to "3","four" to "4","five" to "5","six" to "6","seven" to "7","eight" to "8","nine" to "9","ten" to "10","eleven" to "11","twelve" to "12")
 private fun norm(raw:String):String {
  var s=raw.lowercase()
  val hindiDigits=mapOf("शून्य" to "0","एक" to "1","दो" to "2","तीन" to "3","चार" to "4","पांच" to "5","पाँच" to "5","छह" to "6","सात" to "7","आठ" to "8","नौ" to "9","दस" to "10","ग्यारह" to "11","बारह" to "12")
  hindiDigits.forEach{(a,b)->s=s.replace(a,b)}
  val replacements=listOf("लंबा दबाएं" to "long press","लंबे समय तक दबाएं" to "long press","टैप" to "tap","क्लिक" to "click","आईडी" to "id","खींचें" to "drag","ड्रैग" to "drag","से" to "to","स्वाइप" to "swipe","ऊपर" to "up","नीचे" to "down","बाएं" to "left","बायें" to "left","दाएं" to "right","दायें" to "right","ए" to "a","बी" to "b","सी" to "c","डी" to "d","ई" to "e","एफ" to "f","जी" to "g","एच" to "h","आई" to "i","जे" to "j","के" to "k","एल" to "l")
  replacements.forEach{(a,b)->s=s.replace(a,b)}
  s=s.replace(Regex("[^a-z0-9 ]")," ").replace(Regex("\\s+")," ").trim()
  digits.forEach{(w,d)->s=s.replace(Regex("\\b$w\\b"),d)}
  return s.replace(Regex("\\b0\\s+([1-9])\\b"),"0$1")
 }
 fun parse(raw:String):Cmd? {
  val s=norm(raw);val ids=Regex("\\b([a-l])\\s*(0?[1-9]|1[0-2])\\b").findAll(s).map{it.groupValues[1].uppercase()+it.groupValues[2].padStart(2,'0')}.toList()
  if(s.startsWith("drag")&&s.contains(" to ")&&ids.size==2)return Cmd.Drag(ids[0],ids[1])
  val ui=Regex("\\bui\\s*0?([1-9][0-9]?)\\b").find(s)?.groupValues?.get(1)?.toIntOrNull()
  if((s.startsWith("tap")||s.startsWith("click")||s.startsWith("select"))&&ui!=null&&s.contains("id"))return Cmd.UiTap("UI"+ui.toString().padStart(2,'0'))
  if((s.startsWith("long press")||s.startsWith("hold"))&&ui!=null&&s.contains("id"))return Cmd.UiTap("UI"+ui.toString().padStart(2,'0'),true)
  if((s.startsWith("tap")||s.startsWith("click"))&&s.contains("id")&&ids.size==1)return Cmd.Tap(ids[0])
  if((s.startsWith("long press")||s.startsWith("hold"))&&s.contains("id")&&ids.size==1)return Cmd.Tap(ids[0],true)
  if(s.startsWith("tap button ")||s.startsWith("click button ")||s.startsWith("tap element ")||s.startsWith("click element ")){val q=s.substringAfter("button ",s.substringAfter("element ")).trim();if(q.length in 2..64)return Cmd.UiTap(q)}
  return listOf("up","down","left","right").firstOrNull{s=="swipe $it"||s=="scroll $it"}?.let{Cmd.Swipe(it)}
 }
}