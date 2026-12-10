package dev.lume.launcher.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.lume.launcher.R
import dev.lume.launcher.model.AppEntry

/** Fileira horizontal de cartões de app (grande = "Seus apps", pequeno = "Todos os apps"). */
class AppRowAdapter(
    private val large: Boolean,
    private val loader: BannerLoader,
    private val fallbackColor: Int,
    private val onOpen: (AppEntry, View) -> Unit,
    private val onMenu: (AppEntry, View) -> Unit,
    private val onFocused: (AppEntry, Int, android.graphics.Bitmap?) -> Unit,
) : RecyclerView.Adapter<AppRowAdapter.Holder>() {

    var items: List<AppEntry> = emptyList()
        private set

    fun submit(newItems: List<AppEntry>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun getItemId(position: Int) = items[position].pkg.hashCode().toLong()

    init {
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val layout = if (large) R.layout.item_app_large else R.layout.item_app_small
        return Holder(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])

    inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
        private val card: View = view.findViewById(R.id.card)
        private val banner: ImageView = view.findViewById(R.id.banner)
        private val icon: ImageView = view.findViewById(R.id.icon)
        private val label: TextView = view.findViewById(R.id.label)
        private val glow: View = view.findViewById(R.id.glow)
        private val glare: GlareView = view.findViewById(R.id.glare)
        private val gloss: View = view.findViewById(R.id.gloss)
        private val images = listOf(banner, icon)
        private val overlays = listOf(glow, gloss)
        private var color = fallbackColor
        private var art: android.graphics.Bitmap? = null
        private var entry: AppEntry? = null

        init {
            card.setOnClickListener { entry?.let { onOpen(it, card) } }
            card.setOnLongClickListener { entry?.let { onMenu(it, card) }; true }
            card.setOnKeyListener { _, keyCode, event ->
                if (keyCode == android.view.KeyEvent.KEYCODE_MENU &&
                    event.action == android.view.KeyEvent.ACTION_UP
                ) {
                    entry?.let { onMenu(it, card) }; true
                } else false
            }
            card.setOnFocusChangeListener { _, has ->
                FocusAnimator.onFocus(card, images, overlays, has, color)
                if (has) glare.sweep() else glare.cancel()
                if (has) entry?.let { onFocused(it, color, art) }
            }
        }

        fun bind(app: AppEntry) {
            entry = app
            card.tag = app.pkg
            card.contentDescription = app.label
            label.text = app.label
            color = fallbackColor
            art = null
            show(loader.cached(app.pkg))
            loader.load(app.pkg) { loaded ->
                if (card.tag == app.pkg) {
                    show(loaded)
                    if (card.isFocused) onFocused(app, color, art)
                }
            }
            val focused = card.isFocused
            card.scaleX = if (focused) Motion.FOCUS_SCALE else 1f
            card.scaleY = card.scaleX
            overlays.forEach { it.alpha = if (focused) 1f else 0f }
            FocusAnimator.setBrightness(images, if (focused) 1f else FocusAnimator.DIM)
        }

        private fun show(cardArt: CardArt?) {
            if (cardArt == null) {
                banner.setImageDrawable(null); icon.setImageDrawable(null)
                label.visibility = View.VISIBLE
                return
            }
            val art = cardArt
            this.art = art.bitmap
            color = art.color
            if (art.isBanner) {
                banner.setImageBitmap(art.bitmap)
                icon.setImageDrawable(null)
                label.visibility = View.GONE
            } else {
                banner.setImageDrawable(null)
                icon.setImageBitmap(art.bitmap)
                label.visibility = View.VISIBLE
            }
        }
    }
}
