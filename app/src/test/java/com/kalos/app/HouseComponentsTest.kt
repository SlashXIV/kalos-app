package com.kalos.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class HouseComponentsTest {

    /**
     * L'ondulation de Material est coupée dans le thème : ses boutons ne réagiraient plus au doigt.
     * Les écrans passent par KalosButton, KalosIconButton, KalosTextButton et KalosDialog.
     */
    @Test
    fun `aucun bouton ni dialogue Material dans les ecrans`() {
        val material = Regex("""(?<![A-Za-z])(AlertDialog|(Outlined|Filled|FilledTonal|Elevated)?(Icon|Text|IconToggle)?Button)\(""")
        val findings = File("src/main/java").walkTopDown()
            .filter { it.extension == "kt" && it.name != "Kit.kt" }
            .flatMap { f -> f.readLines().withIndex().filter { material.containsMatchIn(it.value) }.map { "${f.name}:${it.index + 1}  ${it.value.trim()}" } }
            .toList()
        assertEquals(emptyList<String>(), findings)
    }
}
