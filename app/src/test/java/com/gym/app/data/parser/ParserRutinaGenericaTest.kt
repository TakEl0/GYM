/**
 * @file ParserRutinaGenericaTest.kt
 * @brief Pruebas del parser genérico de rutinas en PDF (texto plano).
 */
package com.gym.app.data.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class ParserRutinaGenericaTest
 * @brief Verifica días, series x reps, rangos, peso, descanso y descarte
 * de líneas que no son ejercicios.
 */
class ParserRutinaGenericaTest {

    @Test
    fun `detecta dias y ejercicios con series por repeticiones`() {
        val texto = """
            Rutina de hipertrofia
            Lunes - Empuje
            Press banca 4x10 60 kg
            Press militar 3 x 12
            Miércoles
            Sentadilla 4 series de 8 repeticiones 80 kg descanso 2 min
            Peso muerto rumano 3x10-12 descanso 90 seg
        """.trimIndent()

        val borradores = ParserRutinaGenerica.parsear(texto)

        assertEquals(2, borradores.size)
        assertEquals("Lunes - Empuje", borradores[0].nombre)
        assertEquals(1, borradores[0].diaSemana)
        assertEquals(2, borradores[0].ejercicios.size)
        assertEquals("Press banca", borradores[0].ejercicios[0].nombre)
        assertEquals(4, borradores[0].ejercicios[0].series)
        assertEquals(10, borradores[0].ejercicios[0].repeticiones)
        assertEquals(60.0, borradores[0].ejercicios[0].pesoKg!!, 0.001)
        assertEquals(3, borradores[1].diaSemana)
        assertEquals(120, borradores[1].ejercicios[0].descansoSegundos)
        // Rango 10-12: objetivo alto.
        assertEquals(12, borradores[1].ejercicios[1].repeticiones)
        assertEquals(90, borradores[1].ejercicios[1].descansoSegundos)
    }

    @Test
    fun `sin cabeceras crea un unico borrador y descarta ruido`() {
        val texto = """
            Calentamiento 10 min en cinta
            1. Dominadas 4x8
            2) Remo con barra 4×10 50,5 kg
            Recuerda hidratarte
        """.trimIndent()

        val borradores = ParserRutinaGenerica.parsear(texto)

        assertEquals(1, borradores.size)
        assertEquals("Rutina importada", borradores[0].nombre)
        assertNull(borradores[0].diaSemana)
        assertEquals(listOf("Dominadas", "Remo con barra"), borradores[0].ejercicios.map { it.nombre })
        assertEquals(50.5, borradores[0].ejercicios[1].pesoKg!!, 0.001)
    }

    @Test
    fun `dia numerado y grupo muscular como cabecera`() {
        val texto = """
            Día 1
            Jalón al pecho 3x12
            Pierna
            Prensa 4x15
        """.trimIndent()

        val borradores = ParserRutinaGenerica.parsear(texto)

        assertEquals(2, borradores.size)
        assertEquals(1, borradores[0].diaSemana)
        assertEquals("Pierna", borradores[1].nombre)
        assertNull(borradores[1].diaSemana)
    }

    @Test
    fun `texto sin ejercicios devuelve vacio`() {
        assertTrue(ParserRutinaGenerica.parsear("Solo notas del entrenador").isEmpty())
        assertTrue(ParserRutinaGenerica.parsear("").isEmpty())
    }
}
