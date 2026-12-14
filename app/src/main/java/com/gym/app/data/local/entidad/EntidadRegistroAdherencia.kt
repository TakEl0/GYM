/**
 * @file EntidadRegistroAdherencia.kt
 * @brief Entidad Room del estado de adherencia de una comida.
 */
package com.gym.app.data.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "registros_adherencia",
    indices = [Index(value = ["userId", "fechaDia", "tipoIngesta"], unique = true)]
)
data class EntidadRegistroAdherencia(
    @PrimaryKey
    val id: String,
    val userId: String,
    val fechaDia: String, // yyyy-MM-dd
    val tipoIngesta: String,
    val estado: String, // CUMPLE, LIBRE, NO_CUMPLE
    val nota: String? = null,
    val sincronizado: Boolean = false
)
