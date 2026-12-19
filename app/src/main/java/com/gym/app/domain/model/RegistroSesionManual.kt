/**
 * @file RegistroSesionManual.kt
 * @brief Lógica pura del registro manual de una sesión con fecha de verdad.
 *
 * El registro manual nació fijado a hoy: un entreno olvidado ayer solo
 * podía anotarse como si fuera de hoy, falseando el historial, la Agenda
 * y el contador semanal. Como en Nutrición y Peso, la fecha se puede
 * mover hacia atrás y nunca pasar de hoy, porque anotar el futuro sería
 * inventar un entreno que aún no ha ocurrido.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Series máximas plausibles en una sesión manual (protege de un cero de más). */
const val SERIES_MAXIMAS_SESION_MANUAL: Int = 300

/** Duración máxima plausible en minutos: 12 horas. */
const val DURACION_MAXIMA_SESION_MANUAL_MINUTOS: Int = 720

/** Formato corto en castellano: «sáb 19 dic 2026». */
private val FORMATO_FECHA_SESION_MANUAL: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.forLanguageTag("es-ES"))

/**
 * @brief Mueve la fecha elegida [dias] sin pasar nunca de [hoy].
 * @param fechaActual Día elegido actualmente.
 * @param dias Días a mover (negativo hacia atrás).
 * @param hoy Día actual, tope del movimiento.
 * @return Día resultante, acotado a hoy.
 */
fun moverFechaSesionManual(
    fechaActual: LocalDate,
    dias: Long,
    hoy: LocalDate
): LocalDate {
    val destino = fechaActual.plusDays(dias)
    return if (destino.isAfter(hoy)) hoy else destino
}

/**
 * @brief Etiqueta del día elegido: «Hoy · sáb 19 dic 2026» o «Ayer · …».
 * @param fecha Día elegido.
 * @param hoy Día actual de referencia.
 * @return Etiqueta lista para enseñar en el diálogo.
 */
fun etiquetaFechaSesionManual(fecha: LocalDate, hoy: LocalDate): String {
    val textoFecha = fecha.format(FORMATO_FECHA_SESION_MANUAL)
    return when (fecha) {
        hoy -> "Hoy · $textoFecha"
        hoy.minusDays(1) -> "Ayer · $textoFecha"
        else -> textoFecha.replaceFirstChar { it.uppercase() }
    }
}

/**
 * @brief Referencia corta para mensajes: «hoy», «ayer» o «el 12 dic».
 * @param fecha Día de la sesión.
 * @param hoy Día actual de referencia.
 * @return Referencia en lenguaje llano.
 */
fun referenciaFechaSesionManual(fecha: LocalDate, hoy: LocalDate): String =
    when (fecha) {
        hoy -> "hoy"
        hoy.minusDays(1) -> "ayer"
        else -> "el " + fecha.format(
            DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-ES"))
        )
    }

/**
 * @brief Valida un registro manual antes de guardar nada.
 *
 * Nada se guarda a medias: fecha futura, series o duración imposibles se
 * rechazan con el motivo en lenguaje llano. El nombre vacío no bloquea
 * (la pantalla lo exige, pero el ViewModel no debe perder un registro
 * por eso; se guarda como «Entreno manual»).
 *
 * @param serieRealizadas Series totales anotadas.
 * @param duracionMinutos Duración anotada en minutos.
 * @param fecha Día elegido para la sesión.
 * @param hoy Día actual de referencia.
 * @return Motivo del rechazo, o null si el registro es válido.
 */
fun validarRegistroSesionManual(
    serieRealizadas: Int,
    duracionMinutos: Int,
    fecha: LocalDate,
    hoy: LocalDate
): String? = when {
    fecha.isAfter(hoy) ->
        "No puedes registrar un entreno en el futuro. Elige hoy o un día pasado."
    serieRealizadas !in 0..SERIES_MAXIMAS_SESION_MANUAL ->
        "Las series deben estar entre 0 y $SERIES_MAXIMAS_SESION_MANUAL. " +
            "Revisa si se te ha colado un cero de más."
    duracionMinutos !in 0..DURACION_MAXIMA_SESION_MANUAL_MINUTOS ->
        "La duración debe estar entre 0 y " +
            "$DURACION_MAXIMA_SESION_MANUAL_MINUTOS minutos (12 horas). " +
            "Revisa si se te ha colado un cero de más."
    else -> null
}

/**
 * @brief Instante epoch en el que cae una sesión manual.
 *
 * Hoy conserva la hora real de registro; un día pasado se anota a
 * mediodía de ese día, para que caiga en su semana y en su día de la
 * Agenda sin inventar una hora que nadie recuerda.
 *
 * @param fecha Día elegido.
 * @param hoy Día actual de referencia.
 * @param ahoraMillis Instante actual en epoch millis.
 * @param zona Zona horaria del dispositivo.
 * @return Epoch millis de la sesión.
 */
fun instanteRegistroSesionManual(
    fecha: LocalDate,
    hoy: LocalDate,
    ahoraMillis: Long,
    zona: ZoneId = ZoneId.systemDefault()
): Long = if (fecha == hoy) {
    ahoraMillis
} else {
    fecha.atTime(LocalTime.NOON).atZone(zona).toInstant().toEpochMilli()
}
