package com.notebythiri.app

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.*
import android.widget.*
import android.content.Context
import android.graphics.PixelFormat
import kotlin.math.max

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var toolbar: View? = null
    private var canvasView: DrawOverlay? = null
    private var drawing = false
    private var color = Color.rgb(236, 45, 133)
    private var brush = 8f
    private var erasing = false
    private val strokes = mutableListOf<Stroke>()
    private val undone = mutableListOf<Stroke>()
    private lateinit var bubbleLp: WindowManager.LayoutParams
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun overlayType() = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    override fun onCreate() {
        super.onCreate()
        startOverlayNotification()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }
    private fun startOverlayNotification() {
        val channelId = "note_by_thiri_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Floating pen", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setSmallIcon(R.drawable.app_icon)
                .setContentTitle("Note by Thiri is active")
                .setContentText("Floating pen is ready. Tap the pink bubble to draw.")
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setSmallIcon(R.drawable.app_icon)
                .setContentTitle("Note by Thiri is active")
                .setContentText("Floating pen is ready.")
                .setOngoing(true)
                .build()
        }
        startForeground(1001, notification)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        listOf(toolbar, canvasView, bubble).forEach { v -> try { if (v != null) wm.removeView(v) } catch (_: Exception) {} }
        toolbar = null; canvasView = null; bubble = null
        super.onDestroy()
    }
    private fun lp(w: Int, h: Int, flags: Int, gravity: Int = Gravity.TOP or Gravity.START) =
        WindowManager.LayoutParams(w, h, overlayType(), flags, PixelFormat.TRANSLUCENT).apply { this.gravity = gravity }

    private fun showBubble() {
        if (bubble != null) return
        val b = TextView(this).apply {
            text = "✎"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(219, 58, 143))
                setStroke(dp(2), Color.WHITE)
            }
            elevation = dp(8).toFloat()
            setOnClickListener { toggleTools() }
        }
        bubbleLp = lp(dp(58), dp(58), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        bubbleLp.x = dp(14); bubbleLp.y = dp(180)
        b.setOnTouchListener(object : View.OnTouchListener {
            var sx=0f; var sy=0f; var ox=0; var oy=0; var moved=false
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when(e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=bubbleLp.x; oy=bubbleLp.y; moved=false; return true }
                    MotionEvent.ACTION_MOVE -> {
                        val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt()
                        if (kotlin.math.abs(dx)+kotlin.math.abs(dy)>8) moved=true
                        bubbleLp.x=ox+dx; bubbleLp.y=oy+dy
                        try { wm.updateViewLayout(b, bubbleLp) } catch (_:Exception) {}
                        return true
                    }
                    MotionEvent.ACTION_UP -> { if (!moved) toggleTools(); return true }
                }
                return false
            }
        })
        bubble = b
        wm.addView(b, bubbleLp)
    }
    private fun toggleTools() {
        if (toolbar != null) { closeTools(); return }
        showCanvas()
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius=dp(18).toFloat()
                setStroke(dp(1), Color.rgb(232, 213, 240))
            }
            elevation=dp(12).toFloat()
        }
        val head = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        val label = TextView(this).apply {
            text="Note by Thiri"; textSize=16f; setTextColor(Color.rgb(83,35,139)); setTypeface(null,1)
        }
        val close = toolButton("✕") { closeTools() }
        head.addView(label, LinearLayout.LayoutParams(0, dp(42), 1f)); head.addView(close)
        panel.addView(head)
        val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        row.addView(toolButton("✎") { erasing=false; drawing=true; showCanvas() })
        row.addView(toolButton("⌫") { erasing=true; drawing=true; showCanvas() })
        row.addView(toolButton("↶") { if(strokes.isNotEmpty()) undone.add(strokes.removeAt(strokes.lastIndex)); canvasView?.invalidate() })
        row.addView(toolButton("↷") { if(undone.isNotEmpty()) strokes.add(undone.removeAt(undone.lastIndex)); canvasView?.invalidate() })
        row.addView(toolButton("Clear") { strokes.clear(); undone.clear(); canvasView?.invalidate() })
        panel.addView(row)
        val colors = intArrayOf(Color.BLACK, Color.WHITE, Color.RED, Color.rgb(255,130,0), Color.YELLOW,
            Color.GREEN, Color.BLUE, Color.MAGENTA, Color.CYAN, Color.rgb(236,45,133))
        val colorRow = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        colors.forEach { c ->
            val swatch = View(this).apply {
                background=GradientDrawable().apply { shape=GradientDrawable.OVAL; setColor(c); setStroke(dp(1), Color.LTGRAY) }
                setOnClickListener { color=c; erasing=false }
            }
            colorRow.addView(swatch, LinearLayout.LayoutParams(dp(27),dp(27)).apply { setMargins(dp(4),dp(8),dp(4),dp(8)) })
        }
        val custom = toolButton("＋") {
            val picker = android.widget.EditText(this).apply { hint="#RRGGBB"; setSingleLine(true) }
            val dialog = android.app.AlertDialog.Builder(this).setTitle("Custom color")
                .setView(picker).setPositiveButton("Apply") { _,_ ->
                    try { color=Color.parseColor(picker.text.toString().trim()) ; erasing=false }
                    catch (_:Exception) { Toast.makeText(this,"Use a color such as #FF33AA",Toast.LENGTH_SHORT).show() }
                }.setNegativeButton("Cancel",null).create()
            dialog.window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            dialog.show()
        }
        colorRow.addView(custom, LinearLayout.LayoutParams(dp(42),dp(42)))
        panel.addView(colorRow)
        val sizeLabel = TextView(this).apply { text="Pen size: ${brush.toInt()} px"; setTextColor(Color.DKGRAY); textSize=13f }
        panel.addView(sizeLabel)
        val seek = SeekBar(this).apply {
            max=40; progress=brush.toInt()-1
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s:SeekBar?, p:Int, u:Boolean) { brush=(p+1).toFloat(); sizeLabel.text="Pen size: ${p+1} px" }
                override fun onStartTrackingTouch(s:SeekBar?) {}
                override fun onStopTrackingTouch(s:SeekBar?) {}
            })
        }
        panel.addView(seek)
        val hint = TextView(this).apply {
            text="Tap ✎ to draw. Tap the pink bubble again to hide tools."
            textSize=11f; setTextColor(Color.GRAY)
        }
        panel.addView(hint)
        val p=lp(dp(292), WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        p.x=dp(12); p.y=dp(90)
        toolbar=panel
        wm.addView(panel,p)
        drawing=true
        canvasView?.visibility=View.VISIBLE
    }
    private fun toolButton(text:String, action:()->Unit): View = TextView(this).apply {
        this.text=text; textSize=18f; gravity=Gravity.CENTER
        setTextColor(Color.rgb(83,35,139))
        background=GradientDrawable().apply { setColor(Color.rgb(249,241,255)); cornerRadius=dp(10).toFloat() }
        setPadding(dp(10),dp(7),dp(10),dp(7))
        setOnClickListener { action() }
        val lp=LinearLayout.LayoutParams(-2,dp(42)); lp.setMargins(dp(3),dp(3),dp(3),dp(3))
        layoutParams=lp
    }
    private fun closeTools() {
        toolbar?.let { try { wm.removeView(it) } catch (_:Exception) {} }
        toolbar=null
        drawing=false
        canvasView?.visibility=View.GONE
    }
    private fun showCanvas() {
        if(canvasView!=null) return
        val v=DrawOverlay(this)
        canvasView=v
        val p=lp(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
        // Drawing layer receives touch only while visible; bubble and toolbar remain separate windows.
        p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        try { wm.addView(v,p); v.visibility=View.GONE } catch (_:Exception) { canvasView=null }
    }
    inner class DrawOverlay(ctx:Context): View(ctx) {
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { style=Paint.Style.STROKE; strokeCap=Paint.Cap.ROUND; strokeJoin=Paint.Join.ROUND }
        private var current: Stroke?=null
        init { setLayerType(View.LAYER_TYPE_SOFTWARE,null) }
        override fun onDraw(c:Canvas) {
            super.onDraw(c)
            strokes.forEach { drawStroke(c,it) }
            current?.let { drawStroke(c,it) }
        }
        private fun drawStroke(c:Canvas,s:Stroke) {
            paint.color=s.color; paint.strokeWidth=s.width
            paint.xfermode=if(s.erase) PorterDuffXfermode(PorterDuff.Mode.CLEAR) else null
            if(s.points.size==1) c.drawPoint(s.points[0].x,s.points[0].y,paint)
            else {
                val path=Path()
                s.points.forEachIndexed { i,pt -> if(i==0) path.moveTo(pt.x,pt.y) else path.lineTo(pt.x,pt.y) }
                c.drawPath(path,paint)
            }
            paint.xfermode=null
        }
        override fun onTouchEvent(e:MotionEvent):Boolean {
            if(!drawing) return false
            when(e.action) {
                MotionEvent.ACTION_DOWN -> { current=Stroke(if(erasing) Color.TRANSPARENT else color, if(erasing) brush*3 else brush, erasing, mutableListOf(PointF(e.x,e.y))); invalidate(); return true }
                MotionEvent.ACTION_MOVE -> { current?.points?.add(PointF(e.x,e.y)); invalidate(); return true }
                MotionEvent.ACTION_UP -> { current?.points?.add(PointF(e.x,e.y)); current?.let { strokes.add(it) }; current=null; undone.clear(); invalidate(); return true }
            }
            return true
        }
    }
    data class Stroke(val color:Int,val width:Float,val erase:Boolean,val points:MutableList<PointF>)
}
