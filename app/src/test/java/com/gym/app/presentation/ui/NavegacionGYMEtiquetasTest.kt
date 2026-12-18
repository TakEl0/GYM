/**
 * @file NavegacionGYMEtiquetasTest.kt
 * @brief Pruebas de las etiquetas de la barra de navegación inferior.
 */
package com.gym.app.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class NavegacionGYMEtiquetasTest
 * @brief Con seis destinos en un móvil estrecho, «Calendario» y «Comunidad»
 * salían cortados con puntos suspensivos. Las etiquetas de la barra deben
 * ser cortas y completas; el título completo se mantiene en la pantalla.
 */
class NavegacionGYMEtiquetasTest {

    @Test
    fun `las etiquetas de la barra caben completas en movil estrecho`() {
        DestinoGYM.entries.forEach { destino ->
            assertTrue(
                "La etiqueta '${destino.etiquetaBarra}' es demasiado larga",
                destino.etiquetaBarra.length <= 9
            )
            assertTrue(destino.etiquetaBarra.isNotBlank())
        }
    }

    @Test
    fun `agenda y social sustituyen a calendario y comunidad en la barra`() {
        assertEquals("Agenda", DestinoGYM.CALENDARIO.etiquetaBarra)
        assertEquals("Calendario", DestinoGYM.CALENDARIO.titulo)
        assertEquals("Social", DestinoGYM.COMUNIDAD.etiquetaBarra)
        assertEquals("Comunidad", DestinoGYM.COMUNIDAD.titulo)
    }

    @Test
    fun `las etiquetas de la barra son distintas entre si`() {
        val etiquetas = DestinoGYM.entries.map { it.etiquetaBarra }
        assertEquals(etiquetas.size, etiquetas.toSet().size)
    }
}
