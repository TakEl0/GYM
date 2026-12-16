/**
 * @file AnalizarTecnicaCasoUso.kt
 * @brief Motor de análisis de técnica: conteo de repeticiones y reglas.
 *
 * Genérico para cualquier ejercicio: la articulación principal del patrón
 * marca el ciclo (histéresis entre umbral alto y bajo), y cada repetición se
 * juzga con las reglas del patrón. Sin dependencias de Android: entra una
 * lista de fotogramas de pose y sale un [ResumenTecnicaSerie], así se prueba
 * con puntos sintéticos y el detector (MediaPipe) queda tras una interfaz.
 */
package com.gym.app.domain.usecase.tecnica

import com.gym.app.domain.model.ArticulacionPrincipal
import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.ReglaTecnica
import com.gym.app.domain.model.RepeticionTecnica
import com.gym.app.domain.model.ResultadoReglaTecnica
import com.gym.app.domain.model.ResumenTecnicaSerie
import java.util.UUID
import kotlin.math.roundToInt

/**
 * @class AnalizarTecnicaCasoUso
 * @brief Analiza una serie grabada a partir de sus fotogramas de pose.
 */
class AnalizarTecnicaCasoUso {

    /** Medidas de un fotograma ya calculadas. */
    private data class MedidasFotograma(
        val instanteMs: Long,
        val anguloPrincipal: Double,
        val anguloRodilla: Double?,
        val anguloCadera: Double?,
        val anguloCodo: Double?,
        val inclinacionTronco: Double?,
        val proporcionRodillas: Double?
    )

    /**
     * @brief Analiza los fotogramas de una serie.
     * @param ejercicioNombre Nombre del ejercicio, tal cual en el catálogo.
     * @param patron Patrón con cuyas reglas se juzga.
     * @param fotogramas Pose por fotograma, en orden temporal.
     * @param fechaHoraEpochMs Cuándo se hace el análisis (inyectable en tests).
     * @return Resumen con repeticiones contadas y avisos por regla. Si no se
     * detecta ninguna repetición, el resumen lo dice en claro en la nota.
     */
    operator fun invoke(
        ejercicioNombre: String,
        patron: PatronMovimiento,
        fotogramas: List<FotogramaPose>,
        fechaHoraEpochMs: Long = System.currentTimeMillis()
    ): ResumenTecnicaSerie {
        val configuracion = ReglasTecnica.configuracion(patron)
        val medidas = fotogramas
            .filter { it.esFiable }
            .sortedBy { it.instanteMs }
            .mapNotNull { fotograma ->
                val principal = anguloPrincipal(fotograma, configuracion.articulacionPrincipal)
                    ?: return@mapNotNull null
                MedidasFotograma(
                    instanteMs = fotograma.instanteMs,
                    anguloPrincipal = principal,
                    anguloRodilla = GeometriaPose.anguloRodilla(fotograma),
                    anguloCadera = GeometriaPose.anguloCadera(fotograma),
                    anguloCodo = GeometriaPose.anguloCodo(fotograma),
                    inclinacionTronco = GeometriaPose.inclinacionTroncoGrados(fotograma),
                    proporcionRodillas = GeometriaPose.proporcionRodillasTobillos(fotograma)
                )
            }

        val repeticiones = detectarRepeticiones(medidas, configuracion)
            .mapIndexed { indice, tramo ->
                evaluarRepeticion(indice + 1, tramo, configuracion)
            }

        return ResumenTecnicaSerie(
            id = UUID.randomUUID().toString(),
            ejercicioNombre = ejercicioNombre,
            patron = patron,
            fechaHoraEpochMs = fechaHoraEpochMs,
            repeticiones = repeticiones,
            fotogramasAnalizados = medidas.size,
            versionReglas = ReglasTecnica.VERSION_REGLAS,
            notaGeneral = notaGeneral(repeticiones, medidas.size)
        )
    }

    /**
     * @brief Detecta repeticiones por histéresis sobre el ángulo principal.
     * Empieza al bajar del umbral alto, cuenta solo si se alcanza el umbral
     * bajo y termina al volver a superar el alto. Suaviza con media móvil de
     * 3 para que el ruido del detector no cuente repeticiones falsas.
     */
    private fun detectarRepeticiones(
        medidas: List<MedidasFotograma>,
        configuracion: ConfiguracionPatron
    ): List<List<MedidasFotograma>> {
        if (medidas.size < 3) return emptyList()
        val suavizado = medidas.indices.map { i ->
            val ventana = medidas.subList(
                maxOf(0, i - 1), minOf(medidas.size, i + 2)
            )
            ventana.map { it.anguloPrincipal }.average()
        }

        val tramos = mutableListOf<List<MedidasFotograma>>()
        var inicio: Int? = null
        var alcanzoBajo = false
        for (i in medidas.indices) {
            val angulo = suavizado[i]
            val enRepeticion = inicio
            if (enRepeticion == null) {
                if (angulo < configuracion.umbralAltoGrados) {
                    inicio = i
                    alcanzoBajo = angulo <= configuracion.umbralBajoGrados
                }
            } else {
                if (angulo <= configuracion.umbralBajoGrados) alcanzoBajo = true
                if (angulo >= configuracion.umbralAltoGrados) {
                    val tramo = medidas.subList(enRepeticion, i + 1)
                    val duracion = tramo.last().instanteMs - tramo.first().instanteMs
                    if (alcanzoBajo && duracion >= DURACION_MINIMA_REPETICION_MS) {
                        tramos += tramo
                    }
                    inicio = null
                    alcanzoBajo = false
                }
            }
        }
        return tramos
    }

