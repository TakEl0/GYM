/**
 * @file DaoAnalisisTecnica.kt
 * @brief DAO Room para análisis de técnica por vídeo.
 */
package com.gym.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gym.app.data.local.entidad.EntidadAnalisisTecnica
import kotlinx.coroutines.flow.Flow

@Dao
interface DaoAnalisisTecnica {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(analisis: EntidadAnalisisTecnica)

    @Query(
        "SELECT * FROM analisis_tecnica WHERE userId = :userId " +
            "ORDER BY fechaHoraEpochMs DESC"
    )
    fun observarHistorial(userId: String): Flow<List<EntidadAnalisisTecnica>>

    @Query("DELETE FROM analisis_tecnica WHERE id = :id")
    suspend fun eliminar(id: String)
}
