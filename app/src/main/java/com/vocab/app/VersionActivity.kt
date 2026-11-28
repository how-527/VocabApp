
package com.vocab.app

import android.Manifest
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class VersionActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var latestText: TextView
    private lateinit var downloadButton: Button
    private lateinit var installButton: Button
    private lateinit var autoCheckSwitch: SwitchCompat

    private val notificationPermissionCode = 2001

    private var latestRelease: UpdateManager.ReleaseInfo? = null
    private var receiverRegistered = false

    private var pageBackgroundColor: Int = 0
    private var primaryTextColor: Int = 0
    private var secondaryTextColor: Int = 0

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // 讀取目前 App 主題的顏色
    private fun resolveThemeColor(
        attribute: Int,
        fallback: Int
    ): Int {
        val typedValue = TypedValue()

        theme.resolveAttribute(
            attribute,
            typedValue,
            true
        )

        return if (typedValue.resourceId != 0) {
            try {
                val colorStateList =
                    androidx.core.content.res.ResourcesCompat
                        .getColorStateList(
                            resources,
                            typedValue.resourceId,
                            theme
                        )

                colorStateList?.defaultColor ?: fallback
            } catch (_: Exception) {
                fallback
            }
        } else {
            typedValue.data
        }
    }

    private fun loadThemeColors() {
        pageBackgroundColor = resolveThemeColor(
            android.R.attr.colorBackground,
            0xFF000000.toInt()
        )

        primaryTextColor = resolveThemeColor(
            android.R.attr.textColorPrimary,
            0xFFFFFFFF.toInt()
        )

        secondaryTextColor = resolveThemeColor(
            android.R.attr.textColorSecondary,
            0xFF999999.toInt()
        )
    }

    private val downloadReceiver = object : BroadcastReceiver() {

        override fun onReceive(
            context: Context?,
            intent: Intent?
        ) {
            if (
                intent?.action !=
                DownloadManager.ACTION_DOWNLOAD_COMPLETE
            ) {
                return
            }

            val id = intent.getLongExtra(
                DownloadManager.EXTRA_DOWNLOAD_ID,
                -1L
            )

            UpdateManager.handleDownloadComplete(
                this@VersionActivity,
                id
            )

            refreshPendingState()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadThemeColors()
        createLayout()

        registerDownloadReceiver()
        refreshPendingState()
        requestNotificationPermission()
    }

    private fun createLayout() {

        val scrollView = ScrollView(this).apply {
            setFillViewport(true)
            setBackgroundColor(pageBackgroundColor)
            isVerticalScrollBarEnabled = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                dp(24),
                dp(40),
                dp(24),
                dp(40)
            )
            setBackgroundColor(pageBackgroundColor)
        }

        // App 圖示
        val icon = ImageView(this).apply {
            setImageDrawable(
                packageManager.getApplicationIcon(packageName)
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        root.addView(
            icon,
            LinearLayout.LayoutParams(
                dp(112),
                dp(112)
            ).apply {
                gravity = Gravity.CENTER
            }
        )

        // 目前版本
        val currentVersion = TextView(this).apply {
            text = "VocabApp-v${BuildConfig.VERSION_NAME}"
            textSize = 27f
            setTextColor(primaryTextColor)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(
                0,
                dp(22),
                0,
                dp(8)
            )
        }

        root.addView(currentVersion)

        val subtitle = TextView(this).apply {
            text = "應用程式版本"
            textSize = 14f
            setTextColor(secondaryTextColor)
            gravity = Gravity.CENTER
        }

        root.addView(subtitle)

        addSpace(root, 40)

        // 更新區域
        addSectionTitle(root, "更新")

        val checkButton = Button(this).apply {
            text = "檢查更新"
            setOnClickListener {
                checkUpdate()
            }
        }

        root.addView(
            checkButton,
            matchWidth()
        )

        statusText = TextView(this).apply {
            text = "尚未檢查更新"
            textSize = 14f
            setTextColor(secondaryTextColor)
            gravity = Gravity.CENTER
            setPadding(
                0,
                dp(16),
                0,
                dp(16)
            )
        }

        root.addView(statusText)

        // 新版本資訊
        latestText = TextView(this).apply {
            textSize = 22f
            setTextColor(primaryTextColor)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(
                0,
                dp(16),
                0,
                dp(20)
            )
        }

        root.addView(latestText)

        // 下載按鈕
        downloadButton = Button(this).apply {
            text = "下載更新"
            visibility = View.GONE

            setOnClickListener {
                downloadLatest()
            }
        }

        root.addView(
            downloadButton,
            matchWidth()
        )

        addSpace(root, 32)

        // 自動檢查更新設定
        addSectionTitle(root, "更新設定")

        val autoCheckContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(4),
                dp(8),
                dp(4),
                dp(8)
            )
        }

        val autoCheckRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val autoCheckTitle = TextView(this).apply {
            text = "自動檢查更新"
            textSize = 16f
            setTextColor(primaryTextColor)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        autoCheckSwitch = SwitchCompat(this).apply {
            isChecked =
                UpdateManager.isAutoCheckEnabled(this@VersionActivity)

            contentDescription = "自動檢查更新"

            setOnCheckedChangeListener { _, isChecked ->
                UpdateManager.setAutoCheckEnabled(
                    this@VersionActivity,
                    isChecked
                )

                Toast.makeText(
                    this@VersionActivity,
                    if (isChecked) {
                        "已開啟自動檢查更新"
                    } else {
                        "已關閉自動檢查更新"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        autoCheckRow.addView(autoCheckTitle)
        autoCheckRow.addView(autoCheckSwitch)

        autoCheckContainer.addView(autoCheckRow)

        val autoCheckDescription = TextView(this).apply {
            text = "開啟後，VocabApp 會定期檢查 GitHub 是否有新版本，最多每 24 小時檢查一次。"
            textSize = 13f
            setTextColor(secondaryTextColor)
            setPadding(
                0,
                dp(8),
                0,
                0
            )
            setLineSpacing(
                dp(4).toFloat(),
                1f
            )
        }

        autoCheckContainer.addView(autoCheckDescription)
        root.addView(
            autoCheckContainer,
            matchWidth()
        )

        addSpace(root, 32)

        // 下載與安裝
        addSectionTitle(root, "下載與安裝")

        val description = TextView(this).apply {
            text = "下載完成後不會自動安裝，請手動確認。"
            textSize = 14f
            setTextColor(secondaryTextColor)
            gravity = Gravity.CENTER
        }

        root.addView(description)

        installButton = Button(this).apply {
            text = "確認安裝"
            visibility = View.GONE

            setOnClickListener {
                installUpdate()
            }
        }

        root.addView(
            installButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        )

        addSpace(root, 40)

        // 更新方式說明
        addSectionTitle(root, "更新方式")

        val updateDescription = TextView(this).apply {
            text = "VocabApp 會從 GitHub 檢查是否有新版本。下載完成後，更新檔案會暫存在裝置中，並通知你手動確認安裝。"
            textSize = 14f
            setTextColor(secondaryTextColor)
            gravity = Gravity.START
            setLineSpacing(
                dp(5).toFloat(),
                1f
            )
        }

        root.addView(updateDescription)

        scrollView.addView(root)
        setContentView(scrollView)
    }

    private fun matchWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun addSpace(
        root: LinearLayout,
        height: Int
    ) {
        root.addView(
            View(this),
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }

    private fun addSectionTitle(
        root: LinearLayout,
        title: String
    ) {
        val text = TextView(this).apply {
            this.text = title
            textSize = 18f
            setTextColor(primaryTextColor)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.START
            setPadding(
                0,
                0,
                0,
                dp(14)
            )
        }

        root.addView(text)
    }

    // ==============================
    // 下載完成廣播
    // ==============================

    private fun registerDownloadReceiver() {

        val filter = IntentFilter(
            DownloadManager.ACTION_DOWNLOAD_COMPLETE
        )

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                downloadReceiver,
                filter,
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(
                downloadReceiver,
                filter
            )
        }

        receiverRegistered = true
    }

    // ==============================
    // 通知權限
    // ==============================

    private fun requestNotificationPermission() {

        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.POST_NOTIFICATIONS
                ),
                notificationPermissionCode
            )
        }
    }

    // ==============================
    // 檢查更新
    // ==============================

    private fun checkUpdate() {

        statusText.text = "正在檢查更新……"

        latestText.visibility = View.GONE
        downloadButton.visibility = View.GONE

        UpdateManager.checkForUpdate(this) { release, error ->

            runOnUiThread {

                if (release == null) {
                    statusText.text =
                        "檢查失敗：${error ?: "未知錯誤"}"
                    return@runOnUiThread
                }

                val current = BuildConfig.VERSION_NAME

                if (
                    UpdateManager.isNewerVersion(
                        release.version,
                        current
                    )
                ) {

                    latestRelease = release

                    latestText.text =
                        "發現新版本\nVocabApp-v${release.version}"

                    latestText.visibility = View.VISIBLE
                    downloadButton.visibility = View.VISIBLE
                    downloadButton.isEnabled = true

                    statusText.text = "有可用更新"

                } else {

                    latestRelease = null

                    statusText.text = "目前已是最新版本"
                }
            }
        }
    }

    // ==============================
    // 下載更新
    // ==============================

    private fun downloadLatest() {

        val release = latestRelease ?: return

        try {

            UpdateManager.downloadUpdate(
                this,
                release
            )

            statusText.text =
                "已開始下載，完成後會通知你"

            downloadButton.isEnabled = false

        } catch (e: Exception) {

            statusText.text =
                "無法開始下載：${e.message}"

            downloadButton.isEnabled = true
        }
    }

    // ==============================
    // 更新下載狀態
    // ==============================

    private fun refreshPendingState() {

        val version = UpdateManager.getPendingVersion(this)
        val file = UpdateManager.getPendingFile(this)

        if (
            version != null &&
            file != null &&
            file.exists()
        ) {

            installButton.visibility = View.VISIBLE

            statusText.text =
                "VocabApp-v$version 已下載，等待確認安裝"

        } else {

            installButton.visibility = View.GONE
        }
    }

    // ==============================
    // 安裝更新
    // ==============================

    private fun installUpdate() {

        val file = UpdateManager.getPendingFile(this)

        if (file == null || !file.exists()) {

            Toast.makeText(
                this,
                "找不到更新檔案，請重新下載",
                Toast.LENGTH_SHORT
            ).show()

            refreshPendingState()
            return
        }

        // Android 8.0 以上需要允許未知來源安裝
        if (
            Build.VERSION.SDK_INT >= 26 &&
            !packageManager.canRequestPackageInstalls()
        ) {

            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:$packageName")
            )

            startActivity(intent)

            Toast.makeText(
                this,
                "請允許 VocabApp 安裝未知來源應用，返回後再按確認安裝",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        try {

            if (!UpdateManager.installPending(this)) {

                Toast.makeText(
                    this,
                    "無法開啟安裝程序",
                    Toast.LENGTH_SHORT
                ).show()
            }

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "安裝失敗：${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ==============================
    // Activity 生命週期
    // ==============================

    override fun onResume() {
        super.onResume()

        refreshPendingState()

        // 返回頁面時同步開關狀態
        if (::autoCheckSwitch.isInitialized) {
            autoCheckSwitch.isChecked =
                UpdateManager.isAutoCheckEnabled(this)
        }
    }

    override fun onDestroy() {

        if (receiverRegistered) {
            try {
                unregisterReceiver(downloadReceiver)
            } catch (_: Exception) {
            }

            receiverRegistered = false
        }

        super.onDestroy()
    }
}
