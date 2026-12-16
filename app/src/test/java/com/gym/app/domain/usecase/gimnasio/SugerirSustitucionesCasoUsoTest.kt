/**
 * @file SugerirSustitucionesCasoUsoTest.kt
 * @brief Pruebas de la sustitución rápida de máquina ocupada: misma máquina
 * de otra marca libre primero, ejercicios similares ejecutables después, y
 * exclusión de máquinas no disponibles o ausentes del gimnasio.
 */
package com.gym.app.domain.usecase.gimnasio

import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.OpcionSustitucion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class SugerirSustitucionesCasoUsoTest
 * @brief Verifica el orden y los filtros de [SugerirSustitucionesCasoUso].
 */
class SugerirSustitucionesCasoUsoTest {

    private val casoUso = SugerirSustitucionesCasoUso()

    private val prensaOcupada = Maquina(
        id = "prensa-technogym",
        nombre = "Prensa de piernas 45º Technogym Artis",
        grupoMuscular = listOf("CUADRICEPS", "GLUTEO"),
        marca = "Technogym",
        modelo = "Artis Leg Press",
        ejerciciosPosibles = listOf("prensa-45", "prensa"),
        sinonimos = listOf("Prensa a 45º")
    )

    private val ejercicioPrensa = Ejercicio(
        id = "prensa-45",
        nombre = "Prensa a 45º",
        grupoMuscularPrincipal = "CUADRICEPS",
        grupoMuscularSecundario = "GLUTEO",
        maquinaId = "prensa-technogym"
    )

    @Test
    fun `misma maquina de otra marca libre va primero`() {
        val prensaOtraMarca = Maquina(
            id = "prensa-hammer",
            nombre = "Prensa de piernas Hammer Strength",
            grupoMuscular = listOf("CUADRICEPS", "GLUTEO"),
            marca = "Hammer Strength",
            ejerciciosPosibles = listOf("prensa-45")
        )
        val opciones = casoUso.ejecutar(
            ejercicioActual = ejercicioPrensa,
            maquinaActual = prensaOcupada,
            maquinasGimnasio = listOf(prensaOcupada, prensaOtraMarca),
            catalogoEjercicios = listOf(ejercicioPrensa)
        )
        assertEquals(1, opciones.size)
        val primera = opciones.first() as OpcionSustitucion.MismaMaquinaOtraMarca
        assertEquals("prensa-hammer", primera.maquina.id)
        assertTrue(primera.motivo.contains("Hammer Strength"))
    }

    @Test
    fun `no ofrece maquinas no disponibles ni la ocupada`() {
        val prensaEnReparacion = Maquina(
            id = "prensa-gym80",
            nombre = "Prensa de piernas gym80",
            grupoMuscular = listOf("CUADRICEPS"),
            disponible = false,
            marca = "gym80",
            ejerciciosPosibles = listOf("prensa-45")
        )
        val opciones = casoUso.ejecutar(
            ejercicioActual = ejercicioPrensa,
            maquinaActual = prensaOcupada,
            maquinasGimnasio = listOf(prensaOcupada, prensaEnReparacion),
            catalogoEjercicios = listOf(ejercicioPrensa)
        )
        assertTrue(opciones.isEmpty())
    }

    @Test
    fun `similares del mismo musculo ejecutables ya, tabla prensa primero`() {
        val hack = Maquina(
            id = "hack-technogym",
            nombre = "Sentadilla guiada Technogym Artis",
            grupoMuscular = listOf("CUADRICEPS", "GLUTEO"),
            marca = "Technogym",
            ejerciciosPosibles = listOf("sentadilla-guiada")
        )
        val catalogo = listOf(
            ejercicioPrensa,
            Ejercicio(
                id = "sentadilla-guiada",
                nombre = "Sentadilla guiada",
                grupoMuscularPrincipal = "CUADRICEPS",
                maquinaId = "hack-technogym"
            ),
            Ejercicio(
                id = "zancada-mancuernas",
                nombre = "Zancada con mancuernas",
                grupoMuscularPrincipal = "CUADRICEPS",
                equipamiento = Ejercicio.EQUIPAMIENTO_MANCUERNAS
            ),
            // Necesita la máquina ocupada: no debe ofrecerse.
            Ejercicio(
                id = "prensa-horizontal",
                nombre = "Prensa horizontal",
                grupoMuscularPrincipal = "CUADRICEPS",
                maquinaId = "prensa-technogym"
            ),
            // Su máquina no está en este gimnasio: no debe ofrecerse.
            Ejercicio(
                id = "extension-otra",
                nombre = "Extensión de cuádriceps",
                grupoMuscularPrincipal = "CUADRICEPS",
                maquinaId = "extension-que-no-esta"
            ),
            // Otro músculo: no debe ofrecerse.
            Ejercicio(
                id = "curl-biceps",
                nombre = "Curl de bíceps",
                grupoMuscularPrincipal = "BICEPS",
                equipamiento = Ejercicio.EQUIPAMIENTO_MANCUERNAS
            )
        )
        val opciones = casoUso.ejecutar(
            ejercicioActual = ejercicioPrensa,
            maquinaActual = prensaOcupada,
            maquinasGimnasio = listOf(prensaOcupada, hack),
            catalogoEjercicios = catalogo
        )
        val similares = opciones.filterIsInstance<OpcionSustitucion.EjercicioSimilar>()
        assertEquals(
            listOf("sentadilla-guiada", "zancada-mancuernas"),
            similares.map { it.ejercicio.id }
        )
        assertEquals("hack-technogym", similares.first().maquina?.id)
        assertEquals(null, similares.last().maquina)
    }

    @Test
    fun `excluye ejercicios que ya estan en la sesion`() {
        val catalogo = listOf(
            ejercicioPrensa,
            Ejercicio(
                id = "sentadilla-bulgara",
                nombre = "Sentadilla búlgara",
                grupoMuscularPrincipal = "CUADRICEPS",
                equipamiento = Ejercicio.EQUIPAMIENTO_MANCUERNAS
            )
        )
        val opciones = casoUso.ejecutar(
            ejercicioActual = ejercicioPrensa,
            maquinaActual = prensaOcupada,
            maquinasGimnasio = listOf(prensaOcupada),
            catalogoEjercicios = catalogo,
            ejerciciosEnSesionIds = setOf("prensa-45", "sentadilla-bulgara")
        )
        assertTrue(opciones.isEmpty())
    }

    @Test
    fun `sin maquina resuelta ofrece similares de peso libre`() {
        val ejercicio = Ejercicio(
            id = "jalon-pecho",
            nombre = "Jalón al pecho",
            grupoMuscularPrincipal = "ESPALDA"
        )
        val catalogo = listOf(
            ejercicio,
            Ejercicio(
                id = "remo-mancuerna",
                nombre = "Remo con mancuerna",
                grupoMuscularPrincipal = "ESPALDA",
                equipamiento = Ejercicio.EQUIPAMIENTO_MANCUERNAS
            )
        )
        val opciones = casoUso.ejecutar(
            ejercicioActual = ejercicio,
            maquinaActual = null,
            maquinasGimnasio = emptyList(),
            catalogoEjercicios = catalogo
        )
        assertEquals(1, opciones.size)
        val similar = opciones.first() as OpcionSustitucion.EjercicioSimilar
        assertEquals("remo-mancuerna", similar.ejercicio.id)
    }
}
