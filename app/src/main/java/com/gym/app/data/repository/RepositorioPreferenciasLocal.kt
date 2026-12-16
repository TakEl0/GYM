/**
 * @file RepositorioPreferenciasLocal.kt
 * @brief Preferencias locales guardadas en SharedPreferences del dispositivo.
 *
 * Tema y onboarding son ajustes del móvil, no datos de entrenamiento: no
 * necesitan Room ni cuenta, y sobreviven al cierre de la app.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.domain.model.EquipamientoOnboarding
import com.gym.app.domain.model.ModoTema
import com.gym.app.domain.model.NivelOnboarding
import com.gym.app.domain.model.ObjetivoOnboarding
import com.gym.app.domain.model.PreferenciasGYM
import com.gym.app.domain.repository.RepositorioPreferencias
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * @brief Implementación local de [RepositorioPreferencias].
 * @param context Contexto de aplicación para acceder a SharedPreferences.
 */
class RepositorioPreferenciasLocal(context: Context) : RepositorioPreferencias {

    private val preferencias = context.getSharedPreferences(
        "preferencias_gym",
        Context.MODE_PRIVATE
    )

    private val estado = MutableStateFlow(leer())

    override fun observarPreferencias(): Flow<PreferenciasGYM> = estado.asStateFlow()

    override suspend fun guardarPreferencias(preferencias: PreferenciasGYM) {
        this.preferencias.edit()
            .putString(CLAVE_TEMA, preferencias.modoTema.name)
            .putBoolean(CLAVE_ONBOARDING, preferencias.onboardingCompletado)
            .putString(CLAVE_OBJETIVO, preferencias.objetivo?.name)
            .putString(CLAVE_NIVEL, preferencias.nivel?.name)
            .putString(CLAVE_EQUIPAMIENTO, preferencias.equipamiento?.name)
            .apply()
        estado.value = preferencias
    }

    /** Lee lo guardado; cualquier valor desconocido cae al valor por defecto. */
    private fun leer(): PreferenciasGYM = PreferenciasGYM(
        modoTema = ModoTema.desdeTexto(preferencias.getString(CLAVE_TEMA, null)),
        onboardingCompletado = preferencias.getBoolean(CLAVE_ONBOARDING, false),
        objetivo = ObjetivoOnboarding.entries
            .firstOrNull { it.name == preferencias.getString(CLAVE_OBJETIVO, null) },
        nivel = NivelOnboarding.entries
            .firstOrNull { it.name == preferencias.getString(CLAVE_NIVEL, null) },
        equipamiento = EquipamientoOnboarding.entries
            .firstOrNull { it.name == preferencias.getString(CLAVE_EQUIPAMIENTO, null) }
    )

    private companion object {
        const val CLAVE_TEMA = "modo_tema"
        const val CLAVE_ONBOARDING = "onboarding_completado"
        const val CLAVE_OBJETIVO = "onboarding_objetivo"
        const val CLAVE_NIVEL = "onboarding_nivel"
        const val CLAVE_EQUIPAMIENTO = "onboarding_equipamiento"
    }
}
