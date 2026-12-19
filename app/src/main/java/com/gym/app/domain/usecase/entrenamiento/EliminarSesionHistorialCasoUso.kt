/**
 * @file EliminarSesionHistorialCasoUso.kt
 * @brief Caso de uso de borrado de una sesión del historial junto con sus series.
 *
 * Borrar solo la fila de la sesión dejaría sus series huérfanas contando para
 * récords, carga sugerida y evolución de un entreno que el usuario ha tirado;
 * por eso se borran primero las series y después la sesión. Si algo falla a
 * mitad, la sesión sigue visible en el historial y el borrado se puede
 * reintentar, en vez de desaparecer a medias en silencio.
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.domain.repository.RepositorioSerieRealizada
import com.gym.app.domain.repository.RepositorioSesionEntrenamiento
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * @class EliminarSesionHistorialCasoUso
 * @brief Elimina una sesión del historial y todas sus series realizadas.
 *
 * @property repositorioSesionEntrenamiento Puerto de sesiones del historial.
 * @property repositorioSerieRealizada Puerto de series, opcional: sin él solo
 * se borra la sesión (entornos de prueba sin series).
 * @property dispatcher Dispatcher de ejecución (por defecto IO).
 */
class EliminarSesionHistorialCasoUso(
    private val repositorioSesionEntrenamiento: RepositorioSesionEntrenamiento,
    private val repositorioSerieRealizada: RepositorioSerieRealizada? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * @brief Elimina la sesión indicada y sus series.
     * @param sesionId Identificador de la sesión a eliminar.
     * @return [Result] de éxito, o el error (id vacío o fallo de persistencia).
     */
    suspend fun ejecutar(sesionId: String): Result<Unit> = withContext(dispatcher) {
        try {
            require(sesionId.isNotBlank()) { MENSAJE_ID_VACIO }
            val series = repositorioSerieRealizada
                ?.observarPorSesion(sesionId)?.first()
                ?: emptyList()
            series.forEach { serie ->
                repositorioSerieRealizada?.eliminarSerie(serie.id)
            }
            repositorioSesionEntrenamiento.eliminarSesion(sesionId)
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Result.failure(e)
        }
    }

    companion object {
        /** Mensaje cuando se intenta eliminar sin identificador de sesión. */
        const val MENSAJE_ID_VACIO: String = "No se pudo eliminar: falta la sesión."
    }
}
