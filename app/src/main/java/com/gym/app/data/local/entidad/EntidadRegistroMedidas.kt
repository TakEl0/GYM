/**
 * @file EntidadRegistroMedidas.kt
 * @brief Entidad Room de medidas corporales, una fila por día y usuario.
 */
package com.gym.app.data.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "registros_medidas",
    indices = [Index(value = ["userId", "fechaDia"], unique = true)]
)
data class EntidadRegistroMedidas(
    @PrimaryKey
    val id: String,
    val userId: String,
    val fechaDia: String,
    val cinturaCm: Double?,
    val pechoCm: Double?,
    val brazoCm: Double?,
    val musloCm: Double?,
    val caderaCm: Double?,
    val sincronizado: Boolean = false
)
