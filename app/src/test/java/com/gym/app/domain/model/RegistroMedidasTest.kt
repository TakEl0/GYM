package com.gym.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RegistroMedidasTest {

    @Test
    fun `sin medidas no se puede guardar`() {
        assertFalse(RegistroMedidas(fecha = LocalDate.of(2026, 12, 15)).tieneAlgunaMedida)
    }

    @Test
    fun `con una medida positiva si se puede guardar`() {
        val registro = RegistroMedidas(fecha = LocalDate.of(2026, 12, 15), cinturaCm = 82.0)
        assertTrue(registro.tieneAlgunaMedida)
    }

    @Test
    fun `cambio de cintura entre primer y ultimo control`() {
        val historial = listOf(
            RegistroMedidas(fecha = LocalDate.of(2026, 12, 15), cinturaCm = 80.0),
            RegistroMedidas(fecha = LocalDate.of(2026, 11, 15), cinturaCm = 84.5),
            RegistroMedidas(fecha = LocalDate.of(2026, 12, 1), pechoCm = 102.0)
        )
        assertEquals(-4.5, cambioMedida(historial) { it.cinturaCm }!!, 0.001)
    }

    @Test
    fun `cambio nulo si solo hay un valor`() {
        val historial = listOf(
            RegistroMedidas(fecha = LocalDate.of(2026, 12, 15), brazoCm = 38.0)
        )
        assertNull(cambioMedida(historial) { it.brazoCm })
    }
}
