/**
 * @file DisenoPremiumGYMTest.kt
 * @brief Pruebas del formateo numérico del sistema visual premium.
 */
package com.gym.app.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * @class DisenoPremiumGYMTest
 * @brief Verifica el separador de miles español usado en agua y cifras.
 */
class DisenoPremiumGYMTest {

    @Test
    fun `formatea miles con punto como en la maqueta`() {
        assertEquals("0", formatearMiles(0))
        assertEquals("750", formatearMiles(750))
        assertEquals("1.750", formatearMiles(1750))
        assertEquals("2.500", formatearMiles(2500))
        assertEquals("12.345.678", formatearMiles(12345678))
        assertEquals("-1.750", formatearMiles(-1750))
    }
}
