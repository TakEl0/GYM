/**
 * @file AdherenciaComida.kt
 * @brief Estado de adherencia de una comida al plan: cumple, libre o no cumple.
 */
package com.gym.app.domain.model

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
