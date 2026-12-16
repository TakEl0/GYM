/**
 * @file DaoResultadoTestTiempo.kt
 * @brief DAO Room para resultados de tests de tiempo guardados en local.
 */
package com.gym.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gym.app.data.local.entidad.EntidadResultadoTestTiempo
import kotlinx.coroutines.flow.Flow

/** Acceso a la tabla `resultados_test_tiempo`. */
@Dao
interface DaoResultadoTestTiempo {

    /** Inserta o reemplaza un resultado. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(resultado: EntidadResultadoTestTiempo)

    /**
     * Todos los resultados del usuario, del más reciente al más
     * antiguo, reactivo para que el historial se refresque al guardar.
     */
    @Query(
        "SELECT * FROM resultados_test_tiempo WHERE userId = :userId " +
            "ORDER BY fechaDia DESC, creadoEpochMs DESC"
    )
    fun observarTodos(userId: String): Flow<List<EntidadResultadoTestTiempo>>

    /** Elimina un resultado por su identificador. */
    @Query("DELETE FROM resultados_test_tiempo WHERE id = :id")
    suspend fun eliminar(id: String)
}
