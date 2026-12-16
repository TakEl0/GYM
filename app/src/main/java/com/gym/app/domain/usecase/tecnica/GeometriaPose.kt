/**
 * @file GeometriaPose.kt
 * @brief Cálculo de ángulos articulares a partir de puntos corporales.
 *
 * Geometría plana sobre la imagen (vista lateral recomendada): todo son
 * vectores 2D entre puntos de MediaPipe Pose. Sin dependencias de Android,
 * para poder probarlo con puntos sintéticos en tests unitarios.
 */
package com.gym.app.domain.usecase.tecnica

import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.IndicePuntoCorporal
import com.gym.app.domain.model.PuntoCorporal
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * @object GeometriaPose
 * @brief Ángulos y medidas derivados de un fotograma de pose.
 */
object GeometriaPose {

    /**
     * @brief Ángulo en grados (0..180) en el vértice [b] formado por a-b-c.
     * 180° es una línea recta (articulación extendida); valores menores,
     * articulación flexionada. Null si algún punto coincide con el vértice.
     */
    fun anguloGrados(a: PuntoCorporal, b: PuntoCorporal, c: PuntoCorporal): Double? {
        val v1x = a.x - b.x
        val v1y = a.y - b.y
        val v2x = c.x - b.x
        val v2y = c.y - b.y
        val n1 = sqrt(v1x * v1x + v1y * v1y)
        val n2 = sqrt(v2x * v2x + v2y * v2y)
        if (n1 == 0.0 || n2 == 0.0) return null
        val coseno = ((v1x * v2x + v1y * v2y) / (n1 * n2)).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(coseno))
    }

    /** Punto medio entre dos puntos corporales. */
    fun puntoMedio(a: PuntoCorporal, b: PuntoCorporal): PuntoCorporal = PuntoCorporal(
        x = (a.x + b.x) / 2.0,
        y = (a.y + b.y) / 2.0,
        z = (a.z + b.z) / 2.0,
        visibilidad = minOf(a.visibilidad, b.visibilidad)
    )

    /**
     * @brief Ángulo de rodilla del lado más visible: cadera-rodilla-tobillo.
     * En vista lateral un lado tapa al otro; se usa el de mayor visibilidad
     * media para no medir el lado oculto.
     */
    fun anguloRodilla(fotograma: FotogramaPose): Double? = anguloLadoMasVisible(
        fotograma,
        Triple(
            IndicePuntoCorporal.CADERA_IZQUIERDA,
            IndicePuntoCorporal.RODILLA_IZQUIERDA,
            IndicePuntoCorporal.TOBILLO_IZQUIERDO
        ),
        Triple(
            IndicePuntoCorporal.CADERA_DERECHA,
            IndicePuntoCorporal.RODILLA_DERECHA,
            IndicePuntoCorporal.TOBILLO_DERECHO
        )
    )

    /**
     * @brief Ángulo de cadera del lado más visible: hombro-cadera-rodilla.
     * 180° de pie y recto; baja al flexionar la cadera.
     */
    fun anguloCadera(fotograma: FotogramaPose): Double? = anguloLadoMasVisible(
        fotograma,
        Triple(
            IndicePuntoCorporal.HOMBRO_IZQUIERDO,
            IndicePuntoCorporal.CADERA_IZQUIERDA,
            IndicePuntoCorporal.RODILLA_IZQUIERDA
        ),
        Triple(
            IndicePuntoCorporal.HOMBRO_DERECHO,
            IndicePuntoCorporal.CADERA_DERECHA,
            IndicePuntoCorporal.RODILLA_DERECHA
        )
    )

    /**
     * @brief Ángulo de codo del lado más visible: hombro-codo-muñeca.
     * 180° brazo estirado; baja al flexionar.
     */
    fun anguloCodo(fotograma: FotogramaPose): Double? = anguloLadoMasVisible(
        fotograma,
        Triple(
            IndicePuntoCorporal.HOMBRO_IZQUIERDO,
            IndicePuntoCorporal.CODO_IZQUIERDO,
            IndicePuntoCorporal.MUNECA_IZQUIERDA
        ),
        Triple(
            IndicePuntoCorporal.HOMBRO_DERECHO,
            IndicePuntoCorporal.CODO_DERECHO,
            IndicePuntoCorporal.MUNECA_DERECHA
        )
    )

    /**
     * @brief Ángulo de hombro del lado más visible: cadera-hombro-codo.
     * 0° brazo pegado al cuerpo; sube al elevar el brazo.
     */
    fun anguloHombro(fotograma: FotogramaPose): Double? = anguloLadoMasVisible(
        fotograma,
        Triple(
            IndicePuntoCorporal.CADERA_IZQUIERDA,
            IndicePuntoCorporal.HOMBRO_IZQUIERDO,
            IndicePuntoCorporal.CODO_IZQUIERDO
        ),
        Triple(
            IndicePuntoCorporal.CADERA_DERECHA,
            IndicePuntoCorporal.HOMBRO_DERECHO,
            IndicePuntoCorporal.CODO_DERECHO
        )
    )

    /**
     * @brief Inclinación del tronco respecto a la vertical, en grados.
     * 0° es tronco vertical; crece al inclinarse hacia delante. Se calcula con
     * el punto medio de hombros y el de caderas, así vale en vista lateral y
     * frontal.
     */
    fun inclinacionTroncoGrados(fotograma: FotogramaPose): Double? {
        val hombros = puntoMedioSeguro(
            fotograma,
            IndicePuntoCorporal.HOMBRO_IZQUIERDO,
            IndicePuntoCorporal.HOMBRO_DERECHO
        ) ?: return null
        val caderas = puntoMedioSeguro(
            fotograma,
            IndicePuntoCorporal.CADERA_IZQUIERDA,
            IndicePuntoCorporal.CADERA_DERECHA
        ) ?: return null
        val dx = hombros.x - caderas.x
        val dy = caderas.y - hombros.y
        if (dx == 0.0 && dy == 0.0) return null
        return Math.toDegrees(atan2(kotlin.math.abs(dx), dy))
    }

    /**
     * @brief Altura de la cadera normalizada por la longitud de la pierna.
     * Sirve para detectar el ciclo de la repetición sin depender de la
     * distancia a la cámara: 0 es cadera a ras de tobillo y ~1 de pie.
     */
    fun alturaCaderaNormalizada(fotograma: FotogramaPose): Double? {
        val cadera = puntoMedioSeguro(
            fotograma,
            IndicePuntoCorporal.CADERA_IZQUIERDA,
            IndicePuntoCorporal.CADERA_DERECHA
        ) ?: return null
        val tobillo = puntoMedioSeguro(
            fotograma,
            IndicePuntoCorporal.TOBILLO_IZQUIERDO,
            IndicePuntoCorporal.TOBILLO_DERECHO
        ) ?: return null
        val rodilla = puntoMedioSeguro(
            fotograma,
            IndicePuntoCorporal.RODILLA_IZQUIERDA,
            IndicePuntoCorporal.RODILLA_DERECHA
        ) ?: return null
        val muslo = distancia(cadera, rodilla)
        val pantorrilla = distancia(rodilla, tobillo)
        val pierna = muslo + pantorrilla
        if (pierna == 0.0) return null
        // En imagen la y crece hacia abajo: altura = tobillo.y - cadera.y.
        return (tobillo.y - cadera.y) / pierna
    }

    /**
     * @brief Separación de rodillas frente a separación de tobillos (proporción).
     * 1.0 es rodillas tan separadas como los tobillos; por debajo, las
     * rodillas se juntan hacia dentro. Solo tiene sentido en vista frontal.
     */
    fun proporcionRodillasTobillos(fotograma: FotogramaPose): Double? {
        val rodillaIzq = fotograma.punto(IndicePuntoCorporal.RODILLA_IZQUIERDA) ?: return null
        val rodillaDer = fotograma.punto(IndicePuntoCorporal.RODILLA_DERECHA) ?: return null
        val tobilloIzq = fotograma.punto(IndicePuntoCorporal.TOBILLO_IZQUIERDO) ?: return null
        val tobilloDer = fotograma.punto(IndicePuntoCorporal.TOBILLO_DERECHO) ?: return null
        val separacionTobillos = kotlin.math.abs(tobilloIzq.x - tobilloDer.x)
        if (separacionTobillos < 0.02) return null
        return kotlin.math.abs(rodillaIzq.x - rodillaDer.x) / separacionTobillos
    }

    /** Distancia euclídea entre dos puntos en coordenadas normalizadas. */
    fun distancia(a: PuntoCorporal, b: PuntoCorporal): Double {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    private fun puntoMedioSeguro(
        fotograma: FotogramaPose,
        izquierdo: IndicePuntoCorporal,
        derecho: IndicePuntoCorporal
    ): PuntoCorporal? {
        val a = fotograma.punto(izquierdo) ?: return null
        val b = fotograma.punto(derecho) ?: return null
        return puntoMedio(a, b)
    }

    private fun anguloLadoMasVisible(
        fotograma: FotogramaPose,
        izquierdo: Triple<IndicePuntoCorporal, IndicePuntoCorporal, IndicePuntoCorporal>,
        derecho: Triple<IndicePuntoCorporal, IndicePuntoCorporal, IndicePuntoCorporal>
    ): Double? {
        fun visibilidadMedia(
            lado: Triple<IndicePuntoCorporal, IndicePuntoCorporal, IndicePuntoCorporal>
        ): Double = listOf(lado.first, lado.second, lado.third)
            .map { fotograma.punto(it)?.visibilidad ?: 0.0 }
            .average()

        val lado = if (visibilidadMedia(izquierdo) >= visibilidadMedia(derecho)) {
            izquierdo
        } else {
            derecho
        }
        val a = fotograma.punto(lado.first) ?: return null
        val b = fotograma.punto(lado.second) ?: return null
        val c = fotograma.punto(lado.third) ?: return null
        return anguloGrados(a, b, c)
    }
}
