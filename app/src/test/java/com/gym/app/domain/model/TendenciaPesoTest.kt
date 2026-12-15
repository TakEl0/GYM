/**
 * @file TendenciaPesoTest.kt
 * @brief Pruebas unitarias del cálculo de tendencia de peso.
 */
package com.gym.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * @class TendenciaPesoTest
 * @brief Verifica cambio total, cambio de 30 días, media de 7 días y
 * dirección de la tendencia, incluidos los casos sin datos suficientes.
 */
class TendenciaPesoTest {

    private val hoy: LocalDate = LocalDate.of(2026, 12, 15)

    private fun registro(diasAtras: Long, pesoKg: Double): RegistroPeso =
        RegistroPeso(fecha = hoy.minusDays(diasAtras), pesoKg = pesoKg)

    @Test
    fun `sin registros no hay tendencia ni grafica`() {
        val tendencia = calcularTendenciaPeso(emptyList(), hoy)

        assertFalse(tendencia.hayGrafica)
        assertNull(tendencia.cambioTotalKg)
        assertNull(tendencia.cambioUltimos30DiasKg)
        assertNull(tendencia.mediaUltimos7DiasKg)
        assertNull(tendencia.pesoMinimoKg)
        assertNull(tendencia.pesoMaximoKg)
        assertEquals(DireccionTendenciaPeso.SIN_DATOS, tendencia.direccion)
    }

    @Test
    fun `con un solo registro hay extremos y media pero no cambio`() {
        val tendencia = calcularTendenciaPeso(listOf(registro(0, 81.5)), hoy)

        assertFalse(tendencia.hayGrafica)
        assertNull(tendencia.cambioTotalKg)
        assertNull(tendencia.cambioUltimos30DiasKg)
        assertEquals(81.5, tendencia.mediaUltimos7DiasKg ?: 0.0, 0.001)
        assertEquals(81.5, tendencia.pesoMinimoKg ?: 0.0, 0.001)
        assertEquals(81.5, tendencia.pesoMaximoKg ?: 0.0, 0.001)
        assertEquals(DireccionTendenciaPeso.SIN_DATOS, tendencia.direccion)
    }

    @Test
    fun `ordena el historial y calcula cambio total y extremos`() {
        // La pantalla recibe el historial del más reciente al más antiguo.
        val historial = listOf(
            registro(0, 80.0),
            registro(40, 84.0),
            registro(10, 82.0)
        )

        val tendencia = calcularTendenciaPeso(historial, hoy)

        assertTrue(tendencia.hayGrafica)
        assertEquals(listOf(84.0, 82.0, 80.0), tendencia.registros.map { it.pesoKg })
        assertEquals(-4.0, tendencia.cambioTotalKg ?: 0.0, 0.001)
        assertEquals(80.0, tendencia.pesoMinimoKg ?: 0.0, 0.001)
        assertEquals(84.0, tendencia.pesoMaximoKg ?: 0.0, 0.001)
        assertEquals(DireccionTendenciaPeso.BAJA, tendencia.direccion)
    }

    @Test
    fun `el cambio de 30 dias ignora registros anteriores al periodo`() {
        val historial = listOf(
            registro(60, 90.0),
            registro(29, 82.0),
            registro(0, 81.0)
        )

        val tendencia = calcularTendenciaPeso(historial, hoy)

        // Dentro de los últimos 30 días: de 82,0 a 81,0.
        assertEquals(-1.0, tendencia.cambioUltimos30DiasKg ?: 0.0, 0.001)
        assertEquals(-9.0, tendencia.cambioTotalKg ?: 0.0, 0.001)
    }

    @Test
    fun `con un solo registro en 30 dias no hay cambio de periodo`() {
        val historial = listOf(
            registro(45, 83.0),
            registro(2, 82.0)
        )

        val tendencia = calcularTendenciaPeso(historial, hoy)

        assertNull(tendencia.cambioUltimos30DiasKg)
        // La dirección cae al cambio total: -1,0 kg.
        assertEquals(DireccionTendenciaPeso.BAJA, tendencia.direccion)
    }

    @Test
    fun `la media de 7 dias solo cuenta la ultima semana`() {
        val historial = listOf(
            registro(20, 90.0),
            registro(6, 82.0),
            registro(3, 81.0),
            registro(0, 80.0)
        )

        val tendencia = calcularTendenciaPeso(historial, hoy)

        assertEquals(81.0, tendencia.mediaUltimos7DiasKg ?: 0.0, 0.001)
    }

    @Test
    fun `sin registros en la ultima semana la media es nula`() {
        val historial = listOf(
            registro(30, 83.0),
            registro(10, 82.0)
        )

        val tendencia = calcularTendenciaPeso(historial, hoy)

        assertNull(tendencia.mediaUltimos7DiasKg)
    }

    @Test
    fun `un cambio menor que el umbral se considera estable`() {
        val historial = listOf(
            registro(15, 81.0),
            registro(0, 81.1)
        )

        val tendencia = calcularTendenciaPeso(historial, hoy)

        assertEquals(DireccionTendenciaPeso.ESTABLE, tendencia.direccion)
    }

    @Test
    fun `una subida clara se marca como sube`() {
        val historial = listOf(
            registro(20, 80.0),
            registro(0, 81.5)
        )

        val tendencia = calcularTendenciaPeso(historial, hoy)

        assertEquals(1.5, tendencia.cambioUltimos30DiasKg ?: 0.0, 0.001)
        assertEquals(DireccionTendenciaPeso.SUBE, tendencia.direccion)
    }
}
