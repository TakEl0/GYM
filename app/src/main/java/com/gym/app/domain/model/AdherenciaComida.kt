/**
 * @file AdherenciaComida.kt
 * @brief Estado de adherencia de una comida al plan: cumple, libre o no cumple.
 */
package com.gym.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** Cómo ha ido una comida respecto al plan del día. */
enum class EstadoAdherencia {
    /** La comida sigue el plan. */
    CUMPLE,

    /** Comida libre prevista (no penaliza la adherencia). */
    LIBRE,

    /** La comida se sale del plan sin ser la libre. */
    NO_CUMPLE
}

/**
 * Registro de adherencia de una toma concreta de un día.
 *
 * @property fechaDia Día en formato ISO `yyyy-MM-dd`.
 * @property tipoIngesta Tipo de toma (DESAYUNO, COMIDA, CENA...).
 * @property estado Estado de adherencia marcado.
 * @property nota Nota opcional del usuario.
 */
data class AdherenciaComida(
    val fechaDia: String,
    val tipoIngesta: String,
    val estado: EstadoAdherencia,
    val nota: String? = null
)

/**
 * Tomas fijas que se muestran para marcar adherencia aunque no haya dieta o
 * plan importado. Usan los mismos tipos de ingesta que el plan (el almuerzo es
 * [Toma.TIPO_MEDIA_MAÑANA]), así las marcas guardadas valen igual si luego se
 * importa una dieta.
 */
val TIPOS_TOMA_FIJOS_ADHERENCIA: List<String> = listOf(
    Toma.TIPO_DESAYUNO,
    Toma.TIPO_MEDIA_MAÑANA,
    Toma.TIPO_COMIDA,
    Toma.TIPO_MERIENDA,
    Toma.TIPO_CENA
)

/**
 * Resumen de adherencia de una semana (lunes a domingo).
 *
 * El porcentaje de cumplimiento se calcula como
 * `cumple / (cumple + noCumple)`: las comidas libres se cuentan aparte y no
 * penalizan, porque son parte prevista del plan. Si no hay ninguna marca que
 * cuente para el porcentaje (semana sin marcas o solo con libres),
 * [porcentajeCumplimiento] es null para no mostrar un porcentaje engañoso.
 *
 * @property cumple Número de tomas marcadas como que cumplen en la semana.
 * @property libre Número de tomas marcadas como comida libre en la semana.
 * @property noCumple Número de tomas marcadas como que no cumplen en la semana.
 * @property porcentajeCumplimiento Porcentaje entero de cumplimiento (0-100),
 * o null si aún no hay marcas que cuenten.
 */
data class ResumenSemanalAdherencia(
    val cumple: Int = 0,
    val libre: Int = 0,
    val noCumple: Int = 0,
    val porcentajeCumplimiento: Int? = null
) {
    /** Total de tomas marcadas en la semana, sea cual sea su estado. */
    val totalMarcas: Int get() = cumple + libre + noCumple
}

/**
 * @brief Calcula el [ResumenSemanalAdherencia] a partir de las marcas de la semana.
 *
 * Denominador del porcentaje: solo las marcas que cumplen o no cumplen. Las
 * libres quedan fuera del cálculo (ni suman ni restan) y se muestran aparte.
 *
 * @param marcas Marcas de adherencia del rango semanal (lunes a domingo).
 * @return Conteos por estado y porcentaje de cumplimiento, o null en el
 * porcentaje si no hay marcas que cuenten.
 */
fun calcularResumenSemanalAdherencia(
    marcas: List<AdherenciaComida>
): ResumenSemanalAdherencia {
    val cumple = marcas.count { it.estado == EstadoAdherencia.CUMPLE }
    val libre = marcas.count { it.estado == EstadoAdherencia.LIBRE }
    val noCumple = marcas.count { it.estado == EstadoAdherencia.NO_CUMPLE }
    val marcasQueCuentan = cumple + noCumple
    val porcentaje = if (marcasQueCuentan == 0) {
        null
    } else {
        (cumple * 100.0 / marcasQueCuentan).roundToInt()
    }
    return ResumenSemanalAdherencia(
        cumple = cumple,
        libre = libre,
        noCumple = noCumple,
        porcentajeCumplimiento = porcentaje
    )
}

/**
 * @brief Rango lunes-domingo de la semana a la que pertenece [fecha].
 * @param fecha Día de referencia (normalmente hoy).
 * @return Par (lunes, domingo) de esa semana, ambos incluidos.
 */
fun rangoSemanaLunesDomingo(fecha: LocalDate): Pair<LocalDate, LocalDate> {
    val lunes = fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return lunes to lunes.plusDays(6)
}
