package dev.lume.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardPolicyTest {

    @Test
    fun semConfiguracoesAbertas_abreOLume() {
        assertTrue(GuardPolicy().shouldOpenLume(nowMs = 10_000))
    }

    @Test
    fun logoDepoisDeAbrirConfiguracoes_naoAbreOLume() {
        val policy = GuardPolicy()
        policy.noteSystemScreenOpened(nowMs = 1_000)
        assertFalse(policy.shouldOpenLume(nowMs = 1_500))
        assertFalse(policy.shouldOpenLume(nowMs = 3_999))
    }

    @Test
    fun tresSegundosDepois_voltaAAbrirOLume() {
        val policy = GuardPolicy()
        policy.noteSystemScreenOpened(nowMs = 1_000)
        assertTrue(policy.shouldOpenLume(nowMs = 4_000))
    }
}
