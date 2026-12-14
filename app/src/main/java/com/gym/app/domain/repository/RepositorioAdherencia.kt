/**
 * @file RepositorioAdherencia.kt
 * @brief Puerto de dominio para la adherencia nutricional por comida.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.AdherenciaComida
import com.gym.app.domain.model.EstadoAdherencia
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface RepositorioAdherencia {

    /** Marca (o cambia) el estado de una toma de un día. */
    suspend fun marcar(
        fechaDia: LocalDate,
        tipoIngesta: String,
        estado: EstadoAdherencia,
        nota: String? = null
    )

    /** Quita la marca de una toma de un día. */
    suspend fun desmarcar(fechaDia: LocalDate, tipoIngesta: String)

    /** Marcas de un día, reactivas. */
    fun observarDia(fechaDia: LocalDate): Flow<List<AdherenciaComida>>

    /** Marcas de hoy, reactivas. */
    fun observarHoy(): Flow<List<AdherenciaComida>> = observarDia(LocalDate.now())

    /** Marcas entre dos días (ambos incluidos), para la vista semanal. */
    fun observarRango(desde: LocalDate, hasta: LocalDate): Flow<List<AdherenciaComida>>
}
