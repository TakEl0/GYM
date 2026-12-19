/**
 * @file FechaNutricion.kt
 * @brief Lógica pura del día que se está mirando en Nutrición.
 *
 * Nutrición nació fijada a hoy: si ayer no marcaste el agua, la adherencia
 * o una comida, ya no había forma de anotarlo y la semana quedaba falseada.
 * Como en Peso, el día se puede mover hacia atrás (día o semana) y nunca
 * pasar de hoy, porque anotar el futuro sería inventar datos.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formato corto en castellano: «sáb 19 dic 2026». */
private val FORMATO_FECHA_NUTRICION: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.forLanguageTag("es-ES"))

/**
 * Mueve el día observado [dias] (negativo hacia atrás) sin pasar nunca
 * de [hoy]: pedir mañana o la semana que viene deja el día en hoy.
 */
fun moverFechaNutricion(
    fechaActual: LocalDate,
    dias: Long,
    hoy: LocalDate
): LocalDate {
    val destino = fechaActual.plusDays(dias)
    return if (destino.isAfter(hoy)) hoy else destino
}

/** Etiqueta del día observado: «Hoy · sáb 19 dic 2026» o «Ayer · …». */
fun etiquetaFechaNutricion(fecha: LocalDate, hoy: LocalDate): String {
    val textoFecha = fecha.format(FORMATO_FECHA_NUTRICION)
    return when (fecha) {
        hoy -> "Hoy · $textoFecha"
        hoy.minusDays(1) -> "Ayer · $textoFecha"
        else -> textoFecha.replaceFirstChar { it.uppercase() }
    }
}

/** Texto corto de fecha para mensajes: «hoy», «ayer» o «el 12 dic». */
fun referenciaFechaNutricion(fecha: LocalDate, hoy: LocalDate): String =
    when (fecha) {
        hoy -> "hoy"
        hoy.minusDays(1) -> "ayer"
        else -> "el " + fecha.format(
            DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-ES"))
        )
    }
