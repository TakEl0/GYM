/**
 * @file EntidadRegistroAgua.kt
 * @brief Entidad Room de un registro de agua bebida.
 */
package com.gym.app.data.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "registros_agua",
    indices = [Index(value = ["userId", "fecha"])]
)
data class EntidadRegistroAgua(
    @PrimaryKey
    val id: String,
    val userId: String,
    val mililitros: Int,
    val fecha: Long, // epoch millis
    val sincronizado: Boolean = false
)
