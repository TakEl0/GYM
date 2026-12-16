/**
 * @file PreferenciasGYM.kt
 * @brief Preferencias locales de la aplicación: tema y onboarding.
 *
 * Son ajustes del dispositivo, no datos de entrenamiento: se guardan en
 * local y nunca bloquean a quien ya tiene datos. El onboarding corto
 * (objetivo, nivel y equipamiento) solo se muestra a quien empieza de cero;
 * si ya hay rutinas, sesiones o perfil completo, se da por hecho.
 */
package com.gym.app.domain.model

/** Modo de tema elegido por el usuario. */
enum class ModoTema {
    /** Sigue el modo claro/oscuro del sistema. */
    SISTEMA,

    /** Siempre claro. */
    CLARO,

    /** Siempre oscuro. */
    OSCURO;

    /**
     * @brief Indica si toca modo oscuro con esta preferencia.
     * @param sistemaOscuro Si el sistema está en modo oscuro.
     */
    fun esOscuro(sistemaOscuro: Boolean): Boolean = when (this) {
        SISTEMA -> sistemaOscuro
        CLARO -> false
        OSCURO -> true
    }

    companion object {
        /** Recupera el modo guardado; cualquier valor raro cae a sistema. */
        fun desdeTexto(texto: String?): ModoTema =
            entries.firstOrNull { it.name == texto } ?: SISTEMA
    }
}

/** Objetivo principal elegido en el onboarding. */
enum class ObjetivoOnboarding(val nombreVisible: String) {
    GANAR_MUSCULO("Ganar músculo"),
    PERDER_GRASA("Perder grasa"),
    FUERZA("Ganar fuerza"),
    SALUD("Estar en forma y salud")
}

/** Nivel de experiencia elegido en el onboarding. */
enum class NivelOnboarding(val nombreVisible: String) {
    PRINCIPIANTE("Estoy empezando"),
    INTERMEDIO("Ya entreno con regularidad"),
    AVANZADO("Llevo años entrenando")
}

/** Equipamiento disponible elegido en el onboarding. */
enum class EquipamientoOnboarding(val nombreVisible: String) {
    GIMNASIO_COMPLETO("Gimnasio completo"),
    CASA_CON_MATERIAL("Casa con material"),
    SOLO_PESO_CORPORAL("Solo peso corporal")
}

/**
 * @brief Preferencias locales guardadas.
 * @property modoTema Tema elegido.
 * @property onboardingCompletado Si el onboarding ya se hizo o se saltó.
 * @property objetivo Objetivo elegido, si lo eligió.
 * @property nivel Nivel elegido, si lo eligió.
 * @property equipamiento Equipamiento elegido, si lo eligió.
 */
data class PreferenciasGYM(
    val modoTema: ModoTema = ModoTema.SISTEMA,
    val onboardingCompletado: Boolean = false,
    val objetivo: ObjetivoOnboarding? = null,
    val nivel: NivelOnboarding? = null,
    val equipamiento: EquipamientoOnboarding? = null
) {
    /**
     * @brief Si hay que mostrar el onboarding.
     *
     * Nunca bloquea a quien ya tiene datos: con rutinas, sesiones o perfil
     * completo se considera hecho aunque nunca lo viera.
     *
     * @param tieneRutinas Si ya hay rutinas guardadas.
     * @param tieneSesiones Si ya hay sesiones registradas.
     * @param perfilCompleto Si el perfil antropométrico está completo.
     */
    fun debeMostrarOnboarding(
        tieneRutinas: Boolean,
        tieneSesiones: Boolean,
        perfilCompleto: Boolean
    ): Boolean = !onboardingCompletado && !tieneRutinas && !tieneSesiones && !perfilCompleto
}
