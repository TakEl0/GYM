/**
 * @file MapeoSaludTest.kt
 * @brief Tests unitarios del mapeo de datos de Health Connect.
 */
package com.gym.app.domain.usecase.salud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Tests de [construirResumenSalud] y los formateadores. */
class MapeoSaludTest {

    private fun instante(hora: String): Instant = Instant.parse("2026-12-16T$hora:00Z")

    @Test
    fun `sin permisos todo queda a null y el resumen esta vacio`() {
        val resumen = construirResumenSalud(null, null, null, null, null)
        assertTrue(resumen.vacio)
        assertNull(resumen.pasosHoy)
        assertNull(resumen.minutosSuenoAnoche)
    }

    @Test
    fun `sueno suma la noche partida y descarta sesiones viejas`() {
        val sesiones = listOf(
            SesionSuenoSimple(
                Instant.parse("2026-12-14T23:00:00Z"),
                Instant.parse("2026-12-15T06:00:00Z")
            ),
            SesionSuenoSimple(
                Instant.parse("2026-12-15T23:30:00Z"),
                Instant.parse("2026-12-16T03:00:00Z")
            ),
            SesionSuenoSimple(
                Instant.parse("2026-12-16T03:20:00Z"),
                Instant.parse("2026-12-16T07:00:00Z")
            )
        )
        val resumen = construirResumenSalud(null, sesiones, null, null, null)
        // 3 h 30 min + 3 h 40 min = 430 min; la del día 14 no cuenta.
        assertEquals(430L, resumen.minutosSuenoAnoche)
    }

    @Test
    fun `frecuencia media y ultima descartan muestras imposibles`() {
        val resumen = construirResumenSalud(
            pasosHoy = 8432,
            sesionesSueno = null,
            muestrasFrecuenciaHoy = listOf(60, 62, 0, 300, 64),
            pesoUltimoKg = 82.4,
            entrenamientosSemana = null
        )
        assertEquals(62L, resumen.frecuenciaCardiacaMediaHoy)
        assertEquals(64L, resumen.frecuenciaCardiacaUltima)
        assertEquals(8432L, resumen.pasosHoy)
        assertEquals(82.4, resumen.pesoUltimoKg!!, 0.001)
    }

    @Test
    fun `peso imposible se descarta`() {
        val resumen = construirResumenSalud(null, null, null, 5.0, null)
        assertNull(resumen.pesoUltimoKg)
    }

    @Test
    fun `entrenamientos de la semana cuentan y suman minutos`() {
        val entrenos = listOf(
            EntrenamientoSimple(instante("10:00"), instante("11:15")),
            EntrenamientoSimple(instante("18:00"), instante("18:45"))
        )
        val resumen = construirResumenSalud(null, null, null, null, entrenos)
        assertEquals(2, resumen.entrenamientosSemana)
        assertEquals(120L, resumen.minutosEntrenamientoSemana)
    }

    @Test
    fun `formateadores en lenguaje llano`() {
        assertEquals("45 min", formatearDuracion(45))
        assertEquals("7 h 32 min", formatearDuracion(452))
        assertEquals("2 h", formatearDuracion(120))
        assertEquals("8.432", formatearPasos(8432))
    }
}
