package com.screenpilot.ai
import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
object NodeCatalog {
 data class Target(val id:String,val label:String,val bounds:Rect,val nodePath:String)
 fun scan(service:AccessibilityService):List<Target>{
  val root=service.rootInActiveWindow?:return emptyList();val rootBounds=Rect();root.getBoundsInScreen(rootBounds);service.getSharedPreferences("sp_ui",0).edit().putString("content_bounds","${rootBounds.left},${rootBounds.top},${rootBounds.right},${rootBounds.bottom}").apply();val found=mutableListOf<Pair<AccessibilityNodeInfo,Rect>>()
  fun walk(n:AccessibilityNodeInfo,d:Int){if(d>18||found.size>=80)return
   if(n.isVisibleToUser){val r=Rect();n.getBoundsInScreen(r);val label=n.text?.toString().orEmpty().ifBlank{n.contentDescription?.toString().orEmpty()};if(r.width()>18&&r.height()>18&&(n.isClickable||n.isFocusable||label.isNotBlank()))found.add(AccessibilityNodeInfo.obtain(n) to r)}
   for(i in 0 until n.childCount){val child=n.getChild(i)?:continue;try{walk(child,d+1)}finally{child.recycle()}}
  }
  walk(root,0)
  val sorted=found.sortedWith(compareBy<Pair<AccessibilityNodeInfo,Rect>>{it.second.top}.thenBy{it.second.left}).take(60)
  val result=sorted.mapIndexed{index,p->val node=p.first;val raw=node.text?.toString().orEmpty().ifBlank{node.contentDescription?.toString().orEmpty()}.ifBlank{node.viewIdResourceName?.substringAfterLast("/")?:if(node.isClickable)"Clickable control" else "UI element"};Target("UI"+(index+1).toString().padStart(2,'0'),raw.replace("|"," ").replace("\n"," ").take(42),p.second,node.viewIdResourceName.orEmpty())}
  found.forEach{it.first.recycle()};root.recycle()
  service.getSharedPreferences("sp_ui",0).edit().putString("targets",result.joinToString("\n"){"${it.id}|${it.label}|${it.bounds.left},${it.bounds.top},${it.bounds.right},${it.bounds.bottom}|${it.nodePath}"}).putLong("updated",System.currentTimeMillis()).apply()
  return result
 }
 fun targets(c:android.content.Context):List<Target> = c.getSharedPreferences("sp_ui",0).getString("targets","").orEmpty().lineSequence().mapNotNull{line->val p=line.split("|",limit=4);if(p.size<3)null else try{val b=p[2].split(",").map{it.toInt()};Target(p[0],p[1],Rect(b[0],b[1],b[2],b[3]),p.getOrElse(3){""})}catch(_:Exception){null}}.toList()
}