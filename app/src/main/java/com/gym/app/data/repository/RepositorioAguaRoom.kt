/**
 * @file RepositorioAguaRoom.kt
 * @brief Implementación local (Room) del registro de agua.
 * Funciona sin cuenta y sin conexión; la sincronización llegará con Supabase.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadRegistroAgua
import com.gym.app.domain.repository.RepositorioAgua
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class RepositorioAguaRoom(private val context: Context) : RepositorioAgua {

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override suspend fun registrar(mililitros: Int) {
        require(mililitros > 0) { "Los mililitros deben ser positivos" }
        db.daoRegistroAgua().insertar(
            EntidadRegistroAgua(
                id = UUID.randomUUID().toString(),
                userId = "local_user",
                mililitros = mililitros,
                fecha = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deshacerUltimoDeHoy(): Boolean {
        val (inicio, fin) = rangoDeHoy()
        val id = db.daoRegistroAgua().idUltimoEntre("local_user", inicio, fin)
            ?: return false
        db.daoRegistroAgua().eliminar(id)
        return true
    }

    override fun observarTotalHoy(): Flow<Int> {
        val (inicio, fin) = rangoDeHoy()
        return db.daoRegistroAgua().observarTotalEntre("local_user", inicio, fin)
    }

    /** Inicio y fin (exclusivo) del día de hoy en milisegundos epoch. */
    private fun rangoDeHoy(): Pair<Long, Long> {
        val zona = ZoneId.systemDefault()
        val hoy = LocalDate.now(zona)
        val inicio = hoy.atStartOfDay(zona).toInstant().toEpochMilli()
        val fin = hoy.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()
        return inicio to fin
    }
}
