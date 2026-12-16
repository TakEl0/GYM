/**
 * @file EntrenadorIA.kt
 * @brief Modelo de dominio del entrenador IA por reglas explicables.
 *
 * El entrenador no inventa cifras: cada recomendación nace de datos que el
 * usuario ya registró (sesiones, series, RPE, adherencia, agua, peso,
 * medidas, técnica y salud) y enseña el dato que la respalda. Sin datos
 * suficientes, lo dice y pide registrar. Sin diagnósticos médicos: muestra
 * cambios y sugiere ajustes de entrenamiento, nada más.
 */
package com.gym.app.domain.model

import java.time.LocalDate

/**
 * @enum TipoRecomendacionEntrenador
 * @brief Clase de recomendación que puede dar el entrenador.
 */
enum class TipoRecomendacionEntrenador {
    /** Toca subir carga en un ejercicio. */
    SUBIR_CARGA,

    /** Un ejercicio lleva tiempo sin progresar. */
    ESTANCAMIENTO,

    /** Semana floja de adherencia nutricional. */
    ADHERENCIA,

    /** Descanso insuficiente según sueño o racha de sesiones. */
    DESCANSO,

    /** Agua por debajo del objetivo. */
    HIDRATACION,

    /** Avisos de técnica repetidos en los análisis de vídeo. */
    TECNICA,

    /** Tendencia de peso o medidas que conviene vigilar. */
    EVOLUCION,

    /** Próxima sesión sugerida según la rutina y el último entreno. */
    PROXIMA_SESION,

    /** Récord reciente que celebrar. */
    RECORD,

    /** Faltan datos para aconsejar: pide registrar. */
    SIN_DATOS
}

/**
 * @enum PrioridadRecomendacion
 * @brief Prioridad de una recomendación en la pantalla del entrenador.
 */
enum class PrioridadRecomendacion {
    ALTA,
    MEDIA,
    BAJA
}

/**
 * @data class RecomendacionEntrenador
 * @brief Una recomendación concreta, en lenguaje llano, con su dato.
 * @param tipo Clase de recomendación.
 * @param prioridad Prioridad para ordenarla en pantalla.
 * @param titulo Qué hacer, en una frase corta.
 * @param explicacion Por qué, en lenguaje llano.
 * @param datoRespaldo El dato real registrado que la respalda. Nunca vacío:
 * sin dato no hay recomendación.
 */
data class RecomendacionEntrenador(
    val tipo: TipoRecomendacionEntrenador,
    val prioridad: PrioridadRecomendacion,
    val titulo: String,
    val explicacion: String,
    val datoRespaldo: String
)

/**
 * @data class DatosEntrenador
 * @brief Foto de los datos reales registrados que analiza el entrenador.
 * Todo viene de los repositorios locales (y de Health Connect si hay
 * permiso); ningún campo se rellena con estimaciones.
 * @param hoy Día de referencia del análisis.
 * @param sesiones Sesiones registradas (recientes o históricas).
 * @param series Series registradas, con peso, repeticiones y RPE si se anotó.
 * @param nombresEjercicio Nombre visible por id de ejercicio.
 * @param rutinas Rutinas guardadas, para sugerir la próxima sesión.
 * @param adherenciaSemana Marcas de adherencia de la semana en curso.
 * @param aguaHoyMl Agua registrada hoy, o null si no se sabe.
 * @param objetivoAguaMl Objetivo diario de agua en mililitros.
 * @param pesos Historial de peso corporal.
 * @param medidas Historial de medidas corporales.
 * @param analisisTecnica Resúmenes de técnica por vídeo guardados.
 * @param salud Resumen de Health Connect, vacío sin permiso o sin datos.
 */
data class DatosEntrenador(
    val hoy: LocalDate,
    val sesiones: List<SesionEntrenamiento> = emptyList(),
    val series: List<SerieRealizada> = emptyList(),
    val nombresEjercicio: Map<String, String> = emptyMap(),
    val rutinas: List<Rutina> = emptyList(),
    val adherenciaSemana: List<AdherenciaComida> = emptyList(),
    val aguaHoyMl: Int? = null,
    val objetivoAguaMl: Int = 2500,
    val pesos: List<RegistroPeso> = emptyList(),
    val medidas: List<RegistroMedidas> = emptyList(),
    val analisisTecnica: List<ResumenTecnicaSerie> = emptyList(),
    val salud: ResumenSalud = ResumenSalud()
) {
    /** True si no hay prácticamente nada registrado que analizar. */
    val sinDatos: Boolean
        get() = sesiones.isEmpty() && series.isEmpty() && rutinas.isEmpty() &&
            adherenciaSemana.isEmpty() && pesos.isEmpty() &&
            analisisTecnica.isEmpty() && salud.vacio &&
            (aguaHoyMl == null || aguaHoyMl == 0)
}
