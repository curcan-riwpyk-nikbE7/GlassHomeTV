package com.glasshome.tv

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppItem(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : AppCompatActivity() {

    private lateinit var ivWallpaper: ImageView
    private lateinit var tvDate: TextView
    private lateinit var tvFocusedApp: TextView
    private lateinit var rvDock: RecyclerView
    private lateinit var rvAllApps: RecyclerView
    private lateinit var rvControl: RecyclerView
    private lateinit var layoutAllApps: LinearLayout
    private lateinit var layoutControl: LinearLayout
    private lateinit var layoutSettings: LinearLayout
    private lateinit var allAppsList: List<AppItem>
    private var wallpaperIndex = 0

    private val wallpaperPaths = listOf(
        "/sdcard/Download/tv_wallpaper_4k_clean.png",
        "/sdcard/Download/tv_wallpaper_4k_1.png",
        "/sdcard/Download/tv_wallpaper_4k_2.png",
        "/sdcard/Download/wallpaper.png"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ivWallpaper = findViewById(R.id.ivWallpaper)
        tvDate = findViewById(R.id.tvDate)
        tvFocusedApp = findViewById(R.id.tvFocusedApp)
        rvDock = findViewById(R.id.rvDock)
        rvAllApps = findViewById(R.id.rvAllApps)
        rvControl = findViewById(R.id.rvControl)
        layoutAllApps = findViewById(R.id.layoutAllApps)
        layoutControl = findViewById(R.id.layoutControl)
        layoutSettings = findViewById(R.id.layoutSettings)

        val tvSettingsTitle = findViewById<TextView>(R.id.tvSettingsTitle)
        val btn1 = findViewById<TextView>(R.id.btnSettingAction1)
        val btn2 = findViewById<TextView>(R.id.btnSettingAction2)
        val tvClock = findViewById<TextView>(R.id.tvClock)
        val widgetCal = findViewById<View>(R.id.widgetCalendar)
        val widgetRight = findViewById<View>(R.id.widgetRight)
        var settingsTab = "wallpaper"

        fun selectTab(tab: String, title: String, b1: String, b2: String) {
            settingsTab = tab
            tvSettingsTitle.text = title
            btn1.text = b1
            btn2.text = b2
        }

        findViewById<View>(R.id.tabApps).setOnClickListener {
            selectTab("apps", "Приложения", "Открыть список всех приложений", "Сбросить док-бар по умолчанию")
        }
        findViewById<View>(R.id.tabClock).setOnClickListener {
            selectTab("clock", "Часы и виджеты", "Размер часов (Крупный / Средний)", "Показать / скрыть виджеты")
        }
        findViewById<View>(R.id.tabWallpaper).setOnClickListener {
            selectTab("wallpaper", "Обои", "Переключить обои из Download", "Затемнение фона (вкл / выкл)")
        }
        findViewById<View>(R.id.tabAbout).setOnClickListener {
            selectTab("about", "О приложении (Glass Home Free 1.0)", "Очистить ОЗУ устройства", "Открыть системные настройки ТВ")
        }

        btn1.setOnClickListener {
            when (settingsTab) {
                "apps" -> {
                    layoutSettings.visibility = View.GONE
                    layoutAllApps.visibility = View.VISIBLE
                }
                "clock" -> {
                    val big = tvClock.textSize > 150f
                    tvClock.textSize = if (big) 72f else 112f
                }
                "wallpaper" -> cycleWallpaper()
                "about" -> cleanMemory()
            }
        }
        btn2.setOnClickListener {
            when (settingsTab) {
                "apps" -> {
                    getSharedPreferences("glass_home_prefs", Context.MODE_PRIVATE).edit().remove("pinned_apps").apply()
                    refreshDock()
                    Toast.makeText(this, "Док-бар сброшен", Toast.LENGTH_SHORT).show()
                }
                "clock" -> {
                    val vis = if (widgetCal.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    widgetCal.visibility = vis
                    widgetRight.visibility = vis
                }
                "wallpaper" -> {
                    ivWallpaper.alpha = if (ivWallpaper.alpha > 0.6f) 0.4f else 1.0f
                }
                "about" -> startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        val fmt = SimpleDateFormat("EEEE, d MMMM", Locale("ru"))
        val dateStr = fmt.format(Date()).replaceFirstChar { it.uppercase() }
        tvDate.text = dateStr

        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        findViewById<TextView>(R.id.tvGreeting).text = when (hour) {
            in 5..11 -> "Доброе утро"
            in 12..17 -> "Добрый день"
            in 18..22 -> "Добрый вечер"
            else -> "Доброй ночи"
        }

        Thread {
            try {
                val url = java.net.URL("https://wttr.in/Moscow?format=%t+%C&lang=ru")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                val text = conn.inputStream.bufferedReader().readText().trim()
                runOnUiThread {
                    findViewById<TextView>(R.id.tvWeather).text = text
                    tvDate.text = "$dateStr · $text"
                }
            } catch (_: Exception) { }
        }.start()

        findViewById<TextView>(R.id.tvWidgetDate).text =
            SimpleDateFormat("d MMMM", Locale("ru")).format(Date())
        findViewById<TextView>(R.id.tvWidgetDay).text =
            SimpleDateFormat("EEEE", Locale("ru")).format(Date()).replaceFirstChar { it.uppercase() }

        rvDock.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvAllApps.layoutManager = GridLayoutManager(this, 5)
        rvControl.layoutManager = GridLayoutManager(this, 2)

        findViewById<View>(R.id.btnAllApps).setOnClickListener {
            layoutControl.visibility = View.GONE
            layoutAllApps.visibility = if (layoutAllApps.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        findViewById<View>(R.id.btnControl).setOnClickListener {
            layoutAllApps.visibility = View.GONE
            refreshControlCenter()
            layoutControl.visibility = if (layoutControl.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        loadApps()
        loadWallpaper()
        refreshControlCenter()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            layoutSettings.visibility == View.VISIBLE -> layoutSettings.visibility = View.GONE
            layoutAllApps.visibility == View.VISIBLE -> layoutAllApps.visibility = View.GONE
            layoutControl.visibility == View.VISIBLE -> layoutControl.visibility = View.GONE
            else -> super.onBackPressed()
        }
    }

    private fun decodeSampledWallpaper(path: String): android.graphics.Bitmap? {
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun loadWallpaper() {
        for (i in wallpaperPaths.indices) {
            val file = File(wallpaperPaths[i])
            if (file.exists()) {
                wallpaperIndex = i
                ivWallpaper.setImageBitmap(decodeSampledWallpaper(file.absolutePath))
                return
            }
        }
    }

    private fun cycleWallpaper() {
        val existing = wallpaperPaths.filter { File(it).exists() }
        if (existing.isEmpty()) {
            Toast.makeText(this, "Обои в /sdcard/Download не найдены", Toast.LENGTH_SHORT).show()
            return
        }
        wallpaperIndex = (wallpaperIndex + 1) % existing.size
        ivWallpaper.setImageBitmap(decodeSampledWallpaper(existing[wallpaperIndex]))
    }

    private fun refreshControlCenter() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val usedPct = (((mi.totalMem - mi.availMem).toDouble() / mi.totalMem.toDouble()) * 100).toInt()

        val audio = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val vol = audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
        val maxVol = audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val volPct = (vol * 100) / maxVol

        val tiles = listOf(
            ControlTile("📶", "Wi-Fi", "Подключено") { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) },
            ControlTile("ᛒ", "Bluetooth", "Настройки") { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
            ControlTile("▦", "Память", "Занято $usedPct%") { cleanMemory() },
            ControlTile("☾", "Затемнение", "Фон") {
                ivWallpaper.alpha = if (ivWallpaper.alpha > 0.6f) 0.4f else 1.0f
            },
            ControlTile("🔊", "Звук", "$volPct% громкость") { startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) },
            ControlTile("🖼", "Обои", "Сменить фон") { cycleWallpaper() },
            ControlTile("⌂", "Главный экран", "Настройки лаунчера") {
                layoutControl.visibility = View.GONE
                layoutSettings.visibility = View.VISIBLE
            },
            ControlTile("⚙", "Настройки ТВ", "Системные") { startActivity(Intent(Settings.ACTION_SETTINGS)) },
            ControlTile("📺", "Входы ТВ", "HDMI / AV") {
                Toast.makeText(this, "Используйте кнопку Source на пульте", Toast.LENGTH_SHORT).show()
            },
            ControlTile("📡", "ТВ-каналы", "Прямой эфир") {
                val tvIntent = packageManager.getLeanbackLaunchIntentForPackage("com.yandex.tv.live")
                if (tvIntent != null) startActivity(tvIntent)
                else Toast.makeText(this, "ТВ-каналы не найдены", Toast.LENGTH_SHORT).show()
            }
        )
        rvControl.adapter = ControlAdapter(tiles)
    }

    private fun cleanMemory() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        for (app in packageManager.getInstalledApplications(0)) {
            if (app.packageName != packageName) {
                am.killBackgroundProcesses(app.packageName)
            }
        }
        System.gc()
        refreshControlCenter()
        Toast.makeText(this, "Память очищена", Toast.LENGTH_SHORT).show()
    }

    private fun launchApp(app: AppItem) {
        val pm = packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: pm.getLaunchIntentForPackage(app.packageName)
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "Не удалось открыть ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadApps() {
        val pm = packageManager
        val leanback = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0
        )
        val mobile = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )

        val seen = HashSet<String>()
        val list = ArrayList<AppItem>()

        fun addFrom(infos: List<ResolveInfo>) {
            for (ri in infos) {
                val pkg = ri.activityInfo.packageName
                if (pkg == packageName || seen.contains(pkg)) continue
                seen.add(pkg)
                list.add(AppItem(ri.loadLabel(pm).toString(), pkg, ri.loadIcon(pm)))
            }
        }

        addFrom(leanback)
        addFrom(mobile)
        list.sortBy { it.label.lowercase() }
        allAppsList = list

        refreshDock()

        rvAllApps.adapter = AppsAdapter(list,
            onClick = { launchApp(it) },
            onLongClick = { togglePinApp(it) }
        )
    }

    private fun getPinnedPackages(): MutableSet<String> {
        val prefs = getSharedPreferences("glass_home_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getStringSet("pinned_apps", null)
        if (saved != null) return saved.toMutableSet()
        return allAppsList.take(6).map { it.packageName }.toMutableSet()
    }

    private fun togglePinApp(app: AppItem) {
        val pinned = getPinnedPackages()
        if (pinned.contains(app.packageName)) {
            pinned.remove(app.packageName)
            Toast.makeText(this, "${app.label} убран из док-бара", Toast.LENGTH_SHORT).show()
        } else {
            pinned.add(app.packageName)
            Toast.makeText(this, "${app.label} добавлен в док-бар", Toast.LENGTH_SHORT).show()
        }
        getSharedPreferences("glass_home_prefs", Context.MODE_PRIVATE)
            .edit().putStringSet("pinned_apps", pinned).apply()
        refreshDock()
    }

    private fun refreshDock() {
        val pinned = getPinnedPackages()
        val dockList = allAppsList.filter { pinned.contains(it.packageName) }.ifEmpty { allAppsList.take(6) }
        rvDock.adapter = DockAdapter(dockList,
            onFocus = { tvFocusedApp.text = it.label },
            onClick = { launchApp(it) }
        )
    }
}

class DockAdapter(
    private val items: List<AppItem>,
    private val onFocus: (AppItem) -> Unit,
    private val onClick: (AppItem) -> Unit
) : RecyclerView.Adapter<DockAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_dock_app, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.ivIcon.setImageDrawable(item.icon)
        holder.itemView.setOnFocusChangeListener { v, hasFocus ->
            val scale = if (hasFocus) 1.12f else 1.0f
            v.animate().scaleX(scale).scaleY(scale).setDuration(120).start()
            if (hasFocus) onFocus(item)
        }
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size
}

class AppsAdapter(
    private val items: List<AppItem>,
    private val onClick: (AppItem) -> Unit,
    private val onLongClick: (AppItem) -> Unit
) : RecyclerView.Adapter<AppsAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivIcon)
        val tvName: TextView = view.findViewById(R.id.tvName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app_card, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.ivIcon.setImageDrawable(item.icon)
        holder.tvName.text = item.label
        holder.itemView.setOnFocusChangeListener { v, hasFocus ->
            val scale = if (hasFocus) 1.10f else 1.0f
            v.animate().scaleX(scale).scaleY(scale).setDuration(120).start()
        }
        holder.itemView.setOnClickListener { onClick(item) }
        holder.itemView.setOnLongClickListener {
            onLongClick(item)
            true
        }
    }

    override fun getItemCount(): Int = items.size
}

data class ControlTile(
    val icon: String,
    val title: String,
    val sub: String,
    val onClick: () -> Unit
)

class ControlAdapter(
    private val items: List<ControlTile>
) : RecyclerView.Adapter<ControlAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvIcon: TextView = view.findViewById(R.id.tvTileIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvTileTitle)
        val tvSub: TextView = view.findViewById(R.id.tvTileSub)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_control_tile, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.tvIcon.text = item.icon
        holder.tvTitle.text = item.title
        holder.tvSub.text = item.sub
        holder.itemView.setOnFocusChangeListener { _, hasFocus ->
            val titleColor = if (hasFocus) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()
            val subColor = if (hasFocus) 0xFF334155.toInt() else 0xFFCBD5E1.toInt()
            holder.tvIcon.setTextColor(titleColor)
            holder.tvTitle.setTextColor(titleColor)
            holder.tvSub.setTextColor(subColor)
        }
        holder.itemView.setOnClickListener { item.onClick() }
    }

    override fun getItemCount(): Int = items.size
}
