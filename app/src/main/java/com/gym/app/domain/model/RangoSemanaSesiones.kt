/**
 * @file RangoSemanaSesiones.kt
 * @brief Cálculo puro de semanas y de límites epoch inclusivos para el historial.
 *
 * Existe por un fallo real detectado en auditoría: el repositorio Room convertía
 * el día final del rango con `atStartOfDay`, así que una sesión registrada el
 * domingo (día final de la semana) después de las 00:00 quedaba fuera del
 * historial y del contador de completadas, mientras que el fake de tests sí la
 * incluía. Centralizar el cálculo aquí lo hace comprobable con tests unitarios
 * y garantiza que Room y cualquier otra fuente usan el mismo criterio: el rango
 * de fechas es inclusivo por días completos, de 00:00:00.000 del primer día a
 * 23:59:59.999 del último.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * @object RangoSemanaSesiones
 * @brief Utilidades puras de semana (lunes a domingo) y límites epoch inclusivos.
 */
object RangoSemanaSesiones {

    /**
     * @brief Lunes de la semana que contiene [fecha].
     * @param fecha Cualquier día de la semana.
     * @return Fecha del lunes de esa semana.
     */
    fun inicioSemana(fecha: LocalDate): LocalDate =
        fecha.minusDays((fecha.dayOfWeek.value - 1).toLong())

    /**
     * @brief Domingo de la semana que empieza en [inicioSemana].
     * @param inicioSemana Lunes de la semana.
     * @return Fecha del domingo de esa semana.
     */
    fun finSemana(inicioSemana: LocalDate): LocalDate = inicioSemana.plusDays(6)

    /**
     * @brief Límites epoch (milisegundos) de un rango de días completo e inclusivo.
     *
     * El límite inferior es el inicio del día [inicio] y el superior el final
     * del día [fin] (23:59:59.999), de modo que una sesión del último día a
     * cualquier hora entra en el rango. Si [fin] es anterior a [inicio] se
     * intercambian, para que un rango mal construido no devuelva vacío en
     * silencio.
     *
     * @param inicio Primer día del rango (incluido).
     * @param fin Último día del rango (incluido).
     * @param zona Zona horaria en la que se interpretan los días.
     * @return Par (inicioEpoch, finEpoch) listo para consultas `>=` y `<=`.
     */
    fun limitesEpoch(
        inicio: LocalDate,
        fin: LocalDate,
        zona: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val primerDia = minOf(inicio, fin)
        val ultimoDia = maxOf(inicio, fin)
        val inicioEpoch = primerDia.atStartOfDay(zona).toInstant().toEpochMilli()
        val finEpoch = ultimoDia.atTime(LocalTime.MAX).atZone(zona)
            .toInstant().toEpochMilli()
        return inicioEpoch to finEpoch
    }

    /**
     * @brief Indica si [inicioSemana] es la semana que contiene [hoy].
     * @param inicioSemana Lunes de la semana observada.
     * @param hoy Día de referencia (normalmente el día actual).
     * @return True si la semana observada es la actual.
     */
    fun esSemanaActual(inicioSemana: LocalDate, hoy: LocalDate = LocalDate.now()): Boolean =
        inicioSemana == inicioSemana(hoy)

    /**
     * @brief Desplaza una semana un número de semanas, sin pasar de la actual.
     *
     * Sirve para navegar el historial: hacia atrás no hay límite práctico y
     * hacia adelante nunca se entra en una semana futura (no puede tener
     * sesiones y solo confundiría en el gimnasio).
     *
     * @param inicioSemana Lunes de la semana observada.
     * @param desplazamiento Semanas a mover (negativo = hacia atrás).
     * @param hoy Día de referencia para el tope de semana actual.
     * @return Lunes de la semana resultante, acotado a la semana actual.
     */
    fun desplazarSemana(
        inicioSemana: LocalDate,
        desplazamiento: Long,
        hoy: LocalDate = LocalDate.now()
    ): LocalDate {
        val destino = inicioSemana.plusWeeks(desplazamiento)
        val actual = inicioSemana(hoy)
        return if (destino.isAfter(actual)) actual else destino
    }
}
