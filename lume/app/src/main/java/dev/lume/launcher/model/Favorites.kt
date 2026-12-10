package dev.lume.launcher.model

/** Lista ordenada de pacotes favoritos. Serializada como pacotes separados por vírgula. */
class Favorites(initial: List<String>) {

    private val pkgs = initial.distinct().toMutableList()

    fun contains(pkg: String): Boolean = pkg in pkgs

    /** Adiciona no fim; se já existe, remove. */
    fun toggle(pkg: String) {
        if (!pkgs.remove(pkg)) pkgs.add(pkg)
    }

    /** Move [pkg] [delta] posições, sem passar das pontas. */
    fun move(pkg: String, delta: Int) {
        val from = pkgs.indexOf(pkg)
        if (from < 0) return
        val to = (from + delta).coerceIn(0, pkgs.lastIndex)
        if (to == from) return
        pkgs.removeAt(from)
        pkgs.add(to, pkg)
    }

    /** Favoritos instalados, na ordem dos favoritos; pacotes não instalados são ignorados. */
    fun resolve(installed: List<AppEntry>): List<AppEntry> {
        val byPkg = installed.associateBy { it.pkg }
        return pkgs.mapNotNull { byPkg[it] }
    }

    fun serialize(): String = pkgs.joinToString(",")

    companion object {
        /** `null` (nunca salvo) usa [defaults]; texto vazio significa nenhum favorito. */
        fun parse(s: String?, defaults: List<String>): Favorites =
            if (s == null) Favorites(defaults)
            else Favorites(s.split(',').map { it.trim() }.filter { it.isNotEmpty() })
    }
}
