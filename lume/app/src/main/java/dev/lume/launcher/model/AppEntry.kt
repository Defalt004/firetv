package dev.lume.launcher.model

import java.text.Normalizer

/** Um app que pode ser aberto: pacote e nome visível. */
data class AppEntry(val pkg: String, val label: String)

/** Todos os apps em ordem alfabética, ignorando caixa e acento, sem os pacotes de [exclude]. */
fun sortAll(apps: List<AppEntry>, exclude: Set<String>): List<AppEntry> =
    apps.filter { it.pkg !in exclude }.sortedBy { sortKey(it.label) }

private val accents = Regex("\\p{Mn}+")

private fun sortKey(label: String): String =
    accents.replace(Normalizer.normalize(label, Normalizer.Form.NFD), "").lowercase()
