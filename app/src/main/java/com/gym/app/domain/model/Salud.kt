/**
 * @file Salud.kt
 * @brief Modelo de dominio de los datos de salud leídos de Health Connect.
 *
 * GYM no guarda copia de estos datos: se leen de Health Connect (el almacén
 * de salud del móvil) cada vez que se muestran. Sin permiso o sin datos, los
 * campos quedan a null y la interfaz lo dice en claro, sin inventar cifras.
 */
package com.gym.app.domain.model

/**
 * @brief Estado de la conexión con Health Connect en este móvil.
 */
enum class EstadoHealthConnect {
    /** Health Connect disponible y listo para pedir permisos o leer. */
    DISPONIBLE,

    /** Health Connect no está disponible en este móvil (Android antiguo o sin la app). */
    NO_DISPONIBLE,

    /** Health Connect existe pero necesita actualizarse/instalarse desde Play Store. */
    ACTUALIZACION_NECESARIA
}

/**
 * @brief Resumen de salud para mostrar en inicio y en la pantalla de salud.
 *
 * @property pasosHoy Pasos de hoy, o null sin permiso o sin datos.
 * @property minutosSuenoAnoche Minutos de sueño de la última noche registrada.
 * @property frecuenciaCardiacaMediaHoy Media de pulsaciones de hoy (ppm).
 * @property frecuenciaCardiacaUltima Última lectura de pulsaciones (ppm).
 * @property pesoUltimoKg Último peso registrado en Health Connect (kg).
 * @property entrenamientosSemana Entrenamientos registrados en los últimos 7 días.
 * @property minutosEntrenamientoSemana Minutos entrenados en los últimos 7 días.
 */
data class ResumenSalud(
    val pasosHoy: Long? = null,
    val minutosSuenoAnoche: Long? = null,
    val frecuenciaCardiacaMediaHoy: Long? = null,
    val frecuenciaCardiacaUltima: Long? = null,
    val pesoUltimoKg: Double? = null,
    val entrenamientosSemana: Int? = null,
    val minutosEntrenamientoSemana: Long? = null
) {
    /** True si no hay ni un solo dato que mostrar. */
    val vacio: Boolean
        get() = pasosHoy == null && minutosSuenoAnoche == null &&
            frecuenciaCardiacaMediaHoy == null && frecuenciaCardiacaUltima == null &&
            pesoUltimoKg == null && entrenamientosSemana == null
}
