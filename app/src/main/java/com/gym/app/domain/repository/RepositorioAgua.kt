/**
 * @file RepositorioAgua.kt
 * @brief Puerto de dominio para el registro de agua diaria.
 */
package com.gym.app.domain.repository

import kotlinx.coroutines.flow.Flow

interface RepositorioAgua {

    /** Suma un vaso/registro de agua en mililitros. */
    suspend fun registrar(mililitros: Int)

    /**
     * Deshace el último registro de agua de hoy (el toque accidental de
     * +500 ml no debe quedarse para siempre en el total).
     * @return true si había un registro de hoy y se borró.
     */
    suspend fun deshacerUltimoDeHoy(): Boolean = false

    /** Total de agua de hoy en mililitros, reactivo. */
    fun observarTotalHoy(): Flow<Int>

    /** Objetivo diario por defecto en mililitros. */
    val objetivoDiarioMl: Int
        get() = 2500
}
