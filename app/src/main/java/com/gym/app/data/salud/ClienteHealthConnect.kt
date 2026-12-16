/**
 * @file ClienteHealthConnect.kt
 * @brief Acceso a Health Connect: estado, permisos, lectura y escritura.
 *
 * Health Connect es el almacén de salud del móvil (Android 14+ integrado;
 * Android 8-13 con la app Health Connect). GYM lee sueño, pasos, frecuencia
 * cardíaca, peso y entrenamientos con permiso por tipo de dato, y escribe
 * sus sesiones de entrenamiento para que aparezcan en el sistema de salud.
 *
 * Huawei Health NO sincroniza con Health Connect de forma oficial: los datos
 * del reloj Huawei solo llegan aquí si el usuario usa un puente de terceros
 * (p. ej. Health Sync). La interfaz lo explica en claro; este cliente no
 * promete sincronización directa con Huawei.
 */
package com.gym.app.data.salud

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.gym.app.domain.model.EstadoHealthConnect
import com.gym.app.domain.model.ResumenSalud
import com.gym.app.domain.usecase.salud.EntrenamientoSimple
import com.gym.app.domain.usecase.salud.SesionSuenoSimple
import com.gym.app.domain.usecase.salud.construirResumenSalud
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * @brief Cliente de Health Connect de GYM.
 * @param contexto Contexto de aplicación.
 */
class ClienteHealthConnect(private val contexto: Context) {

    /** Permisos que pide GYM: lectura por tipo de dato + escritura de entrenos. */
    val permisos: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    )

    /**
     * @brief Estado de Health Connect en este móvil, sin tocar nada.
     * @return Disponible, no disponible o actualización necesaria.
     */
    fun estado(): EstadoHealthConnect =
        when (HealthConnectClient.getSdkStatus(contexto)) {
            HealthConnectClient.SDK_AVAILABLE -> EstadoHealthConnect.DISPONIBLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                EstadoHealthConnect.ACTUALIZACION_NECESARIA
            else -> EstadoHealthConnect.NO_DISPONIBLE
        }

    private fun cliente(): HealthConnectClient? =
        if (estado() == EstadoHealthConnect.DISPONIBLE) {
            HealthConnectClient.getOrCreate(contexto)
        } else {
            null
        }

    /**
     * @brief Permisos ya concedidos por el usuario.
     * @return Conjunto de permisos concedidos (vacío si no hay Health Connect).
     */
    suspend fun permisosConcedidos(): Set<String> =
        cliente()?.permissionController?.getGrantedPermissions() ?: emptySet()

    /**
     * @brief Lee el resumen de salud: pasos y pulsaciones de hoy, sueño de
     * anoche, último peso y entrenamientos de los últimos 7 días.
     *
     * Cada tipo de dato se lee solo si su permiso está concedido; lo demás
     * queda a null. Si Health Connect no está disponible, resumen vacío.
     *
     * @return Resumen listo para mostrar.
     */
    suspend fun leerResumen(): ResumenSalud {
        val cliente = cliente() ?: return ResumenSalud()
        val concedidos = runCatching { cliente.permissionController.getGrantedPermissions() }
            .getOrDefault(emptySet())
        val zona = ZoneId.systemDefault()
        val ahora = Instant.now()
        val inicioHoy = LocalDate.now(zona).atStartOfDay(zona).toInstant()

        val pasos = if (HealthPermission.getReadPermission(StepsRecord::class) in concedidos) {
            runCatching {
                cliente.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(inicioHoy, ahora)
                    )
                )[StepsRecord.COUNT_TOTAL]
            }.getOrNull()
        } else {
            null
        }

        val sueno = if (HealthPermission.getReadPermission(SleepSessionRecord::class) in concedidos) {
            runCatching {
                cliente.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(
                            ahora.minus(Duration.ofDays(2)), ahora
                        )
                    )
                ).records.map { SesionSuenoSimple(it.startTime, it.endTime) }
            }.getOrNull()
        } else {
            null
        }

        val frecuencia = if (HealthPermission.getReadPermission(HeartRateRecord::class) in concedidos) {
            runCatching {
                cliente.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(inicioHoy, ahora)
                    )
                ).records
                    .flatMap { it.samples }
                    .sortedBy { it.time }
                    .map { it.beatsPerMinute }
            }.getOrNull()
        } else {
            null
        }

        val peso = if (HealthPermission.getReadPermission(WeightRecord::class) in concedidos) {
            runCatching {
                cliente.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.before(ahora),
                        ascendingOrder = false,
                        pageSize = 1
                    )
                ).records.firstOrNull()?.weight?.inKilograms
            }.getOrNull()
        } else {
            null
        }

        val entrenamientos =
            if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in concedidos) {
                runCatching {
                    cliente.readRecords(
                        ReadRecordsRequest(
                            recordType = ExerciseSessionRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(
                                ahora.minus(Duration.ofDays(7)), ahora
                            )
                        )
                    ).records.map { EntrenamientoSimple(it.startTime, it.endTime) }
                }.getOrNull()
            } else {
                null
            }

        return construirResumenSalud(
            pasosHoy = pasos,
            sesionesSueno = sueno,
            muestrasFrecuenciaHoy = frecuencia,
            pesoUltimoKg = peso,
            entrenamientosSemana = entrenamientos
        )
    }

    /**
     * @brief Escribe una sesión de entrenamiento de GYM en Health Connect.
     *
     * Solo si Health Connect está disponible y el permiso de escritura está
     * concedido; en cualquier otro caso no hace nada y devuelve false. Nunca
     * debe romper el guardado local de la sesión, que ya está hecho.
     *
     * @param titulo Nombre de la rutina.
     * @param inicio Inicio de la sesión.
     * @param fin Fin de la sesión (debe ser posterior al inicio).
     * @return True si se escribió en Health Connect.
     */
    suspend fun escribirEntrenamiento(titulo: String, inicio: Instant, fin: Instant): Boolean {
        if (!fin.isAfter(inicio)) return false
        val cliente = cliente() ?: return false
        val concedidos = runCatching { cliente.permissionController.getGrantedPermissions() }
            .getOrDefault(emptySet())
        if (HealthPermission.getWritePermission(ExerciseSessionRecord::class) !in concedidos) {
            return false
        }
        val zona = ZoneId.systemDefault()
        return runCatching {
            cliente.insertRecords(
                listOf(
                    ExerciseSessionRecord(
                        startTime = inicio,
                        startZoneOffset = zona.rules.getOffset(inicio),
                        endTime = fin,
                        endZoneOffset = zona.rules.getOffset(fin),
                        exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
                        title = titulo
                    )
                )
            )
            true
        }.getOrDefault(false)
    }
}
