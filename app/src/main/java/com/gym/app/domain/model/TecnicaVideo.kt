/**
 * @file TecnicaVideo.kt
 * @brief Modelo de dominio del análisis de técnica por vídeo.
 *
 * El análisis es medición, no «una IA mirando el vídeo»: un detector de pose
 * (MediaPipe Pose, en el móvil) entrega 33 puntos corporales por fotograma y
 * este modelo define esos puntos, las reglas de técnica versionadas y el
 * resumen por serie que se guarda en local. El vídeo nunca sale del móvil.
 */
package com.gym.app.domain.model

/**
 * @enum IndicePuntoCorporal
 * @brief Índices de los 33 puntos corporales de MediaPipe Pose.
 * El orden es el oficial del modelo; solo se nombran los que usa el motor de
 * reglas, el resto se conserva por su índice para no perder información.
 */
enum class IndicePuntoCorporal(val indice: Int) {
    NARIZ(0),
    HOMBRO_IZQUIERDO(11),
    HOMBRO_DERECHO(12),
    CODO_IZQUIERDO(13),
    CODO_DERECHO(14),
    MUNECA_IZQUIERDA(15),
    MUNECA_DERECHA(16),
    CADERA_IZQUIERDA(23),
    CADERA_DERECHA(24),
    RODILLA_IZQUIERDA(25),
    RODILLA_DERECHA(26),
    TOBILLO_IZQUIERDO(27),
    TOBILLO_DERECHO(28),
    TALON_IZQUIERDO(29),
    TALON_DERECHO(30),
    PUNTA_PIE_IZQUIERDA(31),
    PUNTA_PIE_DERECHA(32)
}

/**
 * @data class PuntoCorporal
 * @brief Un punto corporal en coordenadas normalizadas de la imagen (0..1).
 * @param x Posición horizontal normalizada.
 * @param y Posición vertical normalizada (0 arriba, 1 abajo, como en imagen).
 * @param z Profundidad relativa estimada por el detector, si la hay.
 * @param visibilidad Confianza de que el punto se ve en el fotograma (0..1).
 */
data class PuntoCorporal(
    val x: Double,
    val y: Double,
    val z: Double = 0.0,
    val visibilidad: Double = 1.0
)

/**
 * @data class FotogramaPose
 * @brief Puntos corporales detectados en un instante del vídeo.
 * @param instanteMs Milisegundos desde el inicio del vídeo.
 * @param puntos Los 33 puntos de MediaPipe Pose, en su orden oficial.
 */
data class FotogramaPose(
    val instanteMs: Long,
    val puntos: List<PuntoCorporal>
) {
    /** Punto por índice oficial, o null si el fotograma viene incompleto. */
    fun punto(indice: IndicePuntoCorporal): PuntoCorporal? =
        puntos.getOrNull(indice.indice)

    /** Verdadero si los puntos clave de piernas y tronco se ven con confianza. */
    val esFiable: Boolean
        get() = listOf(
            IndicePuntoCorporal.HOMBRO_IZQUIERDO, IndicePuntoCorporal.HOMBRO_DERECHO,
            IndicePuntoCorporal.CADERA_IZQUIERDA, IndicePuntoCorporal.CADERA_DERECHA,
            IndicePuntoCorporal.RODILLA_IZQUIERDA, IndicePuntoCorporal.RODILLA_DERECHA,
            IndicePuntoCorporal.TOBILLO_IZQUIERDO, IndicePuntoCorporal.TOBILLO_DERECHO
        ).all { (punto(it)?.visibilidad ?: 0.0) >= VISIBILIDAD_MINIMA }

    companion object {
        /** Confianza mínima para fiarse de un punto clave. */
        const val VISIBILIDAD_MINIMA: Double = 0.5
    }
}

/**
 * @enum PatronMovimiento
 * @brief Patrón de movimiento de un ejercicio, para analizar su técnica.
 *
 * El motor es genérico: cualquier ejercicio del catálogo se clasifica en un
 * patrón y se juzga con las reglas de ese patrón. Lo que no encaja en ninguno
 * cae en [GENERAL], con reglas de postura y control, sin inventar técnica
 * específica para un ejercicio que no conocemos.
 */
enum class PatronMovimiento(val nombreVisible: String) {
    SENTADILLA("Sentadilla"),
    BISAGRA("Bisagra / peso muerto"),
    EMPUJE_HORIZONTAL("Empuje horizontal"),
    EMPUJE_VERTICAL("Empuje vertical"),
    TIRON_HORIZONTAL("Tirón horizontal"),
    TIRON_VERTICAL("Tirón vertical"),
    ZANCADA_UNILATERAL("Zancada / unilateral"),
    AISLAMIENTO_BRAZO("Aislamiento de brazo"),
    AISLAMIENTO_PIERNA("Aislamiento de pierna"),
    CORE("Core"),
    GENERAL("General")
}