    /** Evalúa las reglas del patrón sobre el tramo de una repetición. */
    private fun evaluarRepeticion(
        numero: Int,
        tramo: List<MedidasFotograma>,
        configuracion: ConfiguracionPatron
    ): RepeticionTecnica {
        val principalMinimo = tramo.minOf { it.anguloPrincipal }
        val principalMaximo = tramo.maxOf { it.anguloPrincipal }
        val troncoMaximo = tramo.mapNotNull { it.inclinacionTronco }.maxOrNull()
        val duracion = tramo.last().instanteMs - tramo.first().instanteMs

        val resultados = configuracion.reglas.map { regla ->
            val valor = valorParaRegla(regla, tramo, principalMinimo, principalMaximo, duracion)
            evaluarRegla(regla, valor)
        }

        return RepeticionTecnica(
            numero = numero,
            instanteInicioMs = tramo.first().instanteMs,
            instanteFinMs = tramo.last().instanteMs,
            anguloPrincipalMinimoGrados = principalMinimo,
            anguloPrincipalMaximoGrados = principalMaximo,
            inclinacionTroncoMaximaGrados = troncoMaximo,
            duracionMs = duracion,
            resultados = resultados
        )
    }

    /** Extrae la medición que juzga cada regla, por su identificador. */
    private fun valorParaRegla(
        regla: ReglaTecnica,
        tramo: List<MedidasFotograma>,
        principalMinimo: Double,
        principalMaximo: Double,
        duracionMs: Long
    ): Double? = when (regla.id) {
        "profundidad_rodilla" -> tramo.mapNotNull { it.anguloRodilla }.minOrNull()
        "bisagra_cadera" -> tramo.mapNotNull { it.anguloCadera }.minOrNull()
        "rodilla_minima" -> tramo.mapNotNull { it.anguloRodilla }.minOrNull()
        "codo_minimo" -> tramo.mapNotNull { it.anguloCodo }.minOrNull()
        "codo_maximo" -> tramo.mapNotNull { it.anguloCodo }.maxOrNull()
        "tronco_maximo" -> tramo.mapNotNull { it.inclinacionTronco }.maxOrNull()
        "rodillas_dentro" -> tramo.mapNotNull { it.proporcionRodillas }.minOrNull()
        "amplitud_principal" -> principalMaximo - principalMinimo
        "tempo_repeticion" -> duracionMs.toDouble()
        else -> null
    }

    /** Compara el valor medido con los umbrales y redacta el aviso. */
    private fun evaluarRegla(regla: ReglaTecnica, valor: Double?): ResultadoReglaTecnica {
        if (valor == null) {
            return ResultadoReglaTecnica(
                reglaId = regla.id,
                estado = EstadoReglaTecnica.SIN_DATOS,
                valorMedido = null,
                mensaje = "${regla.titulo}: no se ha podido medir en este vídeo."
            )
        }
        val fueraDeRango = (regla.umbralMinimo != null && valor < regla.umbralMinimo) ||
            (regla.umbralMaximo != null && valor > regla.umbralMaximo)
        val valorTexto = if (regla.unidad == "°") {
            "${valor.roundToInt()}°"
        } else if (regla.unidad == " ms") {
            "${(valor / 1000.0).let { "%.1f".format(it) }} s"
        } else {
            "%.2f".format(valor)
        }
        return if (fueraDeRango) {
            ResultadoReglaTecnica(
                reglaId = regla.id,
                estado = EstadoReglaTecnica.A_REVISAR,
                valorMedido = valor,
                mensaje = "${regla.titulo}: $valorTexto. ${regla.explicacion}"
            )
        } else {
            ResultadoReglaTecnica(
                reglaId = regla.id,
                estado = EstadoReglaTecnica.BIEN,
                valorMedido = valor,
                mensaje = "${regla.titulo}: $valorTexto, bien."
            )
        }
    }

    /** Ángulo de la articulación principal del patrón en un fotograma. */
    private fun anguloPrincipal(
        fotograma: FotogramaPose,
        articulacion: ArticulacionPrincipal
    ): Double? = when (articulacion) {
        ArticulacionPrincipal.RODILLA -> GeometriaPose.anguloRodilla(fotograma)
        ArticulacionPrincipal.CADERA -> GeometriaPose.anguloCadera(fotograma)
        ArticulacionPrincipal.CODO -> GeometriaPose.anguloCodo(fotograma)
        ArticulacionPrincipal.HOMBRO -> GeometriaPose.anguloHombro(fotograma)
    }

    /** Nota general en una frase, honesta si no se ha podido contar nada. */
    private fun notaGeneral(
        repeticiones: List<RepeticionTecnica>,
        fotogramasFiables: Int
    ): String = when {
        fotogramasFiables == 0 ->
            "No se ha visto el cuerpo con claridad en el vídeo. Graba de lado, " +
                "con todo el cuerpo en cuadro y buena luz."
        repeticiones.isEmpty() ->
            "No se ha contado ninguna repetición completa. Graba de lado, con " +
                "todo el cuerpo en cuadro, y completa el recorrido."
        else -> {
            val avisos = repeticiones.sumOf { rep ->
                rep.resultados.count { it.estado == EstadoReglaTecnica.A_REVISAR }
            }
            if (avisos == 0) {
                "${repeticiones.size} repeticiones contadas y sin avisos de técnica."
            } else {
                "${repeticiones.size} repeticiones contadas, con $avisos aviso(s) " +
                    "a revisar en el detalle."
            }
        }
    }

    companion object {
        /** Duración mínima para que un ciclo cuente como repetición. */
        const val DURACION_MINIMA_REPETICION_MS: Long = 400L
    }
}
