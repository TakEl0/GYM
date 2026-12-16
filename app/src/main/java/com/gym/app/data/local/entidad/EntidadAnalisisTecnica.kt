/**
 * @file EntidadAnalisisTecnica.kt
 * @brief Entidad Room de un análisis de técnica por vídeo.
 * Solo se guardan cifras y avisos; el vídeo nunca se guarda ni sale del móvil.
 */
package com.gym.app.data.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "analisis_tecnica",
    indices = [Index(value = ["userId", "fechaHoraEpochMs"])]
)
data class EntidadAnalisisTecnica(
    @PrimaryKey
    val id: String,
    val userId: String,
    val ejercicioNombre: String,
    val patron: String,
    val fechaHoraEpochMs: Long,
    val totalRepeticiones: Int,
    val totalAvisos: Int,
    val fotogramasAnalizados: Int,
    val versionReglas: Int,
    val notaGeneral: String,
    /** Repeticiones y resultados codificados (ver RepositorioAnalisisTecnicaRoom). */
    val detalleCodificado: String,
    val sincronizado: Boolean = false
)
