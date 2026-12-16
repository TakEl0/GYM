/**
 * @file RepositorioFotosEvolucion.kt
 * @brief Puerto de dominio para las fotos de evolución.
 *
 * Las fotos viven solo en el móvil: este puerto no tiene ninguna
 * operación de subida. Solo saldrán del dispositivo con cuenta y
 * consentimiento expreso del usuario, en una fase posterior.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.FotoEvolucion
import kotlinx.coroutines.flow.Flow

interface RepositorioFotosEvolucion {
    /** Todas las fotos, de la más reciente a la más antigua, reactivo. */
    fun observarTodas(): Flow<List<FotoEvolucion>>

    /** Registra una foto ya copiada al almacenamiento interno. */
    suspend fun guardar(foto: FotoEvolucion)

    /** Elimina la foto: su registro y su archivo del móvil. */
    suspend fun eliminar(foto: FotoEvolucion)
}
