/**
 * @file PesoSerieCierreTest.kt
 * @brief Pruebas del campo de peso del diálogo de serie: la coma decimal
 * española no debe convertir «62,5» en 625 kg.
 */
package com.gym.app.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * @class PesoSerieCierreTest
 * @brief Verifica filtrado, interpretación y formato del peso de una serie.
 */
class PesoSerieCierreTest {

    @Test
    fun `la coma decimal se interpreta como decimal y no como miles`() {
        assertEquals(62.5, parsearPesoSerie("62,5") ?: 0.0, 0.001)
        assertEquals(62.5, parsearPesoSerie("62.5") ?: 0.0, 0.001)
        assertEquals(80.0, parsearPesoSerie("80") ?: 0.0, 0.001)
    }

    @Test
    fun `pesos imposibles o vacios no se guardan`() {
        assertNull(parsearPesoSerie(""))
        assertNull(parsearPesoSerie("0"))
        assertNull(parsearPesoSerie("0,0"))
        assertNull(parsearPesoSerie("6250"))
        assertNull(parsearPesoSerie("abc"))
    }

    @Test
    fun `el filtro deja un solo separador decimal`() {
        assertEquals("62,5", filtrarTextoPesoSerie("62,5"))
        assertEquals("62,5", filtrarTextoPesoSerie("6a2,5"))
        assertEquals("62,55", filtrarTextoPesoSerie("62,5.5"))
        assertEquals("625", filtrarTextoPesoSerie("625"))
    }

    @Test
    fun `el formato usa coma y se puede volver a leer`() {
        assertEquals("62,5", formatearKgEnVivo(62.5))
        assertEquals("80", formatearKgEnVivo(80.0))
        assertEquals(
            62.5,
            parsearPesoSerie(formatearKgEnVivo(62.5)) ?: 0.0,
            0.001
        )
    }
}
