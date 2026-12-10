package dev.lume.launcher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.lume.launcher.data.AppRepository
import dev.lume.launcher.data.FavoritesStore
import dev.lume.launcher.model.AppEntry
import dev.lume.launcher.model.Favorites
import dev.lume.launcher.model.sortAll
import dev.lume.launcher.ui.AmbientBackground
import dev.lume.launcher.ui.AppRowAdapter
import dev.lume.launcher.ui.AuroraView
import dev.lume.launcher.ui.BannerLoader
import dev.lume.launcher.ui.IntroSequence
import dev.lume.launcher.ui.Motion

class HomeActivity : Activity() {

    private lateinit var repo: AppRepository
    private lateinit var store: FavoritesStore
    private lateinit var favorites: Favorites
    private lateinit var loader: BannerLoader
    private lateinit var ambient: AmbientBackground
    private var aurora: AuroraView? = null
    private lateinit var favRow: RecyclerView
    private lateinit var allRow: RecyclerView
    private lateinit var favAdapter: AppRowAdapter
    private lateinit var allAdapter: AppRowAdapter
    private lateinit var favEmpty: TextView
    private lateinit var menuScrim: View
    private lateinit var menuPanel: View
    private lateinit var moveHint: View

    private var installed: List<AppEntry> = emptyList()
    private var menuTarget: AppEntry? = null
    private var movingPkg: String? = null
    private var introPlayed = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            intent.data?.schemeSpecificPart?.let(loader::forget)
            reload()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val amber = ContextCompat.getColor(this, R.color.lume_amber)
        repo = AppRepository(this)
        store = FavoritesStore(this)
        favorites = store.load()
        loader = BannerLoader(this, amber)
        ambient = findViewById(R.id.ambient)
        val auroraView = findViewById<AuroraView>(R.id.aurora)
        val gl = (getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager)
            .deviceConfigurationInfo.reqGlEsVersion
        if (gl >= 0x30000) {
            aurora = auroraView
        } else {
            // Sem GLES 3: luz ambiente simples desenhada pela CPU.
            (auroraView.parent as android.view.ViewGroup).removeView(auroraView)
            ambient.visibility = View.VISIBLE
        }
        favRow = findViewById(R.id.favRow)
        allRow = findViewById(R.id.allRow)
        favEmpty = findViewById(R.id.favEmpty)
        menuScrim = findViewById(R.id.menuScrim)
        menuPanel = findViewById(R.id.menuPanel)
        moveHint = findViewById(R.id.moveHint)

        favAdapter = AppRowAdapter(true, loader, amber, ::open, ::showMenu, ::onAppFocused)
        allAdapter = AppRowAdapter(false, loader, amber, ::open, ::showMenu, ::onAppFocused)
        setupRow(favRow, favAdapter)
        setupRow(allRow, allAdapter)
        setupShortcuts()
        setupMenu()
        reload()

