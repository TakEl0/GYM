/**
 * @file DaoRegistroAdherencia.kt
 * @brief DAO Room para registros de adherencia nutricional.
 */
package com.gym.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gym.app.data.local.entidad.EntidadRegistroAdherencia
import kotlinx.coroutines.flow.Flow

@Dao
interface DaoRegistroAdherencia {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(registro: EntidadRegistroAdherencia)

    @Query(
        "SELECT * FROM registros_adherencia " +
            "WHERE userId = :userId AND fechaDia = :fechaDia ORDER BY tipoIngesta"
    )
    fun observarDia(userId: String, fechaDia: String): Flow<List<EntidadRegistroAdherencia>>

    @Query(
        "SELECT * FROM registros_adherencia " +
            "WHERE userId = :userId AND fechaDia >= :desde AND fechaDia <= :hasta " +
            "ORDER BY fechaDia, tipoIngesta"
    )
    fun observarRango(
        userId: String,
        desde: String,
        hasta: String
    ): Flow<List<EntidadRegistroAdherencia>>

    @Query(
        "DELETE FROM registros_adherencia " +
            "WHERE userId = :userId AND fechaDia = :fechaDia AND tipoIngesta = :tipoIngesta"
    )
    suspend fun eliminar(userId: String, fechaDia: String, tipoIngesta: String)
}
