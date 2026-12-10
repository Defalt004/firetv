package dev.lume.launcher.data

import android.content.Context
import dev.lume.launcher.model.Favorites

/** Guarda a ordem dos favoritos em SharedPreferences("lume"), chave "favs". */
class FavoritesStore(context: Context) {

    private val prefs = context.getSharedPreferences("lume", Context.MODE_PRIVATE)

    fun load(): Favorites = Favorites.parse(prefs.getString(KEY, null), DEFAULTS)

    fun save(favorites: Favorites) {
        prefs.edit().putString(KEY, favorites.serialize()).apply()
    }

    companion object {
        private const val KEY = "favs"
        val DEFAULTS = listOf(
            "io.gh.reisxd.tizentube.cobalt",
            "com.amazon.firetv.youtube",
            "com.netflix.ninja",
            "com.globo.globotv",
            "com.world.youcinetv",
        )
    }
}
