package com.example.removedialog

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private var isWorldReadable = false

    private lateinit var tvLspStatus: TextView
    private lateinit var lvRules: ListView
    private lateinit var tvEmptyHint: TextView

    private val configuredPackages = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvLspStatus = findViewById(R.id.tvLspStatus)
        lvRules = findViewById(R.id.lvRules)
        tvEmptyHint = findViewById(R.id.tvEmptyHint)

        initSharedPrefs()

        findViewById<Button>(R.id.btnAddFromApps).setOnClickListener {
            showInstalledAppsDialog()
        }

        findViewById<Button>(R.id.btnAddManual).setOnClickListener {
            showManualPackageDialog()
        }

        lvRules.setOnItemClickListener { _, _, position, _ ->
            val pkg = configuredPackages.getOrNull(position) ?: return@setOnItemClickListener
            showEditRuleDialog(pkg)
        }

        refreshRulesList()
    }

    override fun onResume() {
        super.onResume()
        initSharedPrefs()
        refreshRulesList()
    }

    @Suppress("DEPRECATION")
    private fun initSharedPrefs() {
        try {
            prefs = getSharedPreferences("module_prefs", Context.MODE_WORLD_READABLE)
            isWorldReadable = true
        } catch (_: SecurityException) {
            prefs = getSharedPreferences("module_prefs", Context.MODE_PRIVATE)
            isWorldReadable = false
        }

        tvLspStatus.text = if (isWorldReadable) {
            "LSPosed 状态：已激活（修改配置后请重启目标应用生效）"
        } else {
            "LSPosed 状态：未激活（请先在 LSPosed 中启用本模块并勾选目标应用）"
        }
    }

    private fun refreshRulesList() {
        configuredPackages.clear()
        val keys = prefs.all.keys
        val pkgs = keys.filter { it.startsWith("keywords_") }
            .map { it.removePrefix("keywords_") }
            .sorted()
        configuredPackages.addAll(pkgs)

        if (configuredPackages.isEmpty()) {
            lvRules.visibility = View.GONE
            tvEmptyHint.visibility = View.VISIBLE
            return
        }

        lvRules.visibility = View.VISIBLE
        tvEmptyHint.visibility = View.GONE

        val displayItems = configuredPackages.map { pkg ->
            val appName = getAppLabel(pkg)
            val enabled = prefs.getBoolean("enabled_$pkg", false)
            val kws = prefs.getString("keywords_$pkg", "") ?: ""
            val kwPreview = kws.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" | ")
            val statusText = if (enabled) "已启用" else "已停用"
            "$appName ($pkg)\n[$statusText] 关键词: $kwPreview"
        }

        lvRules.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayItems)
    }

    private fun getAppLabel(pkg: String): String {
        return try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            "未安装应用"
        }
    }

    private fun showInstalledAppsDialog() {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, 0)
            .map { info ->
                val label = info.loadLabel(pm).toString()
                val pkg = info.activityInfo.packageName
                label to pkg
            }
            .filter { it.second != packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }

        if (apps.isEmpty()) {
            Toast.makeText(this, "未获取到应用列表，请尝试手动输入包名", Toast.LENGTH_SHORT).show()
            return
        }

        val items = apps.map { "${it.first}\n(${it.second})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("选择目标应用")
            .setItems(items) { _, which ->
                showEditRuleDialog(apps[which].second)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showManualPackageDialog() {
        val et = EditText(this).apply {
            hint = "输入包名，例如 com.example.app"
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle("手动输入应用包名")
            .setView(et)
            .setPositiveButton("下一步") { _, _ ->
                val pkg = et.text.toString().trim()
                if (pkg.isNotEmpty()) {
                    showEditRuleDialog(pkg)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showEditRuleDialog(pkg: String) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val cbEnabled = CheckBox(this).apply {
            text = "启用此应用规则"
            isChecked = if (prefs.contains("enabled_$pkg")) {
                prefs.getBoolean("enabled_$pkg", true)
            } else {
                true
            }
        }

        val tvTip = TextView(this).apply {
            text = "移除关键词（每行一个，命中任意一个即移除弹窗）："
            setPadding(0, 16, 0, 8)
        }

        val etKeywords = EditText(this).apply {
            hint = "例如：\n分享给好友\n立即更新"
            minLines = 3
            maxLines = 6
            setText(prefs.getString("keywords_$pkg", ""))
        }

        container.addView(cbEnabled)
        container.addView(tvTip)
        container.addView(etKeywords)

        AlertDialog.Builder(this)
            .setTitle("${getAppLabel(pkg)}\n$pkg")
            .setView(container)
            .setPositiveButton("保存") { _, _ ->
                val raw = etKeywords.text.toString().trim()
                if (raw.isEmpty()) {
                    Toast.makeText(this, "请至少输入一个关键词", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                prefs.edit()
                    .putBoolean("enabled_$pkg", cbEnabled.isChecked)
                    .putString("keywords_$pkg", raw)
                    .apply()
                refreshRulesList()
                Toast.makeText(this, "已保存，请重启目标应用生效", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("删除规则") { _, _ ->
                prefs.edit()
                    .remove("enabled_$pkg")
                    .remove("keywords_$pkg")
                    .apply()
                refreshRulesList()
                Toast.makeText(this, "已删除规则", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
