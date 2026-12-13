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

    override fun observarTotalHoy(): Flow<Int> {
        val zona = ZoneId.systemDefault()
        val inicio = LocalDate.now(zona).atStartOfDay(zona).toInstant().toEpochMilli()
        val fin = LocalDate.now(zona).plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()
        return db.daoRegistroAgua().observarTotalEntre("local_user", inicio, fin)
    }
}
