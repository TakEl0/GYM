/**
 * @file RegistroExternoEntrenador.kt
 * @brief Puerto preparado para que Muse registre comidas y entrenos.
 *
 * Fase 3: cuando exista cuenta y sincronización vía Supabase con permisos
 * por usuario, Muse podrá registrar comidas y entrenos por esa vía y la app
 * los verá al sincronizar, igual que si se registraran en la propia app.
 *
 * Hoy NO funciona y no se finge que funcione: la única implementación es
 * [RegistroExternoNoDisponible], que lo dice en claro. La interfaz existe
 * para que la pantalla del entrenador y el resto de la app ya hablen con
 * este puerto y la Fase 3 solo tenga que enchufar la implementación real.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.AdherenciaComida
import com.gym.app.domain.model.SesionEntrenamiento

/**
 * @interface RegistroExternoEntrenador
 * @brief Registro de comidas/entrenos hecho por un agente externo (Muse).
 */
interface RegistroExternoEntrenador {

    /** True solo cuando la vía real (Supabase, Fase 3) esté conectada. */
    val estaDisponible: Boolean

    /**
     * @brief Registra la adherencia de una comida hecha fuera de la app.
     * @return True si quedó guardada; false si la vía no está disponible.
     */
    suspend fun registrarComida(marca: AdherenciaComida): Boolean

    /**
     * @brief Registra una sesión de entrenamiento hecha fuera de la app.
     * @return True si quedó guardada; false si la vía no está disponible.
     */
    suspend fun registrarEntreno(sesion: SesionEntrenamiento): Boolean
}

/**
 * @class RegistroExternoNoDisponible
 * @brief Implementación actual: la vía externa aún no existe (Fase 3).
 * No guarda nada y lo declara, para no fingir una sincronización que no hay.
 */
class RegistroExternoNoDisponible : RegistroExternoEntrenador {

    override val estaDisponible: Boolean = false

    override suspend fun registrarComida(marca: AdherenciaComida): Boolean = false

    override suspend fun registrarEntreno(sesion: SesionEntrenamiento): Boolean = false
}
