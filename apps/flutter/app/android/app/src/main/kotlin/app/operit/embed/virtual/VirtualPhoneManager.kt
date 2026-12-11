package app.operit.embed.virtual

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

/**
 * Operit2 内置“虚拟后台手机”桥接层。
 *
 * 设计目标：
 * - 在虚拟引擎里启动/运行应用（后台运行、读写隔离），不影响前台真实应用。
 * - 通过前台查看器 Activity / 悬浮窗入口查看和控制。
 *
 * 当前实现：BlackBox 反射桥接（避免未引入依赖时编译卡死）。
 * 接入方式：在 app 模块引入 BlackBox Bcore AAR/源码后，本类可直接调用。
 *
 * 注意：BlackBox 的 license 在 GitHub API 未显示明确 SPDX，正式嵌入前必须核实 LICENSE。
 */
object VirtualPhoneManager {
    private const val TAG = "VirtualPhoneManager"
    @Volatile private var inited = false

    fun init(context: Context) {
        if (inited) return
        runCatching {
            val clazz = Class.forName("top.niunaijun.blackbox.BlackBoxCore")
            val get = clazz.getMethod("get")
            val core = get.invoke(null)
            // BlackBoxCore.get().doCreate()
            clazz.getMethod("doCreate").invoke(core)
            // 可选：设置宿主包名等配置，按实际 BlackBox 版本调整
            inited = true
            Log.i(TAG, "BlackBox initialized")
        }.onFailure {
            Log.w(TAG, "BlackBox not available, running in stub mode: ${it.message}")
        }
    }

    fun isReady(): Boolean = inited

    /**
     * 在虚拟空间后台启动应用。
     * @param packageName 目标应用包名（需已安装到虚拟空间）
     */
    fun launchInBackground(context: Context, packageName: String, userId: Int = 0): Boolean {
        init(context)
        return runCatching {
            val clazz = Class.forName("top.niunaijun.blackbox.BlackBoxCore")
            val core = clazz.getMethod("get").invoke(null)
            val launch = clazz.methods.firstOrNull { it.name == "launchApk" && it.parameterTypes.size >= 2 }
                ?: error("launchApk not found")
            launch.invoke(core, packageName, userId)
            true
        }.onFailure {
            Log.e(TAG, "launchInBackground failed: $packageName", it)
            Toast.makeText(context, "虚拟启动失败：${it.message}", Toast.LENGTH_SHORT).show()
        }.getOrDefault(false)
    }

    /**
     * 安装 APK 到虚拟空间（文件路径由宿主提供）。
     */
    fun installApk(context: Context, apkPath: String, userId: Int = 0): Boolean {
        init(context)
        return runCatching {
            val clazz = Class.forName("top.niunaijun.blackbox.BlackBoxCore")
            val core = clazz.getMethod("get").invoke(null)
            val file = java.io.File(apkPath)
            val m = clazz.methods.firstOrNull { it.name == "installPackageAsUser" }
                ?: error("installPackageAsUser not found")
            m.invoke(core, file, userId)
            true
        }.onFailure {
            Log.e(TAG, "installApk failed: $apkPath", it)
            Toast.makeText(context, "虚拟安装失败：${it.message}", Toast.LENGTH_SHORT).show()
        }.getOrDefault(false)
    }

    /**
     * 打开前台查看器（用于“前台可查看”虚拟后台手机状态/入口）。
     */
    fun openViewer(context: Context) {
        init(context)
        val intent = Intent(context, VirtualPhoneViewerActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure {
                Log.e(TAG, "openViewer failed", it)
                Toast.makeText(context, "查看器未注册：${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    fun statusText(): String = if (inited) "虚拟引擎：已初始化(BlackBox)" else "虚拟引擎：未接入(需嵌入Bcore)"
}
