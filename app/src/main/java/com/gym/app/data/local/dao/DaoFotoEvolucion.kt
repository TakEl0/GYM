/**
 * @file DaoFotoEvolucion.kt
 * @brief DAO Room para fotos de evolución guardadas solo en el móvil.
 */
package com.gym.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gym.app.data.local.entidad.EntidadFotoEvolucion
import kotlinx.coroutines.flow.Flow

@Dao
interface DaoFotoEvolucion {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(foto: EntidadFotoEvolucion)

    @Query(
        "SELECT * FROM fotos_evolucion WHERE userId = :userId " +
            "ORDER BY fechaDia DESC"
    )
    fun observarTodas(userId: String): Flow<List<EntidadFotoEvolucion>>

    @Query("DELETE FROM fotos_evolucion WHERE id = :id")
    suspend fun eliminar(id: String)
}
