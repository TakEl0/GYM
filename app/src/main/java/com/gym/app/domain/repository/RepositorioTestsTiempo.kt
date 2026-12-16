/**
 * @file RepositorioTestsTiempo.kt
 * @brief Puerto de dominio para los resultados de tests de tiempo.
 *
 * Los resultados viven en local como el resto de la evolución: este
 * puerto no tiene ninguna operación de subida. Solo saldrán del
 * dispositivo con cuenta y consentimiento expreso, en una fase
 * posterior.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.ResultadoTestTiempo
import kotlinx.coroutines.flow.Flow

/** Historial de tests de tiempo del usuario. */
interface RepositorioTestsTiempo {

    /** Todos los resultados, del más reciente al más antiguo, reactivo. */
    fun observarTodos(): Flow<List<ResultadoTestTiempo>>

    /** Guarda un resultado ya validado. */
    suspend fun guardar(resultado: ResultadoTestTiempo)

    /** Elimina un resultado del historial. */
    suspend fun eliminar(resultado: ResultadoTestTiempo)
}
