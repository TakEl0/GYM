/**
 * @file TendenciaPeso.kt
 * @brief Tendencia del peso corporal calculada desde el historial local.
 * Resume el cambio total, el de los últimos 30 días y la media de los
 * últimos 7 días para que la pantalla de peso muestre evolución y no solo
 * una lista de registros sueltos.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import kotlin.math.abs

/** Dirección de la tendencia de peso en el periodo analizado. */
enum class DireccionTendenciaPeso {
    /** El peso sube por encima del umbral de ruido. */
    SUBE,

    /** El peso baja por debajo del umbral de ruido. */
    BAJA,

    /** El cambio es tan pequeño que se considera estable. */
    ESTABLE,

    /** No hay registros suficientes para hablar de tendencia. */
    SIN_DATOS
}

/**
 * Umbral en kg por debajo del cual un cambio se considera estable: las
 * variaciones diarias de agua y comida mueven la báscula más que esto, así
 * que no tiene sentido anunciar una subida o bajada menor.
 */
const val UMBRAL_ESTABLE_PESO_KG: Double = 0.2

/**
 * Resumen de la evolución del peso corporal.
 *
 * @property registros Historial ordenado de más antiguo a más reciente,
 * listo para dibujar la gráfica.
 * @property cambioTotalKg Último peso menos el primero del historial, o
 * null si hay menos de dos registros.
 * @property cambioUltimos30DiasKg Último peso menos el primer registro de
 * los últimos 30 días, o null si en ese periodo hay menos de dos registros.
 * @property mediaUltimos7DiasKg Media de los registros de los últimos 7
 * días, o null si no hay ninguno en ese periodo.
 * @property pesoMinimoKg Peso más bajo del historial, o null si está vacío.
 * @property pesoMaximoKg Peso más alto del historial, o null si está vacío.
 * @property direccion Dirección según el cambio de 30 días si existe y, si
 * no, según el cambio total; [DireccionTendenciaPeso.SIN_DATOS] sin cambio
 * calculable.
 */
data class TendenciaPeso(
    val registros: List<RegistroPeso> = emptyList(),
    val cambioTotalKg: Double? = null,
    val cambioUltimos30DiasKg: Double? = null,
    val mediaUltimos7DiasKg: Double? = null,
    val pesoMinimoKg: Double? = null,
    val pesoMaximoKg: Double? = null,
    val direccion: DireccionTendenciaPeso = DireccionTendenciaPeso.SIN_DATOS
) {
    /** True si hay al menos dos registros y se puede dibujar una línea. */
    val hayGrafica: Boolean get() = registros.size >= 2
}

/**
 * @brief Calcula la [TendenciaPeso] a partir del historial de registros.
 *
 * El historial puede venir en cualquier orden (la pantalla lo recibe del
 * más reciente al más antiguo); aquí se ordena por fecha. Los periodos se
 * cuentan hacia atrás desde [hoy] incluyéndolo: últimos 30 días es desde
 * hoy-29 y últimos 7 días desde hoy-6. Los registros futuros se ignoran en
 * las medias y cambios de periodo, pero cuentan en el historial y en el
 * cambio total.
 *
 * @param historial Registros de peso guardados en local.
 * @param hoy Día de referencia para los periodos (normalmente hoy).
 * @return Resumen de tendencia con cambios, media, extremos y dirección.
 */
fun calcularTendenciaPeso(
    historial: List<RegistroPeso>,
    hoy: LocalDate = LocalDate.now()
): TendenciaPeso {
    if (historial.isEmpty()) return TendenciaPeso()

    val ordenados = historial.sortedBy { it.fecha }
    val cambioTotal = if (ordenados.size >= 2) {
        ordenados.last().pesoKg - ordenados.first().pesoKg
    } else {
        null
    }

    val inicio30 = hoy.minusDays(29)
    val ultimos30 = ordenados.filter { !it.fecha.isBefore(inicio30) && !it.fecha.isAfter(hoy) }
    val cambio30 = if (ultimos30.size >= 2) {
        ultimos30.last().pesoKg - ultimos30.first().pesoKg
    } else {
        null
    }

    val inicio7 = hoy.minusDays(6)
    val ultimos7 = ordenados.filter { !it.fecha.isBefore(inicio7) && !it.fecha.isAfter(hoy) }
    val media7 = if (ultimos7.isEmpty()) {
        null
    } else {
        ultimos7.sumOf { it.pesoKg } / ultimos7.size
    }

    val cambioReferencia = cambio30 ?: cambioTotal
    val direccion = when {
        cambioReferencia == null -> DireccionTendenciaPeso.SIN_DATOS
        abs(cambioReferencia) < UMBRAL_ESTABLE_PESO_KG -> DireccionTendenciaPeso.ESTABLE
        cambioReferencia > 0 -> DireccionTendenciaPeso.SUBE
        else -> DireccionTendenciaPeso.BAJA
    }

    return TendenciaPeso(
        registros = ordenados,
        cambioTotalKg = cambioTotal,
        cambioUltimos30DiasKg = cambio30,
        mediaUltimos7DiasKg = media7,
        pesoMinimoKg = ordenados.minOf { it.pesoKg },
        pesoMaximoKg = ordenados.maxOf { it.pesoKg },
        direccion = direccion
    )
}
