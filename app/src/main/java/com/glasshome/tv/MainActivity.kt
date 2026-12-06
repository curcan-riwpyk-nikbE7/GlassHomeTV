package com.glasshome.tv

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

data class AppItem(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : AppCompatActivity() {

    private lateinit var tvRam: TextView
    private lateinit var rvApps: RecyclerView
    private lateinit var ivWallpaper: ImageView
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

        tvRam = findViewById(R.id.tvRam)
        rvApps = findViewById(R.id.rvApps)
        ivWallpaper = findViewById(R.id.ivWallpaper)

        findViewById<Button>(R.id.btnClean).setOnClickListener {
            cleanMemory()
        }

        findViewById<Button>(R.id.btnWallpaper).setOnClickListener {
            cycleWallpaper()
        }

        rvApps.layoutManager = GridLayoutManager(this, 5)
        loadApps()
        loadWallpaper()
        updateRamInfo()
    }

    override fun onResume() {
        super.onResume()
        updateRamInfo()
    }

    private fun loadWallpaper() {
        for (i in wallpaperPaths.indices) {
            val file = File(wallpaperPaths[i])
            if (file.exists()) {
                wallpaperIndex = i
                ivWallpaper.setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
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
        ivWallpaper.setImageBitmap(BitmapFactory.decodeFile(existing[wallpaperIndex]))
    }

    private fun updateRamInfo() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val availMb = mi.availMem / (1024 * 1024)
        val totalMb = mi.totalMem / (1024 * 1024)
        tvRam.text = "ОЗУ свободно: ${availMb} / ${totalMb} МБ"
    }

    private fun cleanMemory() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val apps = packageManager.getInstalledApplications(0)
        for (app in apps) {
            if (app.packageName != packageName) {
                am.killBackgroundProcesses(app.packageName)
            }
        }
        System.gc()
        updateRamInfo()
        Toast.makeText(this, "Память очищена", Toast.LENGTH_SHORT).show()
    }

    private fun loadApps() {
        val pm = packageManager
        val leanbackApps = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0
        )
        val mobileApps = pm.queryIntentActivities(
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

        addFrom(leanbackApps)
        addFrom(mobileApps)
        list.sortBy { it.label.lowercase() }

        rvApps.adapter = AppsAdapter(list) { app ->
            val launchIntent = pm.getLeanbackLaunchIntentForPackage(app.packageName)
                ?: pm.getLaunchIntentForPackage(app.packageName)
            if (launchIntent != null) {
                startActivity(launchIntent)
            } else {
                Toast.makeText(this, "Не удалось открыть ${app.label}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

class AppsAdapter(
    private val items: List<AppItem>,
    private val onClick: (AppItem) -> Unit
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
            v.alpha = if (hasFocus) 1.0f else 0.85f
        }

        holder.itemView.setOnClickListener {
            onClick(item)
        }
    }

    override fun getItemCount(): Int = items.size
}
