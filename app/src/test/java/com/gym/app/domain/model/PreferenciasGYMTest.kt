/**
 * @file PreferenciasGYMTest.kt
 * @brief Pruebas del tema claro/oscuro y de la decisión de onboarding.
 */
package com.gym.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tema según preferencia y onboarding sin bloquear a quien ya tiene datos. */
class PreferenciasGYMTest {

    @Test
    fun `el tema sistema sigue al sistema`() {
        assertTrue(ModoTema.SISTEMA.esOscuro(sistemaOscuro = true))
        assertFalse(ModoTema.SISTEMA.esOscuro(sistemaOscuro = false))
    }

    @Test
    fun `claro y oscuro fuerzan su modo`() {
        assertFalse(ModoTema.CLARO.esOscuro(sistemaOscuro = true))
        assertTrue(ModoTema.OSCURO.esOscuro(sistemaOscuro = false))
    }

    @Test
    fun `un tema guardado desconocido cae a sistema`() {
        assertEquals(ModoTema.SISTEMA, ModoTema.desdeTexto(null))
        assertEquals(ModoTema.SISTEMA, ModoTema.desdeTexto("inventado"))
        assertEquals(ModoTema.OSCURO, ModoTema.desdeTexto("OSCURO"))
    }

    @Test
    fun `sin datos ni onboarding hecho se muestra`() {
        val preferencias = PreferenciasGYM()
        assertTrue(
            preferencias.debeMostrarOnboarding(
                tieneRutinas = false,
                tieneSesiones = false,
                perfilCompleto = false
            )
        )
    }

    @Test
    fun `con datos nunca se bloquea con el onboarding`() {
        val preferencias = PreferenciasGYM()
        assertFalse(
            preferencias.debeMostrarOnboarding(true, false, false)
        )
        assertFalse(
            preferencias.debeMostrarOnboarding(false, true, false)
        )
        assertFalse(
            preferencias.debeMostrarOnboarding(false, false, true)
        )
    }

    @Test
    fun `onboarding completado no se repite`() {
        val preferencias = PreferenciasGYM(onboardingCompletado = true)
        assertFalse(
            preferencias.debeMostrarOnboarding(false, false, false)
        )
    }
}
