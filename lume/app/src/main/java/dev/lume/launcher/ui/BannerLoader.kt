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
 * Carrega a arte fora da thread principal. Bitmaps limitados a 320×180 e cache LRU de 16 MB,
 * para caber na memória curta do Fire TV.
 */
class BannerLoader(context: Context, private val fallbackColor: Int) {

    private val pm = context.applicationContext.packageManager
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private val cache = object : LruCache<String, CardArt>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: CardArt) = value.bitmap?.byteCount ?: 1
    }

    fun cached(pkg: String): CardArt? = cache.get(pkg)

    fun load(pkg: String, onReady: (CardArt) -> Unit) {
        cache.get(pkg)?.let { onReady(it); return }
        io.execute {
            val art = runCatching { build(pkg) }.getOrElse { CardArt(null, false, fallbackColor) }
            cache.put(pkg, art)
            main.post { onReady(art) }
        }
    }

    fun forget(pkg: String) {
        cache.remove(pkg)
    }

    fun clear() {
        cache.evictAll()
    }

    private fun build(pkg: String): CardArt {
        val banner = bannerOf(pkg)
        if (banner != null) {
            val bmp = render(banner, BANNER_W, BANNER_H)
            return CardArt(bmp, true, colorOf(bmp))
        }
        val bmp = render(pm.getApplicationIcon(pkg), ICON, ICON)
        return CardArt(bmp, false, colorOf(bmp))
    }

    private fun bannerOf(pkg: String): Drawable? {
        val leanback = pm.getLeanbackLaunchIntentForPackage(pkg)
        if (leanback != null) {
            runCatching { pm.getActivityBanner(leanback) }.getOrNull()?.let { return it }
        }
        return runCatching { pm.getApplicationBanner(pkg) }.getOrNull()
    }

    private fun render(d: Drawable, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, w, h)
        d.draw(Canvas(bmp))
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
