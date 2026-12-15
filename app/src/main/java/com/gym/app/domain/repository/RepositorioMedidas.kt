/**
 * @file RepositorioMedidas.kt
 * @brief Puerto de dominio para las medidas corporales.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.RegistroMedidas
import kotlinx.coroutines.flow.Flow

interface RepositorioMedidas {
    /** Guarda un control de medidas. */
    suspend fun guardar(registro: RegistroMedidas)

    /** Historial completo, del más reciente al más antiguo, reactivo. */
    fun observarHistorial(): Flow<List<RegistroMedidas>>

    /** Elimina el control de una fecha. */
    suspend fun eliminar(fecha: java.time.LocalDate)
}
