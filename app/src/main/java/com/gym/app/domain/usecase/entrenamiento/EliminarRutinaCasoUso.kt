/**
 * @file EliminarRutinaCasoUso.kt
 * @brief Caso de uso de eliminación de una rutina de entrenamiento.
 * Borra la rutina y sus bloques de la persistencia local; las sesiones ya
 * entrenadas con ella se conservan (guardan su propio resumen).
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.domain.repository.RepositorioRutina
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * @class EliminarRutinaCasoUso
 * @brief Elimina una rutina por su identificador.
 *
 * @property repositorioRutina Puerto de persistencia de las rutinas.
 * @property dispatcher Dispatcher sobre el que se elimina (por defecto IO).
 */
class EliminarRutinaCasoUso(
    private val repositorioRutina: RepositorioRutina,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * @brief Elimina la rutina indicada.
     * @param rutinaId Identificador de la rutina a eliminar.
     * @return [Result] con éxito (Unit) o el error de validación o persistencia.
     */
    suspend fun ejecutar(rutinaId: String): Result<Unit> = withContext(dispatcher) {
        if (rutinaId.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException(MENSAJE_ID_VACIO)
            )
        }
        try {
            repositorioRutina.eliminarRutina(rutinaId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        /** Mensaje de error cuando se intenta eliminar sin identificador. */
        const val MENSAJE_ID_VACIO: String = "No se indicó qué rutina eliminar."
    }
}
