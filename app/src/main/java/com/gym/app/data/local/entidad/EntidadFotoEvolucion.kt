/**
 * @file EntidadFotoEvolucion.kt
 * @brief Entidad Room de fotos de evolución. Solo guarda el nombre del
 * archivo dentro del almacenamiento interno: la foto nunca se sube.
 */
package com.gym.app.data.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fotos_evolucion",
    indices = [Index(value = ["userId", "fechaDia"])]
)
data class EntidadFotoEvolucion(
    @PrimaryKey
    val id: String,
    val userId: String,
    val fechaDia: String,
    val vista: String,
    val nombreArchivo: String,
    val sincronizado: Boolean = false
)
