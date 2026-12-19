/**
 * @file ObtenerDetalleSesionCasoUso.kt
 * @brief Caso de uso de detalle de una sesión del historial: sus series reales
 * agrupadas por ejercicio, para poder revisar en el historial qué se hizo
 * exactamente (pesos, repeticiones, calentamiento y RPE), no solo el total.
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioSerieRealizada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * @data class EjercicioDetalleSesion
 * @brief Series de un ejercicio dentro del detalle de una sesión.
 *
 * @property ejercicioId Identificador del ejercicio.
 * @property nombre Nombre legible (catálogo) o el id si ya no está en él.
 * @property series Series del ejercicio en orden de ejecución (calentamiento
 * incluido, marcado por [SerieRealizada.esCalentamiento]).
 * @property volumenKg Volumen efectivo del ejercicio: Σ (peso × reps) sin
 * contar el calentamiento.
 * @property mejorSerieId Id de la mejor serie efectiva (mayor peso, desempate
 * por repeticiones), o null si solo hubo calentamiento.
 */
data class EjercicioDetalleSesion(
    val ejercicioId: String,
    val nombre: String,
    val series: List<SerieRealizada>,
    val volumenKg: Double,
    val mejorSerieId: String?
)

/**
 * @data class DetalleSesion
 * @brief Detalle completo de una sesión del historial.
 *
 * @property sesionId Identificador de la sesión.
 * @property ejercicios Ejercicios en el orden en que se ejecutaron.
 * @property volumenTotalKg Volumen efectivo total: Σ (peso × reps).
 * @property seriesEfectivas Número de series efectivas.
 * @property seriesCalentamiento Número de series de calentamiento.
 * @property repeticionesTotales Repeticiones efectivas totales.
 * @property rpeMedio RPE medio de las series efectivas que lo anotaron, o null.
 */
data class DetalleSesion(
    val sesionId: String,
    val ejercicios: List<EjercicioDetalleSesion>,
    val volumenTotalKg: Double,
    val seriesEfectivas: Int,
    val seriesCalentamiento: Int,
    val repeticionesTotales: Int,
    val rpeMedio: Double?
) {
    /** True si la sesión no tiene series guardadas (p. ej. registro manual). */
    val sinSeries: Boolean get() = ejercicios.isEmpty()
}

/**
 * @class ObtenerDetalleSesionCasoUso
 * @brief Lee las series de una sesión y las agrupa por ejercicio para el historial.
 *
 * El orden de ejercicios es el de primera aparición en el tiempo (el orden en
 * que se entrenó), y dentro de cada ejercicio las series van por número de
 * serie y fecha. El calentamiento se enseña pero no suma volumen, igual que
 * en el resumen de fin de sesión. Una sesión sin series (registrada a mano)
 * devuelve un detalle vacío válido, no un error: la pantalla lo explica.
 *
 * @property repositorioSerieRealizada Puerto de acceso a las series.
 * @property repositorioEjercicio Puerto del catálogo (nombres), opcional: sin
 * él se usa el identificador como nombre.
 * @property dispatcher Dispatcher de ejecución (por defecto IO).
 */
class ObtenerDetalleSesionCasoUso(
    private val repositorioSerieRealizada: RepositorioSerieRealizada,
    private val repositorioEjercicio: RepositorioEjercicio? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * @brief Obtiene el detalle agrupado de la sesión indicada.
     * @param sesionId Identificador de la sesión del historial.
     * @return [Result] con el [DetalleSesion] o el error de lectura.
     */
    suspend fun ejecutar(sesionId: String): Result<DetalleSesion> =
        withContext(dispatcher) {
            try {
                val series = repositorioSerieRealizada.observarPorSesion(sesionId)
                    .first()
                    .sortedWith(
                        compareBy<SerieRealizada> { it.fecha }
                            .thenBy { it.numeroSerie }
                    )
                val nombresPorId = repositorioEjercicio
                    ?.observarEjercicios()?.first()
                    ?.associate { it.id to it.nombre }
                    ?: emptyMap()

                // groupBy conserva el orden de primera aparición: el orden
                // real en que se ejecutaron los ejercicios.
                val ejercicios = series.groupBy { it.ejercicioId }
                    .map { (ejercicioId, seriesDelEjercicio) ->
                        val ordenadas = seriesDelEjercicio.sortedWith(
                            compareBy<SerieRealizada> { it.numeroSerie }
                                .thenBy { it.fecha }
                        )
                        val efectivas = ordenadas.filter { !it.esCalentamiento }
                        EjercicioDetalleSesion(
                            ejercicioId = ejercicioId,
                            nombre = nombresPorId[ejercicioId] ?: ejercicioId,
                            series = ordenadas,
                            volumenKg = efectivas.sumOf { it.pesoKg * it.repeticiones },
                            mejorSerieId = efectivas.maxWithOrNull(
                                compareBy<SerieRealizada> { it.pesoKg }
                                    .thenBy { it.repeticiones }
                            )?.id
                        )
                    }

                val efectivas = series.filter { !it.esCalentamiento }
                val rpes = efectivas.mapNotNull { it.rpe }
                Result.success(
                    DetalleSesion(
                        sesionId = sesionId,
                        ejercicios = ejercicios,
                        volumenTotalKg = efectivas.sumOf { it.pesoKg * it.repeticiones },
                        seriesEfectivas = efectivas.size,
                        seriesCalentamiento = series.size - efectivas.size,
                        repeticionesTotales = efectivas.sumOf { it.repeticiones },
                        rpeMedio = if (rpes.isEmpty()) null else rpes.average()
                    )
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Result.failure(e)
            }
        }
}