        if (savedInstanceState == null) playIntro() else introPlayed = true
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter)
        reload()
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(packageReceiver)
    }

    override fun onResume() {
        super.onResume()
        aurora?.start()
    }

    override fun onPause() {
        aurora?.stop()
        super.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Ao sair para outro app, larga as artes do cache; voltam do disco ao reabrir.
        if (level >= TRIM_MEMORY_UI_HIDDEN) loader.clear()
    }

    private fun setAmbient(color: Int) {
        aurora?.setColor(color) ?: ambient.setColor(color)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Botão Home com o Lume já aberto: fecha menus e volta ao começo dos favoritos.
        hideMenu(); endMove()
        favRow.scrollToPosition(0)
        focusFirst()
    }

    private fun setupRow(row: RecyclerView, adapter: AppRowAdapter) {
        row.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        row.adapter = adapter
        row.itemAnimator = null
        row.setHasFixedSize(true)
        row.setItemViewCacheSize(12)
    }

    private fun setupShortcuts() {
        findViewById<View>(R.id.shortcutSettings).setOnClickListener {
            startSafely(Intent(Settings.ACTION_SETTINGS))
        }
        findViewById<View>(R.id.shortcutWifi).setOnClickListener {
            startSafely(Intent(Settings.ACTION_WIFI_SETTINGS))
        }
        findViewById<View>(R.id.shortcutDownloader).setOnClickListener {
            repo.launchIntent("com.esaba.downloader")?.let(::startSafely)
        }
        val amber = ContextCompat.getColor(this, R.color.lume_amber)
        listOf(R.id.shortcutSettings, R.id.shortcutWifi, R.id.shortcutDownloader).forEach { id ->
            findViewById<View>(id).setOnFocusChangeListener { _, has -> if (has) setAmbient(amber) }
        }
    }

    private fun setupMenu() {
        findViewById<View>(R.id.menuFavorite).setOnClickListener {
            menuTarget?.let { favorites.toggle(it.pkg); store.save(favorites); reload() }
            hideMenu()
        }
        findViewById<View>(R.id.menuMove).setOnClickListener {
            val target = menuTarget
            hideMenu()
            if (target != null) startMove(target.pkg)
        }
        findViewById<View>(R.id.menuInfo).setOnClickListener {
            menuTarget?.let {
                startSafely(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${it.pkg}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            hideMenu()
        }
    }

    private fun reload() {
        installed = repo.load()
        val favs = favorites.resolve(installed)
        val favSet = favs.map { it.pkg }.toSet()
        favAdapter.submit(favs)
        allAdapter.submit(sortAll(installed, setOf(packageName)).filter { it.pkg !in favSet })
        favEmpty.visibility = if (favs.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun playIntro() {
        val rows = listOf<View>(
            findViewById(R.id.favSection),
            findViewById(R.id.allSection),
            findViewById(R.id.shortcuts),
        )
        IntroSequence.play(findViewById(R.id.introLine), findViewById(R.id.topBar), rows) {
            introPlayed = true
        }
        focusFirst()
    }

    private fun focusFirst() {
        val target = if (favAdapter.itemCount > 0) favRow else allRow
        target.post {
            target.findViewHolderForAdapterPosition(0)?.itemView
                ?.findViewById<View>(R.id.card)?.requestFocus()
                ?: findViewById<View>(R.id.shortcutSettings).requestFocus()
        }
    }

    private fun onAppFocused(app: AppEntry, color: Int) {
        setAmbient(color)
    }

    private fun open(app: AppEntry) {
        if (movingPkg != null) { endMove(); return }
        repo.launchIntent(app.pkg)?.let(::startSafely)
    }

    private fun startSafely(intent: Intent) {
        runCatching { startActivity(intent) }
    }

    // ---- Menu de segurar OK ----

    private fun showMenu(app: AppEntry, anchor: View) {
        if (movingPkg != null) return
        menuTarget = app
        val isFav = favorites.contains(app.pkg)
        findViewById<TextView>(R.id.menuTitle).text = app.label
        findViewById<TextView>(R.id.menuFavorite).setText(
            if (isFav) R.string.menu_unfavorite else R.string.menu_favorite,
        )
        findViewById<View>(R.id.menuMove).visibility = if (isFav) View.VISIBLE else View.GONE
        menuScrim.visibility = View.VISIBLE
        if (Motion.enabled()) {
            menuScrim.alpha = 0f
            menuPanel.scaleX = 0.96f; menuPanel.scaleY = 0.96f
            menuScrim.animate().alpha(1f).setDuration(Motion.PANEL_IN)
                .setInterpolator(Motion.SMOOTH_OUT).start()
            menuPanel.animate().scaleX(1f).scaleY(1f).setDuration(Motion.PANEL_IN)
                .setInterpolator(Motion.SMOOTH_OUT).start()
        } else {
            menuScrim.alpha = 1f
        }
        findViewById<View>(R.id.menuFavorite).requestFocus()
    }

    private fun hideMenu() {
        if (menuScrim.visibility != View.VISIBLE) return
        val target = menuTarget
        val done = {
            menuScrim.visibility = View.GONE
            refocus(target?.pkg)
        }
        if (Motion.enabled()) {
            menuScrim.animate().alpha(0f).setDuration(Motion.PANEL_OUT)
                .setInterpolator(Motion.SMOOTH_OUT).withEndAction(done).start()
        } else done()
    }

    private fun refocus(pkg: String?) {
        if (pkg == null) { focusFirst(); return }
        for ((row, adapter) in listOf(favRow to favAdapter, allRow to allAdapter)) {
            val i = adapter.items.indexOfFirst { it.pkg == pkg }
            if (i >= 0) {
                row.scrollToPosition(i)
                row.post {
                    row.findViewHolderForAdapterPosition(i)?.itemView
                        ?.findViewById<View>(R.id.card)?.requestFocus()
                }
                return
            }
        }
        focusFirst()
    }

    // ---- Mover favorito ----

    private fun startMove(pkg: String) {
        movingPkg = pkg
        moveHint.visibility = View.VISIBLE
        refocus(pkg)
    }

    private fun endMove() {
        if (movingPkg == null) return
        val pkg = movingPkg
        movingPkg = null
        moveHint.visibility = View.GONE
        store.save(favorites)
        refocus(pkg)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val pkg = movingPkg
        if (pkg != null && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    favorites.move(pkg, if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1)
                    reload()
                    refocus(pkg)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> return true
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BACK -> {
                    endMove(); return true
                }
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP &&
            menuScrim.visibility == View.VISIBLE
        ) {
            hideMenu(); return true
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Home não fecha com Voltar")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // Tela inicial: Voltar não fecha o Lume.
    }
}
