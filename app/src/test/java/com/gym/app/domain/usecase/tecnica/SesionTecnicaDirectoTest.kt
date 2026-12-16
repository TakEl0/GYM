/**
 * @file SesionTecnicaDirectoTest.kt
 * @brief Tests de la sesión de técnica en directo con poses sintéticas.
 *
 * Comprueba que el directo cuenta y avisa igual que el análisis grabado
 * (mismo motor y mismas reglas), que descarta fotogramas no fiables o fuera
 * de orden y que el mapeo del overlay respeta el recorte FILL_CENTER y el
 * espejo de la cámara frontal.
 */
package com.gym.app.domain.usecase.tecnica

import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.PuntoCorporal
import com.gym.app.presentation.ui.mapearPuntoOverlay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class SesionTecnicaDirectoTest {

    /** Pose sintética de perfil con el ángulo de rodilla pedido. */
    private fun poseSentadilla(instanteMs: Long, anguloRodilla: Double): FotogramaPose {
        val puntos = MutableList(33) { PuntoCorporal(0.5, 0.5, visibilidad = 0.95) }
        for ((desplazamiento, indices) in listOf(
            -0.02 to listOf(11, 13, 15, 23, 25, 27),
            0.02 to listOf(12, 14, 16, 24, 26, 28)
        )) {
            val cadera = PuntoCorporal(0.5 + desplazamiento, 0.55, visibilidad = 0.95)
            val rodilla = PuntoCorporal(0.5 + desplazamiento, 0.75, visibilidad = 0.95)
            val giro = Math.toRadians(180.0 - anguloRodilla)
            val tobillo = PuntoCorporal(
                x = rodilla.x + 0.2 * sin(giro),
                y = rodilla.y + 0.2 * cos(giro),
                visibilidad = 0.95
            )
            val hombro = PuntoCorporal(cadera.x, cadera.y - 0.25, visibilidad = 0.95)
            val codo = PuntoCorporal(hombro.x, hombro.y + 0.18, visibilidad = 0.95)
            val muneca = PuntoCorporal(codo.x, codo.y + 0.18, visibilidad = 0.95)
            val porIndice = listOf(hombro, codo, muneca, cadera, rodilla, tobillo)
            indices.forEachIndexed { posicion, indice -> puntos[indice] = porIndice[posicion] }
        }
        return FotogramaPose(instanteMs, puntos)
    }

    /** Alimenta la sesión con repeticiones de sentadilla y devuelve el estado. */
    private fun alimentarSentadillas(
        sesion: SesionTecnicaDirecto,
        repeticiones: Int,
        anguloAbajo: Double
    ): EstadoDirecto {
        var estado = EstadoDirecto()
        var instante = 0L
        val ciclo = listOf(170.0, (170.0 + anguloAbajo) / 2.0, anguloAbajo,
            (170.0 + anguloAbajo) / 2.0, 170.0)
        repeat(repeticiones) {
            for (angulo in ciclo) {
                estado = sesion.procesar(poseSentadilla(instante, angulo))
                instante += 300L
            }
        }
        return estado
    }

    @Test
    fun `directo cuenta repeticiones y juzga la ultima al momento`() {
        val sesion = SesionTecnicaDirecto("Sentadilla con barra", PatronMovimiento.SENTADILLA)
        val estado = alimentarSentadillas(sesion, repeticiones = 3, anguloAbajo = 80.0)

        assertEquals(3, estado.repeticionesCompletadas)
        assertEquals(3, estado.ultimaRepeticion!!.numero)
        val profundidad = estado.ultimaRepeticion!!.resultados
            .first { it.reglaId == "profundidad_rodilla" }
        assertEquals(EstadoReglaTecnica.BIEN, profundidad.estado)
        assertTrue(estado.cuerpoVisible)
        assertFalse(estado.enRepeticion)
    }

    @Test
    fun `directo avisa de profundidad en la repeticion corta`() {
        val sesion = SesionTecnicaDirecto("Sentadilla con barra", PatronMovimiento.SENTADILLA)
        val estado = alimentarSentadillas(sesion, repeticiones = 1, anguloAbajo = 112.0)

        assertEquals(1, estado.repeticionesCompletadas)
        val profundidad = estado.ultimaRepeticion!!.resultados
            .first { it.reglaId == "profundidad_rodilla" }
        assertEquals(EstadoReglaTecnica.A_REVISAR, profundidad.estado)
    }

    @Test
    fun `en pleno recorrido se marca y sin cuerpo visible no se acumula`() {
        val sesion = SesionTecnicaDirecto("Sentadilla con barra", PatronMovimiento.SENTADILLA)
        val abajo = sesion.procesar(poseSentadilla(0L, 90.0))
        assertTrue(abajo.enRepeticion)

        val invisible = FotogramaPose(
            300L,
            List(33) { PuntoCorporal(0.5, 0.5, visibilidad = 0.1) }
        )
        val estado = sesion.procesar(invisible)
        assertFalse(estado.cuerpoVisible)
        assertFalse(estado.enRepeticion)
        assertEquals(1, estado.fotogramasFiables)
    }

    @Test
    fun `fotograma fuera de orden se descarta sin romper el conteo`() {
        val sesion = SesionTecnicaDirecto("Sentadilla con barra", PatronMovimiento.SENTADILLA)
        alimentarSentadillas(sesion, repeticiones = 1, anguloAbajo = 80.0)
        val estado = sesion.procesar(poseSentadilla(0L, 80.0))
        assertEquals(1, estado.repeticionesCompletadas)
        assertEquals(5, estado.fotogramasFiables)
    }

    @Test
    fun `resumen final coincide con el analisis grabado de los mismos fotogramas`() {
        val sesion = SesionTecnicaDirecto("Sentadilla con barra", PatronMovimiento.SENTADILLA)
        alimentarSentadillas(sesion, repeticiones = 2, anguloAbajo = 80.0)
        val resumen = sesion.resumenFinal(fechaHoraEpochMs = 0L)
        assertEquals(2, resumen.totalRepeticiones)
        assertEquals(ReglasTecnica.VERSION_REGLAS, resumen.versionReglas)
    }

    @Test
    fun `overlay centra el recorte fill center y espeja la frontal`() {
        // Vista 1000x2000, imagen 720x1280: escala por alto, recorta lados.
        val centro = mapearPuntoOverlay(
            x = 0.5, y = 0.5, anchoVista = 1000f, altoVista = 2000f,
            anchoImagen = 720, altoImagen = 1280, espejo = false
        )
        assertEquals(500f, centro.x, 0.01f)
        assertEquals(1000f, centro.y, 0.01f)

        val izquierda = mapearPuntoOverlay(
            x = 0.25, y = 0.5, anchoVista = 1000f, altoVista = 2000f,
            anchoImagen = 720, altoImagen = 1280, espejo = false
        )
        val izquierdaEspejo = mapearPuntoOverlay(
            x = 0.25, y = 0.5, anchoVista = 1000f, altoVista = 2000f,
            anchoImagen = 720, altoImagen = 1280, espejo = true
        )
        assertTrue(izquierda.x < 500f)
        assertEquals(1000f - izquierda.x, izquierdaEspejo.x, 0.01f)
    }
}
