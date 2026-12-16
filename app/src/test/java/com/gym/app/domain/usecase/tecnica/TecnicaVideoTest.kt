/**
 * @file TecnicaVideoTest.kt
 * @brief Tests del motor de técnica por vídeo con poses sintéticas.
 *
 * Se construyen fotogramas con ángulos conocidos (rodilla, cadera, codo) y se
 * comprueba el conteo de repeticiones y los avisos en varios patrones y en
 * el caso genérico, sin necesidad de vídeo real ni de MediaPipe.
 */
package com.gym.app.domain.usecase.tecnica

import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.PuntoCorporal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class TecnicaVideoTest {

    private val analizar = AnalizarTecnicaCasoUso()

    /**
     * Pose sintética de perfil con los ángulos pedidos. Ambos lados casi
     * coincidentes, como en una grabación lateral.
     */
    private fun pose(
        instanteMs: Long,
        anguloRodilla: Double = 175.0,
        anguloCadera: Double = 175.0,
        anguloCodo: Double = 170.0
    ): FotogramaPose {
        val puntos = MutableList(33) { PuntoCorporal(0.5, 0.5, visibilidad = 0.95) }
        for ((desplazamiento, indices) in listOf(
            -0.02 to listOf(11, 13, 15, 23, 25, 27),
            0.02 to listOf(12, 14, 16, 24, 26, 28)
        )) {
            val cadera = PuntoCorporal(0.5 + desplazamiento, 0.55, visibilidad = 0.95)
            val rodilla = PuntoCorporal(0.5 + desplazamiento, 0.75, visibilidad = 0.95)
            val giroRodilla = Math.toRadians(180.0 - anguloRodilla)
            val tobillo = PuntoCorporal(
                x = rodilla.x + 0.2 * sin(giroRodilla),
                y = rodilla.y + 0.2 * cos(giroRodilla),
                visibilidad = 0.95
            )
            val giroCadera = Math.toRadians(180.0 - anguloCadera)
            val hombro = PuntoCorporal(
                x = cadera.x + 0.25 * sin(giroCadera),
                y = cadera.y - 0.25 * cos(giroCadera),
                visibilidad = 0.95
            )
            val codo = PuntoCorporal(hombro.x, hombro.y + 0.18, visibilidad = 0.95)
            val giroCodo = Math.toRadians(180.0 - anguloCodo)
            val muneca = PuntoCorporal(
                x = codo.x + 0.18 * sin(giroCodo),
                y = codo.y + 0.18 * cos(giroCodo),
                visibilidad = 0.95
            )
            val porIndice = listOf(hombro, codo, muneca, cadera, rodilla, tobillo)
            indices.forEachIndexed { posicion, indice ->
                puntos[indice] = porIndice[posicion]
            }
        }
        return FotogramaPose(instanteMs, puntos)
    }

    /** Serie de repeticiones interpolando el ángulo principal de cada patrón. */
    private fun serie(
        repeticiones: Int,
        pasoMs: Long = 300L,
        posePara: (Long, Double) -> FotogramaPose,
        anguloArriba: Double,
        anguloAbajo: Double
    ): List<FotogramaPose> {
        val fotogramas = mutableListOf<FotogramaPose>()
        var instante = 0L
        val ciclo = listOf(
            anguloArriba,
            (anguloArriba + anguloAbajo) / 2.0,
            anguloAbajo,
            (anguloArriba + anguloAbajo) / 2.0,
            anguloArriba
        )
        repeat(repeticiones) {
            for (angulo in ciclo) {
                fotogramas += posePara(instante, angulo)
                instante += pasoMs
            }
        }
        return fotogramas
    }

    @Test
    fun `geometria calcula angulos conocidos`() {
        val fotograma = pose(0L, anguloRodilla = 90.0, anguloCadera = 90.0, anguloCodo = 90.0)
        assertEquals(90.0, GeometriaPose.anguloRodilla(fotograma)!!, 1.0)
        assertEquals(90.0, GeometriaPose.anguloCadera(fotograma)!!, 1.0)
        assertEquals(90.0, GeometriaPose.anguloCodo(fotograma)!!, 1.0)
    }

    @Test
    fun `sentadilla profunda cuenta repeticiones sin aviso de profundidad`() {
        val fotogramas = serie(3, posePara = { instante, rodilla ->
            pose(instante, anguloRodilla = rodilla, anguloCadera = rodilla + 10.0)
        }, anguloArriba = 170.0, anguloAbajo = 80.0)

        val resumen = analizar("Sentadilla con barra", PatronMovimiento.SENTADILLA, fotogramas, 0L)

        assertEquals(3, resumen.totalRepeticiones)
        val profundidad = resumen.repeticiones.first().resultados
            .first { it.reglaId == "profundidad_rodilla" }
        assertEquals(EstadoReglaTecnica.BIEN, profundidad.estado)
    }

    @Test
    fun `sentadilla corta avisa de profundidad`() {
        val fotogramas = serie(2, posePara = { instante, rodilla ->
            pose(instante, anguloRodilla = rodilla, anguloCadera = 160.0)
        }, anguloArriba = 170.0, anguloAbajo = 112.0)

        val resumen = analizar("Sentadilla", PatronMovimiento.SENTADILLA, fotogramas, 0L)

        assertEquals(2, resumen.totalRepeticiones)
        assertTrue(
            resumen.repeticiones.all { rep ->
                rep.resultados.first { it.reglaId == "profundidad_rodilla" }.estado ==
                    EstadoReglaTecnica.A_REVISAR
            }
        )
    }

    @Test
    fun `peso muerto cuenta por la cadera y juzga la bisagra`() {
        val fotogramas = serie(4, posePara = { instante, cadera ->
            pose(instante, anguloRodilla = 150.0, anguloCadera = cadera)
        }, anguloArriba = 175.0, anguloAbajo = 95.0)

        val resumen = analizar("Peso muerto rumano", PatronMovimiento.BISAGRA, fotogramas, 0L)

        assertEquals(4, resumen.totalRepeticiones)
        val bisagra = resumen.repeticiones.first().resultados
            .first { it.reglaId == "bisagra_cadera" }
        assertEquals(EstadoReglaTecnica.BIEN, bisagra.estado)
    }

    @Test
    fun `press banca cuenta por el codo como empuje horizontal`() {
        val fotogramas = serie(5, posePara = { instante, codo ->
            pose(instante, anguloCodo = codo)
        }, anguloArriba = 170.0, anguloAbajo = 80.0)

        val resumen = analizar(
            "Press banca", PatronMovimiento.EMPUJE_HORIZONTAL, fotogramas, 0L
        )

        assertEquals(5, resumen.totalRepeticiones)
        assertEquals(0, resumen.totalAvisos)
    }

    @Test
    fun `curl de biceps es aislamiento de brazo y mide el recorrido`() {
        val fotogramas = serie(3, posePara = { instante, codo ->
            pose(instante, anguloCodo = codo)
        }, anguloArriba = 170.0, anguloAbajo = 40.0)

        val resumen = analizar(
            "Curl de bíceps con barra", PatronMovimiento.AISLAMIENTO_BRAZO,
            fotogramas, 0L
        )

        assertEquals(3, resumen.totalRepeticiones)
        val recorrido = resumen.repeticiones.first().resultados
            .first { it.reglaId == "amplitud_principal" }
        assertEquals(EstadoReglaTecnica.BIEN, recorrido.estado)
    }

    @Test
    fun `ejercicio desconocido usa reglas generales sin inventar tecnica`() {
        val fotogramas = serie(2, pasoMs = 200L, posePara = { instante, cadera ->
            pose(instante, anguloCadera = cadera)
        }, anguloArriba = 170.0, anguloAbajo = 100.0)

        val resumen = analizar(
            "Ejercicio raro de mi entrenador", PatronMovimiento.GENERAL,
            fotogramas, 0L
        )

        assertEquals(2, resumen.totalRepeticiones)
        val ids = resumen.repeticiones.first().resultados.map { it.reglaId }
        assertEquals(
            listOf("tronco_maximo", "tempo_repeticion", "amplitud_principal"), ids
        )
        // Repeticiones rápidas: el tempo general debe avisar.
        val tempo = resumen.repeticiones.first().resultados
            .first { it.reglaId == "tempo_repeticion" }
        assertEquals(EstadoReglaTecnica.A_REVISAR, tempo.estado)
    }

    @Test
    fun `sin pose fiable no se inventan repeticiones`() {
        val fotogramas = listOf(
            FotogramaPose(0L, List(33) { PuntoCorporal(0.5, 0.5, visibilidad = 0.1) })
        )
        val resumen = analizar("Sentadilla", PatronMovimiento.SENTADILLA, fotogramas, 0L)
        assertEquals(0, resumen.totalRepeticiones)
        assertTrue(resumen.notaGeneral.contains("No se ha visto"))
    }

    @Test
    fun `clasificador mapea ejercicios de todos los patrones`() {
        val casos = mapOf(
            "Sentadilla guiada" to PatronMovimiento.SENTADILLA,
            "Peso muerto convencional" to PatronMovimiento.BISAGRA,
            "Press banca con mancuernas" to PatronMovimiento.EMPUJE_HORIZONTAL,
            "Press militar sentado" to PatronMovimiento.EMPUJE_VERTICAL,
            "Remo sentado en polea" to PatronMovimiento.TIRON_HORIZONTAL,
            "Jalón al pecho" to PatronMovimiento.TIRON_VERTICAL,
            "Dominadas" to PatronMovimiento.TIRON_VERTICAL,
            "Zancada búlgara" to PatronMovimiento.ZANCADA_UNILATERAL,
            "Curl martillo" to PatronMovimiento.AISLAMIENTO_BRAZO,
            "Extensión de cuádriceps" to PatronMovimiento.AISLAMIENTO_PIERNA,
            "Plancha abdominal" to PatronMovimiento.CORE,
            "Ejercicio inventado XYZ" to PatronMovimiento.GENERAL
        )
        for ((nombre, patronEsperado) in casos) {
            assertEquals(
                nombre, patronEsperado,
                ClasificadorPatronMovimiento.clasificarPorNombre(nombre)
            )
        }
    }

    @Test
    fun `todos los patrones tienen configuracion y reglas`() {
        for (patron in PatronMovimiento.entries) {
            val configuracion = ReglasTecnica.configuracion(patron)
            assertTrue(patron.name, configuracion.reglas.isNotEmpty())
            assertTrue(
                patron.name,
                configuracion.umbralBajoGrados < configuracion.umbralAltoGrados
            )
        }
    }
}
