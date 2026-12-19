/**
 * @file RepositorioAguaRoom.kt
 * @brief Implementación local (Room) del registro de agua.
 * Funciona sin cuenta y sin conexión; la sincronización llegará con Supabase.
 * El agua se puede anotar y corregir en días pasados (nunca futuros):
 * cada registro guarda su instante, así que un día pasado se anota a
 * mediodía de ese día y entra en su total sin tocar el de hoy.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadRegistroAgua
import com.gym.app.domain.repository.RepositorioAgua
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

class RepositorioAguaRoom(private val context: Context) : RepositorioAgua {

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override suspend fun registrar(mililitros: Int) {
        registrarEnFecha(LocalDate.now(), mililitros)
    }

    override suspend fun registrarEnFecha(fecha: LocalDate, mililitros: Int) {
        require(mililitros > 0) { "Los mililitros deben ser positivos" }
        require(!fecha.isAfter(LocalDate.now())) {
            "No se puede registrar agua de un día que aún no ha llegado."
        }
        db.daoRegistroAgua().insertar(
            EntidadRegistroAgua(
                id = UUID.randomUUID().toString(),
                userId = "local_user",
                mililitros = mililitros,
                fecha = instanteDelRegistro(fecha)
            )
        )
    }

    override suspend fun deshacerUltimoDeHoy(): Boolean =
        deshacerUltimoEnFecha(LocalDate.now())

    override suspend fun deshacerUltimoEnFecha(fecha: LocalDate): Boolean {
        val (inicio, fin) = rangoDelDia(fecha)
        val id = db.daoRegistroAgua().idUltimoEntre("local_user", inicio, fin)
            ?: return false
        db.daoRegistroAgua().eliminar(id)
        return true
    }

    override fun observarTotalHoy(): Flow<Int> =
        observarTotalEnFecha(LocalDate.now())

    override fun observarTotalEnFecha(fecha: LocalDate): Flow<Int> {
        val (inicio, fin) = rangoDelDia(fecha)
        return db.daoRegistroAgua().observarTotalEntre("local_user", inicio, fin)
    }

    /**
     * Instante que se guarda: hoy, ahora mismo; un día pasado, a mediodía
     * de ese día (dentro de su rango y ordenado tras lo ya anotado).
     */
    private fun instanteDelRegistro(fecha: LocalDate): Long {
        val zona = ZoneId.systemDefault()
        return if (fecha == LocalDate.now(zona)) {
            System.currentTimeMillis()
        } else {
            fecha.atTime(LocalTime.NOON).atZone(zona).toInstant().toEpochMilli()
        }
    }

    /** Inicio y fin (exclusivo) del día indicado en milisegundos epoch. */
    private fun rangoDelDia(fecha: LocalDate): Pair<Long, Long> {
        val zona = ZoneId.systemDefault()
        val inicio = fecha.atStartOfDay(zona).toInstant().toEpochMilli()
        val fin = fecha.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()
        return inicio to fin
    }
}
