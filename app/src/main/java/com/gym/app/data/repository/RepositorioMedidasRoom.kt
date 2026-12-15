/**
 * @file RepositorioMedidasRoom.kt
 * @brief Implementación local (Room) de las medidas corporales.
 * Funciona sin cuenta y sin conexión; la sincronización llegará con Supabase.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadRegistroMedidas
import com.gym.app.domain.model.RegistroMedidas
import com.gym.app.domain.repository.RepositorioMedidas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

class RepositorioMedidasRoom(private val context: Context) : RepositorioMedidas {

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override suspend fun guardar(registro: RegistroMedidas) {
        require(registro.tieneAlgunaMedida) { "Informa al menos una medida" }
        db.daoRegistroMedidas().insertar(
            EntidadRegistroMedidas(
                id = "local_user_${registro.fecha}",
                userId = "local_user",
                fechaDia = registro.fecha.toString(),
                cinturaCm = registro.cinturaCm,
                pechoCm = registro.pechoCm,
                brazoCm = registro.brazoCm,
                musloCm = registro.musloCm,
                caderaCm = registro.caderaCm
            )
        )
    }

    override fun observarHistorial(): Flow<List<RegistroMedidas>> =
        db.daoRegistroMedidas().observarHistorial("local_user").map { filas ->
            filas.map { fila ->
                RegistroMedidas(
                    fecha = LocalDate.parse(fila.fechaDia),
                    cinturaCm = fila.cinturaCm,
                    pechoCm = fila.pechoCm,
                    brazoCm = fila.brazoCm,
                    musloCm = fila.musloCm,
                    caderaCm = fila.caderaCm
                )
            }
        }

    override suspend fun eliminar(fecha: LocalDate) {
        db.daoRegistroMedidas().eliminar("local_user", fecha.toString())
    }
}
