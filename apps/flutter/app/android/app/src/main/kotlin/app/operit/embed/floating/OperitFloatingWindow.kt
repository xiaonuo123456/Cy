package app.operit.embed.floating

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Operit2 内置悬浮窗控制器。
 * 用途：给 Operit2 增加全局悬浮入口，可展开小面板（虚拟后台手机入口/状态）。
 * 权限：SYSTEM_ALERT_WINDOW（Settings.ACTION_MANAGE_OVERLAY_PERMISSION）。
 */
object OperitFloatingWindow {
    private var windowManager: WindowManager? = null
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var expanded = false

    fun hasPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun requestPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show(context: Context) {
        if (!hasPermission(context)) {
            requestPermission(context)
            Toast.makeText(context, "先给 Operit2 悬浮窗权限", Toast.LENGTH_SHORT).show()
            return
        }
        if (bubbleView != null) return

        val appCtx = context.applicationContext
        val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val bubble = makeBubble(appCtx)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 300
        }

        var downX = 0
        var downY = 0
        var rawX = 0f
        var rawY = 0f
        var moved = false
        bubble.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = params.x; downY = params.y
                    rawX = e.rawX; rawY = e.rawY; moved = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - rawX).toInt()
                    val dy = (e.rawY - rawY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = downX + dx
                    params.y = downY + dy
                    wm.updateViewLayout(bubble, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel(appCtx)
                    true
                }
                else -> false
            }
        }

        wm.addView(bubble, params)
        bubbleView = bubble
    }

    fun hide(context: Context) {
        val wm = windowManager ?: (context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
        panelView?.let { runCatching { wm.removeView(it) } }
        bubbleView?.let { runCatching { wm.removeView(it) } }
        panelView = null
        bubbleView = null
        expanded = false
    }

    private fun togglePanel(context: Context) {
        if (expanded) hidePanel(context) else showPanel(context)
    }

    private fun showPanel(context: Context) {
        val wm = windowManager ?: return
        if (panelView != null) return
        val panel = makePanel(context)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 120
            y = 320
        }
        wm.addView(panel, params)
        panelView = panel
        expanded = true
    }

    private fun hidePanel(context: Context) {
        val wm = windowManager ?: return
        panelView?.let { runCatching { wm.removeView(it) } }
        panelView = null
        expanded = false
    }

    private fun makeBubble(context: Context): View {
        val tv = TextView(context).apply {
            text = "零"
            textSize = 18f
            setPadding(36, 28, 36, 28)
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF5856D6.toInt())
        }
        return FrameLayout(context).apply {
            addView(tv)
            elevation = 12f
        }
    }

    private fun makePanel(context: Context): View {
        fun btn(label: String, onClick: () -> Unit): TextView = TextView(context).apply {
            text = label
            textSize = 14f
            setPadding(28, 22, 28, 22)
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF2C2C2E.toInt())
            setOnClickListener { onClick() }
        }
        val title = TextView(context).apply {
            text = "Operit2 悬浮面板"
            textSize = 15f
            setPadding(24, 20, 24, 12)
            setTextColor(0xFFFFFFFF.toInt())
        }
        val status = TextView(context).apply {
            text = "虚拟后台手机：未启动"
            textSize = 12f
            setPadding(24, 0, 24, 16)
            setTextColor(0xFFCCCCCC.toInt())
            tag = "status"
        }
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(btn("打开虚拟后台手机") {
                app.operit.embed.virtual.VirtualPhoneManager.openViewer(context)
            })
            addView(btn("后台启动示例应用") {
                app.operit.embed.virtual.VirtualPhoneManager.launchInBackground(context, "com.android.settings")
                Toast.makeText(context, "已请求后台启动(需BlackBox内已安装)", Toast.LENGTH_SHORT).show()
            })
            addView(btn("隐藏悬浮窗") { hide(context) })
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xEE1C1C1E.toInt())
            setPadding(16, 16, 16, 16)
            elevation = 16f
            addView(title)
            addView(status)
            addView(actions)
        }
    }

    private fun overlayType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
    }
}
