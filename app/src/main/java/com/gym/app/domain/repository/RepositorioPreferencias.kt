/**
 * @file RepositorioPreferencias.kt
 * @brief Contrato de acceso a las preferencias locales (tema y onboarding).
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.PreferenciasGYM
import kotlinx.coroutines.flow.Flow

/** Acceso reactivo a las preferencias locales del dispositivo. */
interface RepositorioPreferencias {

    /** Observa las preferencias; emite al instante con lo guardado. */
    fun observarPreferencias(): Flow<PreferenciasGYM>

    /** Guarda las preferencias completas. */
    suspend fun guardarPreferencias(preferencias: PreferenciasGYM)
}
