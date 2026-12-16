/**
 * @file ComparacionEstructural.kt
 * @brief Comparación estructural entre dos fotos de control de evolución.
 *
 * Es medición geométrica sobre los 33 puntos corporales que detecta
 * MediaPipe Pose en el móvil, no un diagnóstico: inclinación de hombros
 * y caderas, inclinación del tronco, proporción hombros/cadera y
 * simetría de alturas. La postura, la luz y la distancia a la cámara
 * influyen, así que la app enseña lo medido y su cambio, sin dictaminar
 * salud ni «buena/mala postura» como criterio médico.
 */
package com.gym.app.domain.usecase.evolucion

import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.IndicePuntoCorporal
import com.gym.app.domain.model.PuntoCorporal
import com.gym.app.domain.model.VistaFoto
import com.gym.app.domain.usecase.tecnica.GeometriaPose
import kotlin.math.abs
import kotlin.math.atan2

/**
 * @data class AnalisisEstructuralFoto
 * @brief Medidas estructurales de una foto de control.
 * @param inclinacionHombrosGrados Desnivel de la línea de hombros
 * respecto a la horizontal (0° = nivelados).
 * @param inclinacionCaderasGrados Desnivel de la línea de caderas.
 * @param inclinacionTroncoGrados Tronco respecto a la vertical.
 * @param proporcionHombrosCadera Anchura de hombros entre anchura de
 * cadera en la imagen; solo comparable con misma vista y distancia.
 * @param diferenciaAlturaRodillasPct Diferencia de altura entre
 * rodillas como % de la longitud del tronco.
 * @param diferenciaAlturaHombrosPct Diferencia de altura entre hombros
 * como % de la longitud del tronco.
 * @param confianzaMedia Confianza media (0..1) de los puntos usados.
 */
data class AnalisisEstructuralFoto(
    val inclinacionHombrosGrados: Double,
    val inclinacionCaderasGrados: Double,
    val inclinacionTroncoGrados: Double,
    val proporcionHombrosCadera: Double?,
    val diferenciaAlturaRodillasPct: Double?,
    val diferenciaAlturaHombrosPct: Double,
    val confianzaMedia: Double
)

/**
 * @data class ComparacionEstructural
 * @brief Antes/después estructural de la misma vista.
 * Los cambios son «después − antes»; en inclinaciones, bajar hacia 0°
 * es acercarse a nivelado/vertical en la foto, nada más.
 */
data class ComparacionEstructural(
    val vista: VistaFoto,
    val antes: AnalisisEstructuralFoto,
    val despues: AnalisisEstructuralFoto,
    val mensajes: List<String>
) {
    /** Cambio de inclinación de hombros en grados. */
    val cambioHombrosGrados: Double
        get() = despues.inclinacionHombrosGrados - antes.inclinacionHombrosGrados

    /** Cambio de inclinación de caderas en grados. */
    val cambioCaderasGrados: Double
        get() = despues.inclinacionCaderasGrados - antes.inclinacionCaderasGrados

    /** Cambio de inclinación del tronco en grados. */
    val cambioTroncoGrados: Double
        get() = despues.inclinacionTroncoGrados - antes.inclinacionTroncoGrados

    /** Cambio de la proporción hombros/cadera, si se pudo medir en ambas. */
    val cambioProporcionHombrosCadera: Double?
        get() {
            val a = antes.proporcionHombrosCadera ?: return null
            val b = despues.proporcionHombrosCadera ?: return null
            return b - a
        }
}

/**
 * @object ComparadorEstructural
 * @brief Calcula el análisis de una foto y la comparación entre dos.
 */
object ComparadorEstructural {

