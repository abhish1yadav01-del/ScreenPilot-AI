package com.screenpilot.ai
import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
object NodeCatalog {
 data class Target(val id:String,val label:String,val bounds:Rect,val nodePath:String)
 fun scan(service:AccessibilityService):List<Target>{
  val root=service.rootInActiveWindow?:return emptyList()
  val rootBounds=Rect();root.getBoundsInScreen(rootBounds)
  service.getSharedPreferences("sp_ui",0).edit().putString("content_bounds",listOf(rootBounds.left,rootBounds.top,rootBounds.right,rootBounds.bottom).joinToString(",")).apply()
  val found=mutableListOf<Pair<AccessibilityNodeInfo,Rect>>()
  fun walk(n:AccessibilityNodeInfo,d:Int){if(d>18||found.size>=100)return
   if(n.isVisibleToUser){val b=Rect();n.getBoundsInScreen(b);val label=n.text?.toString().orEmpty().ifBlank{n.contentDescription?.toString().orEmpty()};if(b.width()>18&&b.height()>18&&(n.isClickable||n.isFocusable||label.isNotBlank()))found.add(AccessibilityNodeInfo.obtain(n) to b)}
   for(i in 0 until n.childCount){val child=n.getChild(i)?:continue;try{walk(child,d+1)}finally{child.recycle()}}
  }
  try{walk(root,0)}finally{root.recycle()}
  val result=found.sortedWith(compareBy<Pair<AccessibilityNodeInfo,Rect>>{it.second.top}.thenBy{it.second.left}).take(60).mapIndexed{index,p->
   val n=p.first;val label=n.text?.toString().orEmpty().ifBlank{n.contentDescription?.toString().orEmpty()}.ifBlank{n.viewIdResourceName?.substringAfterLast("/")?:if(n.isClickable)"Clickable control" else "UI element"}
   Target("UI"+(index+1).toString().padStart(2,'0'),label.replace("|"," ").replace("\n"," ").take(42),p.second,n.viewIdResourceName.orEmpty())
  }
  found.forEach{it.first.recycle()}
  service.getSharedPreferences("sp_ui",0).edit().putString("targets",encode(result)).putLong("updated",System.currentTimeMillis()).apply()
  return result
 }
 fun setOcrTargets(c:android.content.Context,boxes:List<Pair<String,Rect>>){
  val targets=boxes.take(60).mapIndexed{i,p->Target("TXT"+(i+1).toString().padStart(2,'0'),p.first.replace("|"," ").replace("\n"," ").take(60),Rect(p.second),"OCR")}
  c.getSharedPreferences("sp_ui",0).edit().putString("ocr_targets",encode(targets)).putLong("ocr_updated",System.currentTimeMillis()).apply()
 }
 fun targets(c:android.content.Context)=decode(c.getSharedPreferences("sp_ui",0).getString("targets","").orEmpty())
 fun ocrTargets(c:android.content.Context):List<Target>{val p=c.getSharedPreferences("sp_ui",0);if(System.currentTimeMillis()-p.getLong("ocr_updated",0L)>5000L)return emptyList();return decode(p.getString("ocr_targets","").orEmpty())}
 fun allTargets(c:android.content.Context)=targets(c)+ocrTargets(c)
 private fun encode(a:List<Target>)=a.joinToString("\n"){it.id+"|"+it.label+"|"+listOf(it.bounds.left,it.bounds.top,it.bounds.right,it.bounds.bottom).joinToString(",")+"|"+it.nodePath}
 private fun decode(raw:String):List<Target> =raw.lineSequence().mapNotNull{line->val p=line.split("|",limit=4);if(p.size<3)null else try{val b=p[2].split(",").map{it.toInt()};if(b.size!=4)null else Target(p[0],p[1],Rect(b[0],b[1],b[2],b[3]),p.getOrElse(3){""})}catch(_:Exception){null}}.toList()
}
