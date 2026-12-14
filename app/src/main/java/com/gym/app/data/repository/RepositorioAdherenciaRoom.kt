/**
 * @file RepositorioAdherenciaRoom.kt
 * @brief Implementación local (Room) de la adherencia nutricional.
 * Funciona sin cuenta y sin conexión; la sincronización llegará con Supabase.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadRegistroAdherencia
import com.gym.app.domain.model.AdherenciaComida
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.repository.RepositorioAdherencia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class RepositorioAdherenciaRoom(private val context: Context) : RepositorioAdherencia {

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override suspend fun marcar(
        fechaDia: LocalDate,
        tipoIngesta: String,
        estado: EstadoAdherencia,
        nota: String?
    ) {
        db.daoRegistroAdherencia().insertar(
            EntidadRegistroAdherencia(
                // Id determinista: una sola marca por toma y día (REPLACE la actualiza).
                id = "local_user_${fechaDia}_$tipoIngesta",
                userId = "local_user",
                fechaDia = fechaDia.toString(),
                tipoIngesta = tipoIngesta,
                estado = estado.name,
                nota = nota
            )
        )
    }

    override suspend fun desmarcar(fechaDia: LocalDate, tipoIngesta: String) {
        db.daoRegistroAdherencia().eliminar("local_user", fechaDia.toString(), tipoIngesta)
    }

    override fun observarDia(fechaDia: LocalDate): Flow<List<AdherenciaComida>> =
        db.daoRegistroAdherencia().observarDia("local_user", fechaDia.toString())
            .map { lista -> lista.map { it.aDominio() } }

    override fun observarRango(
        desde: LocalDate,
        hasta: LocalDate
    ): Flow<List<AdherenciaComida>> =
        db.daoRegistroAdherencia()
            .observarRango("local_user", desde.toString(), hasta.toString())
            .map { lista -> lista.map { it.aDominio() } }

    private fun EntidadRegistroAdherencia.aDominio(): AdherenciaComida = AdherenciaComida(
        fechaDia = fechaDia,
        tipoIngesta = tipoIngesta,
        estado = runCatching { EstadoAdherencia.valueOf(estado) }
            .getOrDefault(EstadoAdherencia.CUMPLE),
        nota = nota
    )
}
