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
 * Comidas libres previstas por semana por defecto. Es el valor habitual en
 * pautas de nutricionista (una comida libre moderada a la semana), pero la
 * lógica acepta otro número para planes distintos.
 */
const val COMIDAS_LIBRES_PREVISTAS_POR_SEMANA: Int = 1

/** Situación de la comida libre prevista de la semana. */
enum class EstadoComidaLibreSemanal {
    /** Aún no se ha marcado ninguna comida libre esta semana. */
    DISPONIBLE,

    /** Se han marcado exactamente las comidas libres previstas. */
    USADA,

    /** Se han marcado más comidas libres de las previstas. */
    EXCEDIDA
}

/**
 * Situación de la comida libre semanal, derivada de las marcas
 * [EstadoAdherencia.LIBRE] de la semana (no necesita tabla propia: la marca
 * libre ya guarda día y toma).
 *
 * @property estado Disponible, usada o excedida según las marcas de la semana.
 * @property usadas Comidas libres marcadas esta semana.
 * @property previstas Comidas libres previstas para la semana.
 * @property primeraMarca Primera comida libre de la semana (por día y toma),
 * o null si aún no hay ninguna; sirve para decir cuándo se usó.
 */
data class ComidaLibreSemanal(
    val estado: EstadoComidaLibreSemanal = EstadoComidaLibreSemanal.DISPONIBLE,
    val usadas: Int = 0,
    val previstas: Int = COMIDAS_LIBRES_PREVISTAS_POR_SEMANA,
    val primeraMarca: AdherenciaComida? = null
) {
    /** Comidas libres marcadas por encima de las previstas (0 si no hay exceso). */
    val extras: Int get() = (usadas - previstas).coerceAtLeast(0)
}

/**
 * @brief Calcula la situación de la comida libre semanal desde las marcas.
 *
 * Solo cuentan las marcas [EstadoAdherencia.LIBRE]; cumple y no cumple no
 * afectan. Sin ninguna libre queda disponible, con tantas como las previstas
 * queda usada y con más queda excedida (las de más son [ComidaLibreSemanal.extras]).
 *
 * @param marcas Marcas de adherencia del rango semanal (lunes a domingo).
 * @param previstas Comidas libres previstas en la semana (por defecto, una).
 * @return Estado, conteo y primera marca libre de la semana.
 */
fun calcularComidaLibreSemanal(
    marcas: List<AdherenciaComida>,
    previstas: Int = COMIDAS_LIBRES_PREVISTAS_POR_SEMANA
): ComidaLibreSemanal {
    require(previstas >= 1) { "Debe haber al menos una comida libre prevista" }
    val libres = marcas.filter { it.estado == EstadoAdherencia.LIBRE }
    val estado = when {
        libres.size > previstas -> EstadoComidaLibreSemanal.EXCEDIDA
        libres.size < previstas -> EstadoComidaLibreSemanal.DISPONIBLE
        else -> EstadoComidaLibreSemanal.USADA
    }
    return ComidaLibreSemanal(
        estado = estado,
        usadas = libres.size,
        previstas = previstas,
        primeraMarca = libres.minWithOrNull(
            compareBy({ it.fechaDia }, { it.tipoIngesta })
        )
    )
}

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
 * @property comidaLibre Situación de la comida libre prevista de la semana,
 * derivada de las mismas marcas libres contadas en [libre].
 */
data class ResumenSemanalAdherencia(
    val cumple: Int = 0,
    val libre: Int = 0,
    val noCumple: Int = 0,
    val porcentajeCumplimiento: Int? = null,
    val comidaLibre: ComidaLibreSemanal = ComidaLibreSemanal()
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
        porcentajeCumplimiento = porcentaje,
        comidaLibre = calcularComidaLibreSemanal(marcas)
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
