/**
 * @file ComparacionEstructuralTest.kt
 * @brief Pruebas de la comparación estructural entre fotos de control.
 */
package com.gym.app.domain.usecase.evolucion

import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.IndicePuntoCorporal
import com.gym.app.domain.model.PuntoCorporal
import com.gym.app.domain.model.VistaFoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas con poses sintéticas de frente. */
class ComparacionEstructuralTest {

    /**
     * Pose de frente nivelada; [desnivelHombros] baja el hombro derecho
     * y [anchuraHombros] separa los hombros para simular cambios.
     */
    private fun pose(
        desnivelHombros: Double = 0.0,
        anchuraHombros: Double = 0.20,
        visibilidad: Double = 1.0
    ): FotogramaPose {
        val puntos = MutableList(33) { PuntoCorporal(0.5, 0.5, visibilidad = visibilidad) }
        fun poner(indice: IndicePuntoCorporal, x: Double, y: Double) {
            puntos[indice.indice] = PuntoCorporal(x, y, visibilidad = visibilidad)
        }
        poner(IndicePuntoCorporal.HOMBRO_IZQUIERDO, 0.5 - anchuraHombros / 2, 0.25)
        poner(
            IndicePuntoCorporal.HOMBRO_DERECHO,
            0.5 + anchuraHombros / 2,
            0.25 + desnivelHombros
        )
        poner(IndicePuntoCorporal.CADERA_IZQUIERDA, 0.44, 0.55)
        poner(IndicePuntoCorporal.CADERA_DERECHA, 0.56, 0.55)
        poner(IndicePuntoCorporal.RODILLA_IZQUIERDA, 0.44, 0.75)
        poner(IndicePuntoCorporal.RODILLA_DERECHA, 0.56, 0.75)
        poner(IndicePuntoCorporal.TOBILLO_IZQUIERDO, 0.44, 0.95)
        poner(IndicePuntoCorporal.TOBILLO_DERECHO, 0.56, 0.95)
        return FotogramaPose(instanteMs = 0L, puntos = puntos)
    }

    @Test
    fun `pose nivelada mide cero inclinaciones y proporcion hombros cadera`() {
        val analisis = ComparadorEstructural.analizar(pose())!!
        assertEquals(0.0, analisis.inclinacionHombrosGrados, 0.01)
        assertEquals(0.0, analisis.inclinacionCaderasGrados, 0.01)
        assertEquals(0.0, analisis.inclinacionTroncoGrados, 0.01)
        // Hombros 0,20 entre cadera 0,12.
        assertEquals(0.20 / 0.12, analisis.proporcionHombrosCadera!!, 0.01)
        assertEquals(0.0, analisis.diferenciaAlturaRodillasPct!!, 0.01)
    }

    @Test
    fun `sin visibilidad suficiente no se inventa analisis`() {
        assertNull(ComparadorEstructural.analizar(pose(visibilidad = 0.2)))
    }

    @Test
    fun `comparar detecta hombros mas nivelados y proporcion mayor`() {
        val antes = ComparadorEstructural.analizar(
            pose(desnivelHombros = 0.04, anchuraHombros = 0.18)
        )!!
        val despues = ComparadorEstructural.analizar(
            pose(desnivelHombros = 0.0, anchuraHombros = 0.22)
        )!!
        val comparacion = ComparadorEstructural.comparar(VistaFoto.FRENTE, antes, despues)
        assertTrue(comparacion.cambioHombrosGrados < -1.5)
        assertTrue(comparacion.cambioProporcionHombrosCadera!! > 0.05)
        assertTrue(comparacion.mensajes.any { it.contains("hombros") })
        // Siempre el aviso de encuadre, sin diagnóstico.
        assertTrue(comparacion.mensajes.any { it.contains("no un diagnóstico") })
    }

    @Test
    fun `sin cambios claros lo dice en vez de inventar progreso`() {
        val analisis = ComparadorEstructural.analizar(pose())!!
        val comparacion = ComparadorEstructural.comparar(
            VistaFoto.ESPALDA, analisis, analisis
        )
        assertEquals(0.0, comparacion.cambioHombrosGrados, 0.001)
        assertTrue(
            comparacion.mensajes.any { it.contains("Sin cambios estructurales claros") }
        )
    }
}
