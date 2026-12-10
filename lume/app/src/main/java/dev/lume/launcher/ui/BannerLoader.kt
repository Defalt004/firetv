package dev.lume.launcher.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.palette.graphics.Palette
import java.util.concurrent.Executors

/** Arte do cartão: banner de TV (320×180) ou ícone (quando o app não tem banner) e a cor do app. */
class CardArt(val bitmap: Bitmap?, val isBanner: Boolean, val color: Int)

/**
 * Carrega a arte fora da thread principal. Bitmaps limitados a 448×252 e cache LRU de 12 MB,
 * para caber na memória curta do Fire TV.
 */
class BannerLoader(context: Context, private val fallbackColor: Int) {

    private val pm = context.applicationContext.packageManager
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private val cache = object : LruCache<String, CardArt>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: CardArt) = value.bitmap?.byteCount ?: 1
    }

    // Só tocados na thread principal.
    private val inflight = HashMap<String, MutableList<(CardArt) -> Unit>>()
    private val generation = HashMap<String, Int>()
    private var closed = false

    fun cached(pkg: String): CardArt? = cache.get(pkg)

    /** Entrega a arte em [onReady] (thread principal). Um só trabalho por pacote; falha não fica no cache. */
    fun load(pkg: String, onReady: (CardArt) -> Unit) {
        if (closed) return
        cache.get(pkg)?.let { onReady(it); return }
        inflight[pkg]?.let { it.add(onReady); return }
        inflight[pkg] = mutableListOf(onReady)
        val gen = generation[pkg] ?: 0
        io.execute {
            val art = runCatching { build(pkg) }.getOrNull()
            main.post {
                if (closed || (generation[pkg] ?: 0) != gen) return@post
                val waiting = inflight.remove(pkg) ?: return@post
                if (art != null) cache.put(pkg, art)
                val shown = art ?: CardArt(null, false, fallbackColor)
                waiting.forEach { it(shown) }
            }
        }
    }

    /** App instalado, removido ou atualizado: descarta a arte e qualquer trabalho em andamento. */
    fun forget(pkg: String) {
        cache.remove(pkg)
        inflight.remove(pkg)
        generation[pkg] = (generation[pkg] ?: 0) + 1
    }

    fun clear() {
        cache.evictAll()
    }

    fun shutdown() {
        closed = true
        inflight.clear()
        io.shutdownNow()
    }

    private fun build(pkg: String): CardArt {
        val banner = bannerOf(pkg)
        if (banner != null) {
            // Banner é opaco: RGB_565 usa metade da memória de ARGB_8888.
            val bmp = render(banner, BANNER_W, BANNER_H, Bitmap.Config.RGB_565)
            return CardArt(bmp, true, colorOf(bmp))
        }
        val bmp = render(pm.getApplicationIcon(pkg), ICON, ICON, Bitmap.Config.ARGB_8888)
        return CardArt(bmp, false, colorOf(bmp))
    }

    private fun bannerOf(pkg: String): Drawable? {
        val leanback = pm.getLeanbackLaunchIntentForPackage(pkg)
        if (leanback != null) {
            runCatching { pm.getActivityBanner(leanback) }.getOrNull()?.let { return it }
        }
        return runCatching { pm.getApplicationBanner(pkg) }.getOrNull()
    }

    private fun render(d: Drawable, w: Int, h: Int, config: Bitmap.Config): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, config)
        val canvas = Canvas(bmp)
        // Sem canal alfa: cantos transparentes do banner viram o vidro escuro do cartão.
        if (config == Bitmap.Config.RGB_565) canvas.drawColor(0xFF1A1A1F.toInt())
        d.setBounds(0, 0, w, h)
        d.draw(canvas)
        return bmp
    }

    private fun colorOf(bmp: Bitmap): Int {
        val p = Palette.from(bmp).maximumColorCount(12).generate()
        return p.getVibrantColor(p.getLightVibrantColor(p.getDominantColor(fallbackColor)))
    }

    companion object {
        // Tamanho real do cartão grande na TV (224×126 dp × densidade 2), para não borrar.
        const val BANNER_W = 448
        const val BANNER_H = 252
        const val ICON = 128
    }
}
