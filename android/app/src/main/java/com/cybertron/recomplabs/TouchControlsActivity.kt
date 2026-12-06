package com.cybertron.recomplabs
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.min

class TouchControlsActivity : Activity() {
 private lateinit var keyboard: LinearLayout
 private lateinit var mouse: LinearLayout
 private lateinit var gamepad: LinearLayout
 private lateinit var log: TextView
 private val events = ArrayDeque<String>()
 private val bg = Color.rgb(8,13,22)
 private val surface = Color.rgb(18,29,42)
 private val cyan = Color.rgb(85,217,208)
 private val pale = Color.rgb(234,241,248)
 private val muted = Color.rgb(154,170,189)

 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  window.statusBarColor=bg; window.navigationBarColor=bg; window.decorView.setBackgroundColor(bg)
  requestedOrientation=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
  fun dp(n:Int)=(n*resources.displayMetrics.density+.5f).toInt()
  fun label(s:String,size:Float=14f,color:Int=pale)=TextView(this).apply { text=s; textSize=size; setTextColor(color) }
  fun panel()=LinearLayout(this).apply {
   orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(dp(8),dp(8),dp(8),dp(8))
   background=android.graphics.drawable.GradientDrawable().apply { setColor(surface); cornerRadius=dp(14).toFloat() }
  }
  fun row()=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
  fun add(parent:LinearLayout,child:View) { parent.addView(child,LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1f).apply { setMargins(dp(3),dp(3),dp(3),dp(3)) }) }
  fun held(title:String,code:String)=Button(this).apply {
   text=title; isAllCaps=false
   setOnTouchListener { _,e ->
    if(e.actionMasked==MotionEvent.ACTION_DOWN) emit(code+" DOWN")
    if(e.actionMasked==MotionEvent.ACTION_UP || e.actionMasked==MotionEvent.ACTION_CANCEL) emit(code+" UP")
    true
   }
  }
  val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(10),dp(8),dp(10),dp(8)); setBackgroundColor(bg) }
  root.addView(label("CYBERTRON • TOUCH CONTROL LAB",20f,cyan))
  root.addView(label("Prototype only — guest display/input transport is not connected.",12f,muted))
  val modes=row()
  listOf("KEYBOARD","MOUSE","GAMEPAD").forEach { mode -> add(modes,Button(this).apply { text=mode; setOnClickListener { showMode(mode) } }) }
  root.addView(modes)
  val scroll=ScrollView(this)
  val holder=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
  keyboard=panel(); mouse=panel(); gamepad=panel()
  holder.addView(keyboard); holder.addView(mouse); holder.addView(gamepad); scroll.addView(holder)
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))

  keyboard.addView(label("PC KEYBOARD • hold keys for down/up events",15f,cyan))
  val keyRows=listOf(listOf("ESC","1","2","3","4","5","6","7","8","9","0"),listOf("Q","W","E","R","T","Y","U","I","O","P"),listOf("A","S","D","F","G","H","J","K","L"),listOf("SHIFT","Z","X","C","V","B","N","M","ENTER"),listOf("CTRL","ALT","SPACE","TAB","BACK"))
  keyRows.forEach { keys ->
   val r=row()
   keys.forEach { k ->
    val code=when(k) { "ESC"->"ESC"; "SHIFT"->"LEFT_SHIFT"; "CTRL"->"LEFT_CTRL"; "ALT"->"LEFT_ALT"; "SPACE"->"SPACE"; "ENTER"->"ENTER"; "BACK"->"BACKSPACE"; else->k.lowercase() }
    add(r,held(k,"KEY_"+code))
   }
   keyboard.addView(r)
  }
  val edit=EditText(this).apply { hint="Text-entry test (local only)"; setTextColor(pale); setHintTextColor(muted); isSingleLine=true }
  keyboard.addView(edit)
  keyboard.addView(Button(this).apply { text="LOG TEXT ENTRY"; setOnClickListener { emit("TEXT "+edit.text.toString()) } })

  mouse.addView(label("MOUSE • drag inside pad to move pointer",15f,cyan))
  mouse.addView(Trackpad(this) { x,y,phase -> emit("MOUSE "+phase+" x="+x+" y="+y) },LinearLayout.LayoutParams(-1,dp(190)))
  val clicks=row()
  listOf("LEFT","RIGHT","MIDDLE","SCROLL_UP","SCROLL_DOWN").forEach { add(clicks,held(it,"MOUSE_"+it)) }
  mouse.addView(clicks)

  gamepad.addView(label("GAMEPAD • dual sticks, D-pad and face buttons",15f,cyan))
  val controls=row()
  add(controls,Stick(this,"LEFT_STICK") { n,x,y -> emit(n+" x="+x+" y="+y) })
  val dpad=panel(); dpad.addView(held("▲","DPAD_UP"))
  val dmid=row(); add(dmid,held("◀","DPAD_LEFT")); add(dmid,held("▶","DPAD_RIGHT")); dpad.addView(dmid); dpad.addView(held("▼","DPAD_DOWN"))
  add(controls,dpad)
  val face=panel(); val f1=row(); add(f1,held("Y","GAMEPAD_Y")); add(f1,held("X","GAMEPAD_X"))
  val f2=row(); add(f2,held("B","GAMEPAD_B")); add(f2,held("A","GAMEPAD_A")); face.addView(f1); face.addView(f2); add(controls,face)
  add(controls,Stick(this,"RIGHT_STICK") { n,x,y -> emit(n+" x="+x+" y="+y) })
  gamepad.addView(controls,LinearLayout.LayoutParams(-1,dp(180)))
  val shoulders=row(); listOf("LB","LT","BACK","START","RT","RB").forEach { add(shoulders,held(it,"GAMEPAD_"+it)) }; gamepad.addView(shoulders)
  gamepad.addView(label("Physical Bluetooth/USB controller mapping is not included.",11f,muted))
  root.addView(label("LOCAL INPUT EVENT MONITOR",12f,cyan)); log=label("No input events yet.",11f); root.addView(log)
  setContentView(root); showMode("GAMEPAD")
 }
 private fun showMode(mode:String) {
  keyboard.visibility=if(mode=="KEYBOARD") View.VISIBLE else View.GONE
  mouse.visibility=if(mode=="MOUSE") View.VISIBLE else View.GONE
  gamepad.visibility=if(mode=="GAMEPAD") View.VISIBLE else View.GONE
 }
 private fun emit(value:String) {
  events.addFirst(value); while(events.size>8) events.removeLast()
  runOnUiThread { log.text=events.joinToString("\n")+"\n\nTRANSPORT: NOT CONNECTED — local diagnostics only." }
 }
 private class Trackpad(context:android.content.Context,val callback:(Float,Float,String)->Unit):View(context) {
  private val paint=Paint(Paint.ANTI_ALIAS_FLAG); private var px=0f; private var py=0f
  init { setBackgroundColor(Color.rgb(28,43,58)) }
  override fun onDraw(c:Canvas) {
   super.onDraw(c); paint.color=Color.rgb(85,217,208); paint.style=Paint.Style.STROKE; paint.strokeWidth=3f
   c.drawRoundRect(3f,3f,width-3f,height-3f,16f,16f,paint); paint.style=Paint.Style.FILL; paint.textSize=26f
   c.drawText("TRACKPAD",18f,38f,paint); if(px>0f && py>0f) c.drawCircle(px,py,12f,paint)
  }
  override fun onTouchEvent(e:MotionEvent):Boolean {
   px=e.x.coerceIn(0f,width.toFloat()); py=e.y.coerceIn(0f,height.toFloat())
   val phase=if(e.actionMasked==MotionEvent.ACTION_DOWN) "DOWN" else if(e.actionMasked==MotionEvent.ACTION_UP || e.actionMasked==MotionEvent.ACTION_CANCEL) "UP" else "MOVE"
   callback(px/width.coerceAtLeast(1),py/height.coerceAtLeast(1),phase); invalidate(); return true
  }
 }
 private class Stick(context:android.content.Context,val name:String,val callback:(String,Float,Float)->Unit):View(context) {
  private val paint=Paint(Paint.ANTI_ALIAS_FLAG); private var ax=0f; private var ay=0f
  override fun onDraw(c:Canvas) {
   super.onDraw(c); val radius=min(width,height)*.36f; val cx=width/2f; val cy=height/2f
   paint.color=Color.rgb(65,93,113); c.drawCircle(cx,cy,radius,paint)
   paint.color=Color.rgb(85,217,208); c.drawCircle(cx+ax*radius,cy+ay*radius,radius*.32f,paint)
   paint.textSize=20f; c.drawText(name,cx-radius,22f,paint)
  }
  override fun onTouchEvent(e:MotionEvent):Boolean {
   if(e.actionMasked==MotionEvent.ACTION_UP || e.actionMasked==MotionEvent.ACTION_CANCEL) { ax=0f; ay=0f }
   else { val radius=(min(width,height)*.36f).coerceAtLeast(1f); ax=((e.x-width/2f)/radius).coerceIn(-1f,1f); ay=((e.y-height/2f)/radius).coerceIn(-1f,1f) }
   callback(name,ax,ay); invalidate(); return true
  }
 }
}
