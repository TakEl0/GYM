/**
 * @file RepositorioTestsTiempoRoom.kt
 * @brief Implementación local (Room) de los tests de tiempo.
 *
 * Funciona sin cuenta y sin conexión; nada se sube. Las filas con un
 * tipo desconocido o una fecha ilegible se descartan al leer en vez
 * de romper la pantalla de evolución: un dato dañado no debe tumbar
 * el resto del historial.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadResultadoTestTiempo
import com.gym.app.domain.model.ResultadoTestTiempo
import com.gym.app.domain.model.TipoTestTiempo
import com.gym.app.domain.repository.RepositorioTestsTiempo
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repositorio Room de tests de tiempo.
 *
 * @param context Contexto para obtener la base de datos local.
 */
class RepositorioTestsTiempoRoom(private val context: Context) :
    RepositorioTestsTiempo {

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override fun observarTodos(): Flow<List<ResultadoTestTiempo>> =
        db.daoResultadoTestTiempo().observarTodos("local_user").map { filas ->
            filas.mapNotNull { fila ->
                val tipo = runCatching {
                    TipoTestTiempo.valueOf(fila.tipo)
                }.getOrNull() ?: return@mapNotNull null
                val fecha = runCatching {
                    LocalDate.parse(fila.fechaDia)
                }.getOrNull() ?: return@mapNotNull null
                ResultadoTestTiempo(
                    id = fila.id,
                    tipo = tipo,
                    nombrePersonalizado = fila.nombrePersonalizado,
                    segundos = fila.segundos,
                    fecha = fecha,
                    creadoEpochMs = fila.creadoEpochMs,
                    pesoKg = fila.pesoKg,
                    notas = fila.notas
                )
            }
        }

    override suspend fun guardar(resultado: ResultadoTestTiempo) {
        db.daoResultadoTestTiempo().insertar(
            EntidadResultadoTestTiempo(
                id = resultado.id,
                userId = "local_user",
                tipo = resultado.tipo.name,
                nombrePersonalizado = resultado.nombrePersonalizado
                    ?.trim()?.takeIf { it.isNotEmpty() },
                segundos = resultado.segundos,
                fechaDia = resultado.fecha.toString(),
                creadoEpochMs = resultado.creadoEpochMs,
                pesoKg = resultado.pesoKg,
                notas = resultado.notas?.trim()?.takeIf { it.isNotEmpty() },
                sincronizado = false
            )
        )
    }

    override suspend fun eliminar(resultado: ResultadoTestTiempo) {
        db.daoResultadoTestTiempo().eliminar(resultado.id)
    }
}
