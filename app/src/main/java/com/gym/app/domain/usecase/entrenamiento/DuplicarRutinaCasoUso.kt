/**
 * @file DuplicarRutinaCasoUso.kt
 * @brief Caso de uso de duplicado de una rutina de entrenamiento.
 * Crea una copia independiente (ids nuevos para la rutina y sus bloques)
 * para poder variar una rutina sin perder la original, p. ej. la versión
 * A y la B de un mismo día.
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.domain.model.Rutina
import com.gym.app.domain.repository.RepositorioRutina
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * @class DuplicarRutinaCasoUso
 * @brief Duplica una rutina con el sufijo «(copia)» en el nombre.
 *
 * La copia conserva descripción, días y bloques (con ids nuevos, para que
 * editarla no toque la original) y se persiste en local.
 *
 * @property repositorioRutina Puerto de persistencia de las rutinas.
 * @property dispatcher Dispatcher sobre el que se duplica (por defecto IO).
 */
class DuplicarRutinaCasoUso(
    private val repositorioRutina: RepositorioRutina,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * @brief Duplica la rutina indicada y guarda la copia.
     * @param rutina Rutina original a duplicar.
     * @return [Result] con la copia ya guardada o el error de persistencia.
     */
    suspend fun ejecutar(rutina: Rutina): Result<Rutina> = withContext(dispatcher) {
        val copia = rutina.copy(
            id = UUID.randomUUID().toString(),
            nombre = "${rutina.nombre.trim()} $SUFIJO_COPIA",
            bloques = rutina.bloques.map { bloque ->
                bloque.copy(id = UUID.randomUUID().toString())
            }
        )
        try {
            repositorioRutina.guardarRutina(copia)
            Result.success(copia)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        /** Sufijo que se añade al nombre de la rutina duplicada. */
        const val SUFIJO_COPIA: String = "(copia)"
    }
}
