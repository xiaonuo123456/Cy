package app.operit.embed.virtual

import android.app.Activity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

/**
 * Flutter MethodChannel 桥接：把悬浮窗/虚拟后台手机能力暴露给 Operit2 Flutter 层。
 * Channel: operit/embed
 */
object VirtualPhoneBridge : MethodChannel.MethodCallHandler {
    private const val CHANNEL = "operit/embed"
    private var activity: Activity? = null

    fun bind(activity: Activity, engine: FlutterEngine) {
        this.activity = activity
        MethodChannel(engine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler(this)
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        val a = activity
        if (a == null) {
            result.error("NO_ACTIVITY", "Activity not bound", null)
            return
        }
        when (call.method) {
            "hasOverlayPermission" -> result.success(app.operit.embed.floating.OperitFloatingWindow.hasPermission(a))
            "requestOverlayPermission" -> {
                app.operit.embed.floating.OperitFloatingWindow.requestPermission(a)
                result.success(true)
            }
            "showFloatingWindow" -> {
                a.runOnUiThread { app.operit.embed.floating.OperitFloatingWindow.show(a) }
                result.success(true)
            }
            "hideFloatingWindow" -> {
                a.runOnUiThread { app.operit.embed.floating.OperitFloatingWindow.hide(a) }
                result.success(true)
            }
            "initVirtualPhone" -> {
                VirtualPhoneManager.init(a)
                result.success(VirtualPhoneManager.isReady())
            }
            "virtualPhoneStatus" -> result.success(VirtualPhoneManager.statusText())
            "launchVirtualApp" -> {
                val pkg = call.argument<String>("packageName") ?: ""
                val userId = call.argument<Int>("userId") ?: 0
                val ok = VirtualPhoneManager.launchInBackground(a, pkg, userId)
                result.success(ok)
            }
            "installVirtualApk" -> {
                val path = call.argument<String>("apkPath") ?: ""
                val userId = call.argument<Int>("userId") ?: 0
                val ok = VirtualPhoneManager.installApk(a, path, userId)
                result.success(ok)
            }
            "openVirtualViewer" -> {
                VirtualPhoneManager.openViewer(a)
                result.success(true)
            }
            else -> result.notImplemented()
        }
    }
}