    /**
     * @brief Analiza una pose detectada en una foto de control.
     * @return Las medidas, o null si los puntos clave no se ven con
     * confianza suficiente: sin datos no se inventa ninguna cifra.
     */
    fun analizar(fotograma: FotogramaPose): AnalisisEstructuralFoto? {
        if (!fotograma.esFiable) return null
        val hombroIzq = fotograma.punto(IndicePuntoCorporal.HOMBRO_IZQUIERDO) ?: return null
        val hombroDer = fotograma.punto(IndicePuntoCorporal.HOMBRO_DERECHO) ?: return null
        val caderaIzq = fotograma.punto(IndicePuntoCorporal.CADERA_IZQUIERDA) ?: return null
        val caderaDer = fotograma.punto(IndicePuntoCorporal.CADERA_DERECHA) ?: return null
        val rodillaIzq = fotograma.punto(IndicePuntoCorporal.RODILLA_IZQUIERDA)
        val rodillaDer = fotograma.punto(IndicePuntoCorporal.RODILLA_DERECHA)

        val centroHombros = GeometriaPose.puntoMedio(hombroIzq, hombroDer)
        val centroCaderas = GeometriaPose.puntoMedio(caderaIzq, caderaDer)
        val longitudTronco = GeometriaPose.distancia(centroHombros, centroCaderas)
        if (longitudTronco <= 0.0) return null

        val anchuraHombros = GeometriaPose.distancia(hombroIzq, hombroDer)
        val anchuraCadera = GeometriaPose.distancia(caderaIzq, caderaDer)
        val proporcion = if (anchuraCadera >= 0.02) anchuraHombros / anchuraCadera else null

        val diferenciaRodillas = if (rodillaIzq != null && rodillaDer != null) {
            abs(rodillaIzq.y - rodillaDer.y) / longitudTronco * 100.0
        } else {
            null
        }
        val confianza = listOf(hombroIzq, hombroDer, caderaIzq, caderaDer)
            .map { it.visibilidad }
            .average()

        return AnalisisEstructuralFoto(
            inclinacionHombrosGrados = inclinacionLineaGrados(hombroIzq, hombroDer),
            inclinacionCaderasGrados = inclinacionLineaGrados(caderaIzq, caderaDer),
            inclinacionTroncoGrados = GeometriaPose.inclinacionTroncoGrados(fotograma) ?: 0.0,
            proporcionHombrosCadera = proporcion,
            diferenciaAlturaRodillasPct = diferenciaRodillas,
            diferenciaAlturaHombrosPct =
                abs(hombroIzq.y - hombroDer.y) / longitudTronco * 100.0,
            confianzaMedia = confianza
        )
    }

    /**
     * @brief Compara dos análisis de la misma vista con mensajes en llano.
     * Solo se comenta un cambio si supera el ruido típico de postura y
     * encuadre (1,5° en inclinaciones, 0,05 en la proporción).
     */
    fun comparar(
        vista: VistaFoto,
        antes: AnalisisEstructuralFoto,
        despues: AnalisisEstructuralFoto
    ): ComparacionEstructural {
        val mensajes = mutableListOf<String>()
        mensajes += mensajeInclinacion(
            "hombros", antes.inclinacionHombrosGrados, despues.inclinacionHombrosGrados
        )
        mensajes += mensajeInclinacion(
            "caderas", antes.inclinacionCaderasGrados, despues.inclinacionCaderasGrados
        )
        mensajes += mensajeInclinacion(
            "tronco", antes.inclinacionTroncoGrados, despues.inclinacionTroncoGrados,
            referencia = "vertical"
        )
        val cambioProporcion = if (
            antes.proporcionHombrosCadera != null && despues.proporcionHombrosCadera != null
        ) {
            despues.proporcionHombrosCadera - antes.proporcionHombrosCadera
        } else {
            null
        }
        if (cambioProporcion != null && abs(cambioProporcion) >= 0.05) {
            mensajes += if (cambioProporcion > 0) {
                "La proporción hombros/cadera en la foto sube: hombros " +
                    "relativamente más anchos que la cadera que en el control anterior."
            } else {
                "La proporción hombros/cadera en la foto baja frente al " +
                    "control anterior."
            }
        }
        if (mensajes.isEmpty()) {
            mensajes += "Sin cambios estructurales claros entre controles: " +
                "las medidas salen prácticamente iguales."
        }
        mensajes += "Ojo: postura, distancia y ángulo de la cámara mueven " +
            "estas cifras. Compara fotos con la misma postura y encuadre; " +
            "es una medición visual, no un diagnóstico."
        return ComparacionEstructural(
            vista = vista,
            antes = antes,
            despues = despues,
            mensajes = mensajes
        )
    }

    /** Desnivel de la línea a-b respecto a la horizontal, en grados (0..90). */
    private fun inclinacionLineaGrados(a: PuntoCorporal, b: PuntoCorporal): Double {
        val dx = abs(b.x - a.x)
        val dy = abs(b.y - a.y)
        if (dx == 0.0 && dy == 0.0) return 0.0
        return Math.toDegrees(atan2(dy, dx))
    }

    private fun mensajeInclinacion(
        nombre: String,
        antes: Double,
        despues: Double,
        referencia: String = "nivelado"
    ): List<String> {
        val cambio = despues - antes
        if (abs(cambio) < 1.5) return emptyList()
        return listOf(
            if (cambio < 0) {
                "La inclinación de $nombre baja ${formatear(abs(cambio))}°: " +
                    "en la foto sale más $referencia que antes."
            } else {
                "La inclinación de $nombre sube ${formatear(cambio)}° " +
                    "frente al control anterior."
            }
        )
    }

    private fun formatear(valor: Double): String =
        String.format(java.util.Locale.getDefault(), "%.1f", valor)
}
