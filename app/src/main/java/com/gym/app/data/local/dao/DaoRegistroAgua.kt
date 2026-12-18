/**
 * @file DaoRegistroAgua.kt
 * @brief DAO Room para registros de agua.
 */
package com.gym.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gym.app.data.local.entidad.EntidadRegistroAgua
import kotlinx.coroutines.flow.Flow

@Dao
interface DaoRegistroAgua {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(registro: EntidadRegistroAgua)

    @Query(
        "SELECT COALESCE(SUM(mililitros), 0) FROM registros_agua " +
            "WHERE userId = :userId AND fecha >= :desde AND fecha < :hasta"
    )
    fun observarTotalEntre(userId: String, desde: Long, hasta: Long): Flow<Int>

    @Query("DELETE FROM registros_agua WHERE id = :id")
    suspend fun eliminar(id: String)

    /**
     * Identificador del registro de agua más reciente entre dos instantes,
     * para poder deshacer el último vaso de hoy.
     */
    @Query(
        "SELECT id FROM registros_agua " +
            "WHERE userId = :userId AND fecha >= :desde AND fecha < :hasta " +
            "ORDER BY fecha DESC LIMIT 1"
    )
    suspend fun idUltimoEntre(userId: String, desde: Long, hasta: Long): String?
}
