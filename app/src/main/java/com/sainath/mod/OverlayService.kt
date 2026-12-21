package com.sainath.mod

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: View? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        sendNotif()
        addBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null

    private fun sendNotif() {
        val ch = "sainath"
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(ch, "Sainath Mod",
                NotificationManager.IMPORTANCE_LOW))
        val n: Notification = NotificationCompat.Builder(this, ch)
            .setContentTitle("Sainath Mod chalu hai")
            .setSmallIcon(R.drawable.ic_s)
            .setOngoing(true)
            .build()
        startForeground(1, n)
    }

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private fun addBubble() {
        val v = LayoutInflater.from(this).inflate(R.layout.overlay_bubble, null)
        bubbleParams = params(dp(58), dp(58)).apply { x = dp(16); y = dp(180) }

        var downX = 0f; var downY = 0f
        var startX = 0; var startY = 0
        var moved = false; var t0 = 0L

        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startX = bubbleParams.x; startY = bubbleParams.y
                    moved = false; t0 = System.currentTimeMillis(); true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt()
                    val dy = (e.rawY - downY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    bubbleParams.x = (startX + dx).coerceAtLeast(0)
                    bubbleParams.y = (startY + dy).coerceAtLeast(0)
                    wm.updateViewLayout(v, bubbleParams); true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved && System.currentTimeMillis() - t0 < 400) togglePanel()
                    true
                }
                else -> false
            }
        }

        wm.addView(v, bubbleParams)
        bubble = v
    }

    private fun togglePanel() { if (panel != null) removePanel() else addPanel() }

    private fun addPanel() {
        val W = dp(268)
        val v = LayoutInflater.from(this).inflate(R.layout.overlay_panel, null)
        val p = params(W, WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = (bubbleParams.x + dp(68)).coerceAtMost(
                resources.displayMetrics.widthPixels - W - dp(4))
            y = bubbleParams.y
        }

        v.findViewById<ImageView>(R.id.btnClose).setOnClickListener { removePanel() }

        bindSwitch(v, R.id.swAimbot, ModState.aimbot) { ModState.aimbot = it }
        bindSwitch(v, R.id.swEsp, ModState.esp) { ModState.esp = it }
        bindSwitch(v, R.id.swAimkill, ModState.aimkill) { ModState.aimkill = it }
        bindSwitch(v, R.id.swWallhack, ModState.wallhack) { ModState.wallhack = it }

        bindSeek(v, R.id.barFlyHeight, R.id.valFlyHeight, ModState.flyHeight,
            ModState.MIN_FLY_H, ModState.MAX_FLY_H) { ModState.flyHeight = it }
        bindSeek(v, R.id.barFlySpeed, R.id.valFlySpeed, ModState.flySpeed,
            ModState.MIN_FLY_S, ModState.MAX_FLY_S) { ModState.flySpeed = it }

        wm.addView(v, p)
        panel = v
        ModState.write(this)
    }

    private fun bindSwitch(root: View, id: Int, initial: Boolean, set: (Boolean) -> Unit) {
        root.findViewById<SwitchCompat>(id).apply {
            isChecked = initial
            setOnCheckedChangeListener { _, b -> set(b); ModState.write(this@OverlayService) }
        }
    }

    private fun bindSeek(root: View, barId: Int, labelId: Int, initial: Int,
                        min: Int, max: Int, set: (Int) -> Unit) {
        val label = root.findViewById<TextView>(labelId)
        val bar = root.findViewById<SeekBar>(barId)
        bar.max = max - min
        bar.progress = initial.coerceIn(min, max) - min
        label.text = (bar.progress + min).toString()

        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = progress + min
                label.text = value.toString()
                set(value)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) { ModState.write(this@OverlayService) }
        })
    }

    private fun removePanel() {
        panel?.let { runCatching { wm.removeView(it) } }
        panel = null
        ModState.write(this)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        bubble?.let { runCatching { wm.removeView(it) } }
        bubble = null
        removePanel()
        super.onDestroy()
    }
}
