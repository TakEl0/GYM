/**
 * @file OnboardingPremiumTest.kt
 * @brief Tests del progreso visible del onboarding premium.
 *
 * La barra y el contador «X de 3 respondidas» salen de estas dos
 * funciones puras; si se rompen, la primera pantalla que ve quien
 * instala la app mentiría sobre lo que lleva respondido.
 */
package com.gym.app.presentation.ui

import com.gym.app.domain.model.EquipamientoOnboarding
import com.gym.app.domain.model.NivelOnboarding
import com.gym.app.domain.model.ObjetivoOnboarding
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests de [respondidasOnboarding] y [progresoOnboarding]. */
class OnboardingPremiumTest {

    @Test
    fun `sin respuestas el progreso es cero`() {
        assertEquals(0, respondidasOnboarding(null, null, null))
        assertEquals(0f, progresoOnboarding(0), 0.001f)
    }

    @Test
    fun `cada respuesta suma una de tres`() {
        assertEquals(
            1,
            respondidasOnboarding(ObjetivoOnboarding.GANAR_MUSCULO, null, null)
        )
        assertEquals(
            2,
            respondidasOnboarding(
                ObjetivoOnboarding.GANAR_MUSCULO,
                NivelOnboarding.INTERMEDIO,
                null
            )
        )
        assertEquals(
            3,
            respondidasOnboarding(
                ObjetivoOnboarding.GANAR_MUSCULO,
                NivelOnboarding.INTERMEDIO,
                EquipamientoOnboarding.GIMNASIO_COMPLETO
            )
        )
        assertEquals(1f / 3f, progresoOnboarding(1), 0.001f)
        assertEquals(2f / 3f, progresoOnboarding(2), 0.001f)
        assertEquals(1f, progresoOnboarding(3), 0.001f)
    }

    @Test
    fun `el progreso se acota aunque llegue un valor raro`() {
        assertEquals(0f, progresoOnboarding(-2), 0.001f)
        assertEquals(1f, progresoOnboarding(9), 0.001f)
    }
}
