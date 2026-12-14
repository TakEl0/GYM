/**
 * @file ResumenSemanalAdherenciaTest.kt
 * @brief Pruebas del cálculo del resumen semanal de adherencia nutricional.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * @class ResumenSemanalAdherenciaTest
 * @brief Verifica conteos, porcentaje sin penalizar la libre y rango semanal.
 */
class ResumenSemanalAdherenciaTest {

    /** Construye una marca de prueba con el estado indicado. */
    private fun marca(estado: EstadoAdherencia): AdherenciaComida =
        AdherenciaComida(fechaDia = "2026-12-14", tipoIngesta = "COMIDA", estado = estado)

    @Test
    fun `sin marcas no hay porcentaje y los conteos son cero`() {
        val resumen = calcularResumenSemanalAdherencia(emptyList())

        assertEquals(0, resumen.cumple)
        assertEquals(0, resumen.libre)
        assertEquals(0, resumen.noCumple)
        assertEquals(0, resumen.totalMarcas)
        assertNull(resumen.porcentajeCumplimiento)
    }

    @Test
    fun `solo comidas libres no generan porcentaje`() {
        val resumen = calcularResumenSemanalAdherencia(
            listOf(marca(EstadoAdherencia.LIBRE), marca(EstadoAdherencia.LIBRE))
        )

        assertEquals(0, resumen.cumple)
        assertEquals(2, resumen.libre)
        assertEquals(0, resumen.noCumple)
        assertNull(resumen.porcentajeCumplimiento)
    }

    @Test
    fun `la libre no penaliza el porcentaje de cumplimiento`() {
        // 3 cumple, 1 no cumple y 2 libres: 3 / (3 + 1) = 75 %.
        val resumen = calcularResumenSemanalAdherencia(
            listOf(
                marca(EstadoAdherencia.CUMPLE),
                marca(EstadoAdherencia.CUMPLE),
                marca(EstadoAdherencia.CUMPLE),
                marca(EstadoAdherencia.NO_CUMPLE),
                marca(EstadoAdherencia.LIBRE),
                marca(EstadoAdherencia.LIBRE)
            )
        )

        assertEquals(3, resumen.cumple)
        assertEquals(2, resumen.libre)
        assertEquals(1, resumen.noCumple)
        assertEquals(6, resumen.totalMarcas)
        assertEquals(75, resumen.porcentajeCumplimiento)
    }

    @Test
    fun `todo cumple es cien y todo no cumple es cero`() {
        assertEquals(
            100,
            calcularResumenSemanalAdherencia(
                listOf(marca(EstadoAdherencia.CUMPLE))
            ).porcentajeCumplimiento
        )
        assertEquals(
            0,
            calcularResumenSemanalAdherencia(
                listOf(marca(EstadoAdherencia.NO_CUMPLE))
            ).porcentajeCumplimiento
        )
    }

    @Test
    fun `el rango semanal va de lunes a domingo`() {
        // 2026-12-14 es lunes y 2026-12-20 es domingo.
        val esperado = LocalDate.of(2026, 12, 14) to LocalDate.of(2026, 12, 20)

        assertEquals(esperado, rangoSemanaLunesDomingo(LocalDate.of(2026, 12, 14)))
        assertEquals(esperado, rangoSemanaLunesDomingo(LocalDate.of(2026, 12, 16)))
        assertEquals(esperado, rangoSemanaLunesDomingo(LocalDate.of(2026, 12, 20)))
    }
}
