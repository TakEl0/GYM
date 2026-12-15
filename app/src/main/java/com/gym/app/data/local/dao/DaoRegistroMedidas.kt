/**
 * @file DaoRegistroMedidas.kt
 * @brief DAO Room para medidas corporales.
 */
package com.gym.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gym.app.data.local.entidad.EntidadRegistroMedidas
import kotlinx.coroutines.flow.Flow

@Dao
interface DaoRegistroMedidas {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(registro: EntidadRegistroMedidas)

    @Query(
        "SELECT * FROM registros_medidas WHERE userId = :userId " +
            "ORDER BY fechaDia DESC"
    )
    fun observarHistorial(userId: String): Flow<List<EntidadRegistroMedidas>>

    @Query("DELETE FROM registros_medidas WHERE userId = :userId AND fechaDia = :fechaDia")
    suspend fun eliminar(userId: String, fechaDia: String)
}
