/**
 * @file RepositorioAgua.kt
 * @brief Puerto de dominio para el registro de agua diaria.
 */
package com.gym.app.domain.repository

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface RepositorioAgua {

    /** Suma un vaso/registro de agua en mililitros. */
    suspend fun registrar(mililitros: Int)

    /**
     * Suma agua en un día concreto (hoy o pasado, nunca futuro) para
     * poder corregir ayer sin falsear hoy. La implementación por defecto
     * solo sabe de hoy y lo dice en claro en vez de guardar en el día
     * equivocado; la de Room lo hace de verdad para cualquier día.
     */
    suspend fun registrarEnFecha(fecha: LocalDate, mililitros: Int) {
        if (fecha == LocalDate.now()) {
            registrar(mililitros)
        } else {
            throw IllegalStateException(
                "Este registro de agua solo guarda el día de hoy."
            )
        }
    }

    /**
     * Deshace el último registro de agua de hoy (el toque accidental de
     * +500 ml no debe quedarse para siempre en el total).
     * @return true si había un registro de hoy y se borró.
     */
    suspend fun deshacerUltimoDeHoy(): Boolean = false

    /**
     * Deshace el último registro de agua del día indicado.
     * @return true si había un registro ese día y se borró.
     */
    suspend fun deshacerUltimoEnFecha(fecha: LocalDate): Boolean =
        if (fecha == LocalDate.now()) deshacerUltimoDeHoy() else false

    /** Total de agua de hoy en mililitros, reactivo. */
    fun observarTotalHoy(): Flow<Int>

    /** Total de agua de un día concreto en mililitros, reactivo. */
    fun observarTotalEnFecha(fecha: LocalDate): Flow<Int> =
        if (fecha == LocalDate.now()) observarTotalHoy() else flowOf(0)

    /** Objetivo diario por defecto en mililitros. */
    val objetivoDiarioMl: Int
        get() = 2500
}
