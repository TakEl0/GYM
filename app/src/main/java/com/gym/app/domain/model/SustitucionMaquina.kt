/**
 * @file SustitucionMaquina.kt
 * @brief Modelo de dominio de las opciones de sustitución rápida cuando una
 * máquina está ocupada o no existe en el gimnasio del usuario.
 */
package com.gym.app.domain.model

/**
 * @sealed interface OpcionSustitucion
 * @brief Una opción que la interfaz ofrece con un toque para seguir entrenando
 * sin esperar a que la máquina quede libre.
 *
 * Dos clases de opción, en este orden de preferencia:
 * 1. [MismaMaquinaOtraMarca]: el mismo ejercicio en otra máquina disponible
 *    del gimnasio (normalmente de otro proveedor). No cambia el ejercicio,
 *    así que el historial y la carga siguen siendo comparables.
 * 2. [EjercicioSimilar]: otro ejercicio con el mismo patrón y grupo muscular,
 *    ejecutable con el material disponible (otra máquina libre o peso libre).
 */
sealed interface OpcionSustitucion {

    /** Motivo breve y en lenguaje llano de por qué se ofrece esta opción. */
    val motivo: String

    /**
     * @data class MismaMaquinaOtraMarca
     * @brief El mismo ejercicio en otra máquina disponible del gimnasio.
     * @property maquina Máquina alternativa disponible (marca y modelo reales
     * del parque del gimnasio; nunca se inventan marcas fuera del catálogo).
     * @property motivo Motivo de la sugerencia.
     */
    data class MismaMaquinaOtraMarca(
        val maquina: Maquina,
        override val motivo: String
    ) : OpcionSustitucion

    /**
     * @data class EjercicioSimilar
     * @brief Ejercicio distinto con el mismo patrón y grupo muscular.
     * @property ejercicio Ejercicio sustituto del catálogo.
     * @property maquina Máquina disponible sobre la que se ejecuta, o `null`
     * si es peso libre o calistenia.
     * @property motivo Motivo de la sugerencia.
     */
    data class EjercicioSimilar(
        val ejercicio: Ejercicio,
        val maquina: Maquina?,
        override val motivo: String
    ) : OpcionSustitucion
}
