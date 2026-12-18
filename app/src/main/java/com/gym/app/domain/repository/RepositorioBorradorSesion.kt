/**
 * @file RepositorioBorradorSesion.kt
 * @brief Contrato del borrador local del entreno en vivo sin finalizar.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.BorradorSesionActiva
import kotlinx.coroutines.flow.Flow

/**
 * @interface RepositorioBorradorSesion
 * @brief Guarda en el dispositivo el hilo de la sesión en vivo en curso
 * para poder retomarla si la app se cierra a mitad de entreno. Solo hay
 * un borrador a la vez: un entreno en curso, no un historial.
 */
interface RepositorioBorradorSesion {

    /** Observa el borrador guardado; emite al instante con lo que haya. */
    fun observarBorrador(): Flow<BorradorSesionActiva?>

    /** Lee el borrador guardado, o null si no hay entreno sin terminar. */
    suspend fun leerBorrador(): BorradorSesionActiva?

    /** Guarda (o reemplaza) el borrador del entreno en curso. */
    suspend fun guardarBorrador(borrador: BorradorSesionActiva)

    /** Borra el borrador: entreno finalizado o descartado. */
    suspend fun limpiarBorrador()
}
