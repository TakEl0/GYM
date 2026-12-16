/**
 * @file SerieRealizada.kt
 * @brief Modelo de dominio que representa una serie realizada en un ejercicio durante una sesión.
 *
 * El registro granular de cargas (peso y repeticiones por serie) es fundamental para la evolución
 * de la fuerza, cálculo de 1RM (Epley/Brzycki) y la progresión en el entrenamiento en vivo.
 */
package com.gym.app.domain.model

/**
 * @class SerieRealizada
 * @brief Representa una serie ejecutada de un ejercicio.
 *
 * @property id Identificador único de la serie realizada.
 * @property sesionId Identificador de la sesión de entrenamiento a la que pertenece.
 * @property ejercicioId Identificador del ejercicio ejecutado.
 * @property numeroSerie Número secuencial de la serie (1ª serie, 2ª serie, etc.).
 * @property pesoKg Carga utilizada en kilogramos.
 * @property repeticiones Repeticiones completadas en la serie.
 * @property fecha Marca de tiempo en epoch millis en la que se ejecutó la serie.
 * @property tipo Tipo de serie: efectiva (cuenta para volumen, progreso y
 * récords) o de calentamiento (se registra aparte y no cuenta).
 * @property rpe Esfuerzo percibido de la serie en escala 1-10 (10 = al fallo,
 * 8 = quedaban unas 2 repeticiones), o null si no se anotó.
 */
data class SerieRealizada(
    val id: String,
    val sesionId: String,
    val ejercicioId: String,
    val numeroSerie: Int,
    val pesoKg: Double,
    val repeticiones: Int,
    val fecha: Long,
    val tipo: TipoSerie = TipoSerie.EFECTIVA,
    val rpe: Double? = null
) {

    /** True si es una serie de calentamiento (no cuenta para volumen ni progreso). */
    val esCalentamiento: Boolean get() = tipo == TipoSerie.CALENTAMIENTO
}

/**
 * @enum TipoSerie
 * @brief Tipo de una serie registrada en el entrenamiento en vivo.
 */
enum class TipoSerie {
    /** Serie de trabajo: cuenta para volumen, 1RM, progreso y récords. */
    EFECTIVA,

    /** Serie de calentamiento/aproximación: se anota aparte, no cuenta. */
    CALENTAMIENTO
}
