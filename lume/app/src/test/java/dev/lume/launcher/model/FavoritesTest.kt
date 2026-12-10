package dev.lume.launcher.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesTest {

    private val netflix = AppEntry("com.netflix.ninja", "Netflix")
    private val globo = AppEntry("com.globo.globotv", "Globoplay")
    private val youtube = AppEntry("com.amazon.firetv.youtube", "YouTube")

    @Test
    fun resolve_ignoraPacoteNaoInstalado() {
        val favs = Favorites(listOf("com.netflix.ninja", "app.removido", "com.globo.globotv"))
        assertEquals(listOf(netflix, globo), favs.resolve(listOf(globo, netflix, youtube)))
    }

    @Test
    fun toggle_adicionaNoFimERemove() {
        val favs = Favorites(listOf("a"))
        favs.toggle("b")
        assertEquals("a,b", favs.serialize())
        favs.toggle("a")
        assertEquals("b", favs.serialize())
    }

    @Test
    fun move_noIndiceZeroParaTrasNaoMuda() {
        val favs = Favorites(listOf("a", "b", "c"))
        favs.move("a", -1)
        assertEquals("a,b,c", favs.serialize())
        favs.move("a", 1)
        assertEquals("b,a,c", favs.serialize())
        favs.move("c", 1)
        assertEquals("b,a,c", favs.serialize())
    }

    @Test
    fun parse_nuloUsaDefaults() {
        assertEquals("x,y", Favorites.parse(null, listOf("x", "y")).serialize())
    }

    @Test
    fun serializeParse_idaEVolta() {
        val favs = Favorites(listOf("com.a", "com.b"))
        assertEquals(favs.serialize(), Favorites.parse(favs.serialize(), emptyList()).serialize())
    }

    @Test
    fun parse_vazioSignificaSemFavoritos() {
        assertEquals("", Favorites.parse("", listOf("x")).serialize())
    }

    @Test
    fun sortAll_ordenaIgnorandoAcentoECaixaEExcluiLume() {
        val apps = listOf(
            AppEntry("b", "Banco"),
            AppEntry("dev.lume.launcher", "Lume"),
            AppEntry("a", "Ágora"),
            AppEntry("c", "abacate"),
        )
        assertEquals(
            listOf("c", "a", "b"),
            sortAll(apps, setOf("dev.lume.launcher")).map { it.pkg },
        )
    }
}
