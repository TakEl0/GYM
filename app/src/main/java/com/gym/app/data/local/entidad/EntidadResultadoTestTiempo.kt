/**
 * @file EntidadResultadoTestTiempo.kt
 * @brief Entidad Room de resultados de tests de tiempo.
 *
 * Solo datos del aguante: tipo de test, nombre libre si es
 * personalizado, segundos, fecha, peso opcional y notas. Vive en
 * local como el resto de la evolución; nada se sube sin cuenta y
 * consentimiento.
 */
package com.gym.app.data.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Fila de `resultados_test_tiempo`.
 *
 * @property id Identificador único del resultado.
 * @property userId Usuario local dueño del dato.
 * @property tipo Nombre del enum `TipoTestTiempo`.
 * @property nombrePersonalizado Nombre libre del test personalizado.
 * @property segundos Tiempo aguantado, en segundos con décimas.
 * @property fechaDia Día del test en formato ISO (`yyyy-MM-dd`).
 * @property creadoEpochMs Momento en que se guardó, para ordenar
 * resultados del mismo día.
 * @property pesoKg Peso usado si el test admite carga, o null.
 * @property notas Notas opcionales del usuario.
 * @property sincronizado Si ya subió a la cuenta (Fase 3); en local, false.
 */
@Entity(
    tableName = "resultados_test_tiempo",
    indices = [Index(value = ["userId", "fechaDia"])]
)
data class EntidadResultadoTestTiempo(
    @PrimaryKey
    val id: String,
    val userId: String,
    val tipo: String,
    val nombrePersonalizado: String? = null,
    val segundos: Double,
    val fechaDia: String,
    val creadoEpochMs: Long,
    val pesoKg: Double? = null,
    val notas: String? = null,
    val sincronizado: Boolean = false
)
