/**
 * @file DescartarBorradorSesionCasoUso.kt
 * @brief Descarte explícito de un entreno sin terminar.
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.domain.repository.RepositorioBorradorSesion
import com.gym.app.domain.repository.RepositorioSerieRealizada
import kotlinx.coroutines.flow.first

/**
 * @class DescartarBorradorSesionCasoUso
 * @brief Descarta el entreno sin terminar borrando sus series y el
 * borrador, en ese orden.
 *
 * Las series se borran de verdad: si quedaran huérfanas seguirían
 * contando como historial (carga sugerida, récords) de un entreno que
 * el usuario decidió tirar. Si borrar una serie falla, el borrador se
 * conserva para poder reintentar y no perder el hilo de lo que queda.
 *
 * @property repositorioBorradorSesion Borrador local del entreno en curso.
 * @property repositorioSerieRealizada Series registradas en la sesión.
 */
class DescartarBorradorSesionCasoUso(
    private val repositorioBorradorSesion: RepositorioBorradorSesion,
    private val repositorioSerieRealizada: RepositorioSerieRealizada
) {

    /**
     * @brief Descarta el entreno sin terminar que haya guardado.
     * Sin borrador no hace nada y no es un error.
     * @return Éxito, o el fallo al borrar series o borrador.
     */
    suspend fun ejecutar(): Result<Unit> = runCatching {
        val borrador = repositorioBorradorSesion.leerBorrador() ?: return@runCatching
        val series = repositorioSerieRealizada
            .observarPorSesion(borrador.sesionId)
            .first()
        series.forEach { serie ->
            repositorioSerieRealizada.eliminarSerie(serie.id)
        }
        repositorioBorradorSesion.limpiarBorrador()
    }
}
