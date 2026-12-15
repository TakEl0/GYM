/**
 * @file RegistroMedidas.kt
 * @brief Modelo de dominio de medidas corporales y cálculo de cambios.
 */
package com.gym.app.domain.model

import java.time.LocalDate

/**
 * @data class RegistroMedidas
 * @brief Medidas corporales en centímetros de un control; todas opcionales
 * salvo que al menos una debe venir informada para guardar.
 */
data class RegistroMedidas(
    val fecha: LocalDate,
    val cinturaCm: Double? = null,
    val pechoCm: Double? = null,
    val brazoCm: Double? = null,
    val musloCm: Double? = null,
    val caderaCm: Double? = null
) {
    /** Verdadero si hay al menos una medida positiva informada. */
    val tieneAlgunaMedida: Boolean
        get() = listOf(cinturaCm, pechoCm, brazoCm, musloCm, caderaCm)
            .any { it != null && it > 0.0 }
}

/**
 * @brief Cambio en centímetros de una medida entre el primer y el último
 * registro que la informan; null si hay menos de dos valores.
 */
fun cambioMedida(
    historial: List<RegistroMedidas>,
    selector: (RegistroMedidas) -> Double?
): Double? {
    val valores = historial.sortedBy { it.fecha }.mapNotNull(selector)
    if (valores.size < 2) return null
    return valores.last() - valores.first()
}