/**
 * @enum ArticulacionPrincipal
 * @brief Articulación cuyo ángulo marca el ciclo de la repetición.
 */
enum class ArticulacionPrincipal {
    RODILLA,
    CADERA,
    CODO,
    HOMBRO
}

/**
 * @enum EstadoReglaTecnica
 * @brief Resultado de una regla de técnica en una repetición.
 * SIN_DATOS no es un suspenso: es que el vídeo no permite medirlo.
 */
enum class EstadoReglaTecnica {
    BIEN,
    A_REVISAR,
    SIN_DATOS
}

/**
 * @data class ReglaTecnica
 * @brief Una regla de técnica general con sus umbrales, como dato versionado.
 *
 * Las reglas son orientaciones generales de técnica, no criterios médicos ni
 * diagnósticos: la app muestra lo medido y sugiere revisar, nada más.
 *
 * @param id Identificador estable de la regla.
 * @param patron Patrón de movimiento al que aplica.
 * @param titulo Qué se mira, en lenguaje llano.
 * @param explicacion Por qué importa y qué probar, en lenguaje llano.
 * @param umbralMinimo Valor mínimo aceptable de la medición, si aplica.
 * @param umbralMaximo Valor máximo aceptable de la medición, si aplica.
 * @param unidad Unidad de la medición («°» grados, «%» proporción).
 */
data class ReglaTecnica(
    val id: String,
    val patron: PatronMovimiento,
    val titulo: String,
    val explicacion: String,
    val umbralMinimo: Double? = null,
    val umbralMaximo: Double? = null,
    val unidad: String = "°"
)

/**
 * @data class ResultadoReglaTecnica
 * @brief Lo medido en una repetición para una regla concreta.
 * @param reglaId Regla evaluada.
 * @param estado Bien, a revisar o sin datos.
 * @param valorMedido Valor medido en la unidad de la regla, si se pudo medir.
 * @param mensaje Frase corta para el usuario, en lenguaje llano.
 */
data class ResultadoReglaTecnica(
    val reglaId: String,
    val estado: EstadoReglaTecnica,
    val valorMedido: Double?,
    val mensaje: String
)

/**
 * @data class RepeticionTecnica
 * @brief Una repetición detectada en el vídeo con su evaluación.
 * @param numero Número de repetición dentro de la serie (desde 1).
 * @param instanteInicioMs Inicio de la repetición en el vídeo.
 * @param instanteFinMs Fin de la repetición en el vídeo.
 * @param anguloPrincipalMinimoGrados Ángulo más cerrado de la articulación
 * principal del patrón.
 * @param anguloPrincipalMaximoGrados Ángulo más abierto de la articulación
 * principal del patrón.
 * @param inclinacionTroncoMaximaGrados Inclinación máxima del tronco respecto
 * a la vertical.
 * @param duracionMs Duración de la repetición.
 * @param resultados Resultado de cada regla en esta repetición.
 */
data class RepeticionTecnica(
    val numero: Int,
    val instanteInicioMs: Long,
    val instanteFinMs: Long,
    val anguloPrincipalMinimoGrados: Double?,
    val anguloPrincipalMaximoGrados: Double?,
    val inclinacionTroncoMaximaGrados: Double?,
    val duracionMs: Long,
    val resultados: List<ResultadoReglaTecnica>
)

/**
 * @data class ResumenTecnicaSerie
 * @brief Resumen de una serie analizada; es lo que se guarda en local.
 * El vídeo en sí no se guarda ni sale del móvil: solo estas cifras.
 *
 * @param id Identificador único del análisis.
 * @param ejercicioNombre Nombre del ejercicio analizado, tal cual en el catálogo.
 * @param patron Patrón con cuyas reglas se ha juzgado.
 * @param fechaHoraEpochMs Cuándo se hizo el análisis.
 * @param repeticiones Repeticiones detectadas con su evaluación.
 * @param fotogramasAnalizados Fotogramas con pose fiable usados.
 * @param versionReglas Versión del conjunto de reglas aplicado.
 * @param notaGeneral Resumen en una frase, en lenguaje llano.
 */
data class ResumenTecnicaSerie(
    val id: String,
    val ejercicioNombre: String,
    val patron: PatronMovimiento,
    val fechaHoraEpochMs: Long,
    val repeticiones: List<RepeticionTecnica>,
    val fotogramasAnalizados: Int,
    val versionReglas: Int,
    val notaGeneral: String
) {
    /** Repeticiones contadas en la serie. */
    val totalRepeticiones: Int get() = repeticiones.size

    /** Avisos «a revisar» en toda la serie. */
    val totalAvisos: Int
        get() = repeticiones.sumOf { rep ->
            rep.resultados.count { it.estado == EstadoReglaTecnica.A_REVISAR }
        }
}
