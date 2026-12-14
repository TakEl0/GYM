/**
 * @file ComidaLibreSemanalTest.kt
 * @brief Pruebas de la comida libre semanal derivada de las marcas LIBRE.
 */
package com.gym.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * @class ComidaLibreSemanalTest
 * @brief Verifica disponible (0/1), usada (1/1) y excedida (más de 1).
 */
class ComidaLibreSemanalTest {

    /** Construye una marca de prueba con día, toma y estado indicados. */
    private fun marca(
        estado: EstadoAdherencia,
        fechaDia: String = "2026-12-14",
        tipoIngesta: String = "COMIDA"
    ): AdherenciaComida =
        AdherenciaComida(fechaDia = fechaDia, tipoIngesta = tipoIngesta, estado = estado)

    @Test
    fun `sin marcas libres la comida libre queda disponible`() {
        val comidaLibre = calcularComidaLibreSemanal(emptyList())

        assertEquals(EstadoComidaLibreSemanal.DISPONIBLE, comidaLibre.estado)
        assertEquals(0, comidaLibre.usadas)
        assertEquals(1, comidaLibre.previstas)
        assertEquals(0, comidaLibre.extras)
        assertNull(comidaLibre.primeraMarca)
    }

    @Test
    fun `cumple y no cumple no gastan la comida libre`() {
        val comidaLibre = calcularComidaLibreSemanal(
            listOf(
                marca(EstadoAdherencia.CUMPLE),
                marca(EstadoAdherencia.NO_CUMPLE, tipoIngesta = "CENA")
            )
        )

        assertEquals(EstadoComidaLibreSemanal.DISPONIBLE, comidaLibre.estado)
        assertEquals(0, comidaLibre.usadas)
        assertNull(comidaLibre.primeraMarca)
    }

    @Test
    fun `una marca libre deja la comida libre usada con su dia y toma`() {
        val libre = marca(
            EstadoAdherencia.LIBRE,
            fechaDia = "2026-12-19",
            tipoIngesta = "CENA"
        )
        val comidaLibre = calcularComidaLibreSemanal(
            listOf(marca(EstadoAdherencia.CUMPLE), libre)
        )

        assertEquals(EstadoComidaLibreSemanal.USADA, comidaLibre.estado)
        assertEquals(1, comidaLibre.usadas)
        assertEquals(1, comidaLibre.previstas)
        assertEquals(0, comidaLibre.extras)
        assertEquals(libre, comidaLibre.primeraMarca)
    }

    @Test
    fun `mas de una marca libre excede la prevista y cuenta las extra`() {
        val comidaLibre = calcularComidaLibreSemanal(
            listOf(
                marca(EstadoAdherencia.LIBRE, fechaDia = "2026-12-19", tipoIngesta = "CENA"),
                marca(EstadoAdherencia.LIBRE, fechaDia = "2026-12-20", tipoIngesta = "COMIDA")
            )
        )

        assertEquals(EstadoComidaLibreSemanal.EXCEDIDA, comidaLibre.estado)
        assertEquals(2, comidaLibre.usadas)
        assertEquals(1, comidaLibre.previstas)
        assertEquals(1, comidaLibre.extras)
    }

    @Test
    fun `la primera marca libre es la mas temprana aunque llegue desordenada`() {
        val temprana = marca(
            EstadoAdherencia.LIBRE,
            fechaDia = "2026-12-16",
            tipoIngesta = "COMIDA"
        )
        val comidaLibre = calcularComidaLibreSemanal(
            listOf(
                marca(EstadoAdherencia.LIBRE, fechaDia = "2026-12-19", tipoIngesta = "CENA"),
                temprana
            )
        )

        assertEquals(temprana, comidaLibre.primeraMarca)
    }

    @Test
    fun `el resumen semanal incluye la comida libre sin penalizar el porcentaje`() {
        val resumen = calcularResumenSemanalAdherencia(
            listOf(
                marca(EstadoAdherencia.CUMPLE),
                marca(EstadoAdherencia.LIBRE, fechaDia = "2026-12-19", tipoIngesta = "CENA"),
                marca(EstadoAdherencia.LIBRE, fechaDia = "2026-12-20", tipoIngesta = "COMIDA")
            )
        )

        assertEquals(2, resumen.libre)
        assertEquals(2, resumen.comidaLibre.usadas)
        assertEquals(EstadoComidaLibreSemanal.EXCEDIDA, resumen.comidaLibre.estado)
        assertEquals(100, resumen.porcentajeCumplimiento)
    }

    @Test
    fun `con dos previstas una libre aun deja otra disponible`() {
        val comidaLibre = calcularComidaLibreSemanal(
            marcas = listOf(marca(EstadoAdherencia.LIBRE)),
            previstas = 2
        )

        assertEquals(EstadoComidaLibreSemanal.DISPONIBLE, comidaLibre.estado)
        assertEquals(1, comidaLibre.usadas)
        assertEquals(2, comidaLibre.previstas)
        assertEquals(0, comidaLibre.extras)
    }
}
