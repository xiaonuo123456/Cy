package app.operit.embed.virtual

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * 前台查看器：用于查看/控制虚拟后台手机。
 * 说明：真正的“虚拟屏幕渲染”依赖 BlackBox/虚拟显示层的进一步接入；
 * 这里先提供可用的控制台入口（初始化、安装、后台启动、状态）。
 */
class VirtualPhoneViewerActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var pkgInput: EditText
    private lateinit var apkInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        fun label(text: String) = TextView(this).apply {
            this.text = text
            textSize = 14f
            setPadding(0, 16, 0, 8)
        }
        fun btn(text: String, onClick: () -> Unit) = Button(this).apply {
            this.text = text
            setOnClickListener { onClick() }
        }

        val title = TextView(this).apply {
            text = "Operit2 虚拟后台手机"
            textSize = 22f
            setPadding(0, 0, 0, 16)
        }
        status = TextView(this).apply {
            text = VirtualPhoneManager.statusText()
            textSize = 13f
        }
        pkgInput = EditText(this).apply { hint = "包名，如 com.android.settings" }
        apkInput = EditText(this).apply { hint = "APK 路径(宿主可见路径)" }

        root.addView(title)
        root.addView(status)
        root.addView(label("目标包名"))
        root.addView(pkgInput)
        root.addView(btn("初始化虚拟引擎") {
            VirtualPhoneManager.init(this)
            refresh()
        })
        root.addView(btn("后台启动该应用") {
            val pkg = pkgInput.text.toString().trim()
            if (pkg.isEmpty()) { toast("先填包名"); return@btn }
            val ok = VirtualPhoneManager.launchInBackground(this, pkg)
            toast(if (ok) "已请求启动：$pkg" else "启动失败，看日志")
            refresh()
        })
        root.addView(label("APK 路径"))
        root.addView(apkInput)
        root.addView(btn("安装 APK 到虚拟空间") {
            val path = apkInput.text.toString().trim()
            if (path.isEmpty()) { toast("先填 APK 路径"); return@btn }
            val ok = VirtualPhoneManager.installApk(this, path)
            toast(if (ok) "安装请求已发出" else "安装失败，看日志")
            refresh()
        })
        root.addView(btn("刷新状态") { refresh() })
        root.addView(TextView(this).apply {
            text = "\n说明：后台运行由虚拟引擎负责；前台查看需要后续接入虚拟屏幕渲染(BlackBox/VirtualDisplay)。当前先打通入口与控制链。"
            textSize = 12f
        })

        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        VirtualPhoneManager.init(this)
        refresh()
    }

    private fun refresh() { status.text = VirtualPhoneManager.statusText() }
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
