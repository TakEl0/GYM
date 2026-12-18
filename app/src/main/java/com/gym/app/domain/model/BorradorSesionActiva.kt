/**
 * @file BorradorSesionActiva.kt
 * @brief Entreno en vivo sin finalizar, guardado en el móvil para poder
 * retomarlo si la app se cierra a mitad de sesión.
 *
 * Las series ya se guardan en Room al registrarlas; lo que se perdía al
 * cerrar la app (Android la mata en segundo plano, se acaba la batería,
 * un toque cierra todo) era el hilo de la sesión: qué rutina era, qué id
 * de sesión llevaban las series y cuánto tiempo llevaba el cronómetro.
 * Este borrador guarda solo ese hilo, en local, y se borra al finalizar
 * o al descartar el entreno. Sin servidor ni cuenta: funciona offline.
 */
package com.gym.app.domain.model

/**
 * @brief Sustitución aplicada en la sesión por máquina ocupada.
 *
 * Se guarda para que al retomar el entreno el bloque siga siendo el
 * ejercicio sustituto y las series ya hechas sigan contando en él.
 *
 * @property ejercicioOriginalId Ejercicio del bloque en la rutina.
 * @property ejercicioSustitutoId Ejercicio similar elegido en su lugar.
 * @property maquinaId Máquina del sustituto, si la tiene.
 */
data class SustitucionSesionGuardada(
    val ejercicioOriginalId: String,
    val ejercicioSustitutoId: String,
    val maquinaId: String? = null
)

/**
 * @brief Hilo de un entreno en vivo sin finalizar.
 *
 * El cronómetro se guarda como [inicioEpochMs] más [ultimaActividadEpochMs]:
 * el tiempo que cuenta es el transcurrido hasta la última actividad
 * (registrar una serie, sustituir, retomar). El rato que la app estuvo
 * cerrada no infla la duración del entreno al retomarlo.
 *
 * @property rutinaId Rutina que se estaba ejecutando.
 * @property sesionId Id de sesión que llevan las series ya registradas.
 * @property nombreRutina Nombre visible, para enseñar el aviso sin cargar
 * la rutina (que podría haberse borrado entretanto).
 * @property inicioEpochMs Inicio virtual: ahora menos el tiempo ya contado.
 * @property ultimaActividadEpochMs Último momento con actividad real.
 * @property ejercicioActualId Ejercicio de la última serie, si lo hay.
 * @property sustituciones Sustituciones por máquina ocupada ya aplicadas.
 */
data class BorradorSesionActiva(
    val rutinaId: String,
    val sesionId: String,
    val nombreRutina: String,
    val inicioEpochMs: Long,
    val ultimaActividadEpochMs: Long,
    val ejercicioActualId: String? = null,
    val sustituciones: List<SustitucionSesionGuardada> = emptyList()
) {

    /** Si el borrador tiene sentido y se puede retomar. */
    val esValido: Boolean
        get() = rutinaId.isNotBlank() && sesionId.isNotBlank() &&
            inicioEpochMs > 0L && ultimaActividadEpochMs >= inicioEpochMs

    /** Segundos de entreno ya contados hasta la última actividad. */
    val segundosContados: Long
        get() = ((ultimaActividadEpochMs - inicioEpochMs) / 1_000L)
            .coerceAtLeast(0L)

    /**
     * @brief Inicio virtual para retomar ahora sin contar el tiempo cerrado.
     * @param ahoraEpochMs Instante actual en epoch millis.
     */
    fun inicioVirtualAlRetomar(ahoraEpochMs: Long): Long =
        ahoraEpochMs - segundosContados * 1_000L

    /**
     * @brief Marca actividad ahora ajustando el inicio a los segundos que
     * lleva el cronómetro, para que el borrador siempre refleje el tiempo
     * real contado hasta este momento.
     * @param ahoraEpochMs Instante actual en epoch millis.
     * @param segundosTranscurridos Segundos del cronómetro en este momento.
     * @param ejercicioActualId Ejercicio actual, o el guardado si es null.
     * @param sustituciones Sustituciones vigentes, o las guardadas si es null.
     */
    fun conActividad(
        ahoraEpochMs: Long,
        segundosTranscurridos: Long,
        ejercicioActualId: String? = null,
        sustituciones: List<SustitucionSesionGuardada>? = null
    ): BorradorSesionActiva = copy(
        inicioEpochMs = ahoraEpochMs -
            segundosTranscurridos.coerceAtLeast(0L) * 1_000L,
        ultimaActividadEpochMs = ahoraEpochMs,
        ejercicioActualId = ejercicioActualId ?: this.ejercicioActualId,
        sustituciones = sustituciones ?: this.sustituciones
    )

    /**
     * @brief Texto llano de cuánto hace de la última actividad:
     * «ahora mismo», «hace 5 min», «hace 1 h 20 min» o «hace 2 días».
     * @param ahoraEpochMs Instante actual en epoch millis.
     */
    fun textoAntiguedad(ahoraEpochMs: Long): String {
        val minutos = ((ahoraEpochMs - ultimaActividadEpochMs) / 60_000L)
            .coerceAtLeast(0L)
        return when {
            minutos < 1L -> "ahora mismo"
            minutos < 60L -> "hace $minutos min"
            minutos < 24L * 60L -> {
                val horas = minutos / 60L
                val resto = minutos % 60L
                if (resto == 0L) "hace $horas h" else "hace $horas h $resto min"
            }
            else -> {
                val dias = minutos / (24L * 60L)
                if (dias == 1L) "hace 1 día" else "hace $dias días"
            }
        }
    }
}
