/**
 * @file Evolucion.kt
 * @brief Evolución con fotos de control y tests de rendimiento.
 *
 * Las fotos viven solo en el móvil: nunca se suben sin cuenta y
 * consentimiento expreso. La app muestra cambios (fechas, peso, medidas,
 * cargas), no dictamina salud: sin diagnósticos médicos.
 */
package com.gym.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/** Vista de una foto de control de evolución. */
enum class VistaFoto(val nombreVisible: String) {
    FRENTE("Frente"),
    PERFIL("Perfil"),
    ESPALDA("Espalda")
}

/**
 * Foto de evolución guardada en el almacenamiento interno del móvil.
 * [nombreArchivo] es el nombre dentro de la carpeta privada de evolución,
 * nunca una ruta pública ni una URL.
 */
data class FotoEvolucion(
    val id: String,
    val fecha: LocalDate,
    val vista: VistaFoto,
    val nombreArchivo: String
)

/**
 * Control periódico: las fotos de una fecha con el peso y las medidas
 * registrados ese día o el último registro anterior, si los hay.
 */
data class ControlEvolucion(
    val fecha: LocalDate,
    val fotos: List<FotoEvolucion>,
    val pesoKg: Double? = null,
    val medidas: RegistroMedidas? = null
) {
    /** Foto de una vista concreta, si el control la tiene. */
    fun fotoDe(vista: VistaFoto): FotoEvolucion? = fotos.firstOrNull { it.vista == vista }
}

/**
 * Agrupa las fotos por fecha en controles, del más reciente al más
 * antiguo, adjuntando a cada uno el peso y las medidas de esa fecha o
 * del último registro anterior. Sin registro previo, quedan a null:
 * no se inventa ningún dato.
 */
fun agruparControles(
    fotos: List<FotoEvolucion>,
    pesos: List<RegistroPeso>,
    medidas: List<RegistroMedidas>
): List<ControlEvolucion> {
    val pesosOrdenados = pesos.sortedBy { it.fecha }
    val medidasOrdenadas = medidas.sortedBy { it.fecha }
    return fotos.groupBy { it.fecha }
        .entries
        .sortedByDescending { it.key }
        .map { (fecha, fotosDelDia) ->
            ControlEvolucion(
                fecha = fecha,
                fotos = fotosDelDia.sortedBy { it.vista.ordinal },
                pesoKg = pesosOrdenados.lastOrNull { !it.fecha.isAfter(fecha) }?.pesoKg,
                medidas = medidasOrdenadas.lastOrNull { !it.fecha.isAfter(fecha) }
            )
        }
}

/** Punto de la gráfica de evolución de un ejercicio: mejor 1RM estimado del día. */
data class PuntoEvolucionEjercicio(
    val fecha: LocalDate,
    val unRMEstimadoKg: Double
)

/**
 * Test de rendimiento de un ejercicio calculado desde el historial de
 * series efectivas: 1RM real (serie de 1 repetición, si la hay), 1RM
 * estimado (Epley/Brzycki), repeticiones máximas y evolución por día.
 */
data class RendimientoEjercicio(
    val ejercicioId: String,
    val nombre: String,
    val unRMRealKg: Double? = null,
    val unRMEstimadoKg: Double = 0.0,
    val repeticionesMaximas: Int = 0,
    val pesoRepeticionesMaximasKg: Double = 0.0,
    val totalSeriesEfectivas: Int = 0,
    val evolucion: List<PuntoEvolucionEjercicio> = emptyList()
)

/**
 * Calcula el rendimiento por ejercicio desde las series registradas.
 * Solo cuentan series efectivas con peso y repeticiones válidos; las de
 * calentamiento no cuentan. [nombres] resuelve el nombre visible; si un
 * ejercicio no está en el catálogo se muestra su identificador.
 */
fun calcularRendimiento(
    series: List<SerieRealizada>,
    nombres: Map<String, String> = emptyMap(),
    zona: ZoneId = ZoneId.systemDefault()
): List<RendimientoEjercicio> {
    val efectivas = series.filter {
        !it.esCalentamiento && it.pesoKg > 0.0 && it.repeticiones >= 1
    }
    return efectivas.groupBy { it.ejercicioId }
        .map { (ejercicioId, delEjercicio) ->
            val unRMReal = delEjercicio
                .filter { it.repeticiones == 1 }
                .maxOfOrNull { it.pesoKg }
            val estimado = delEjercicio.maxOf {
                if (it.repeticiones == 1) it.pesoKg
                else CalculoUnRM.calcular(it.pesoKg, it.repeticiones)
            }
            val serieRepsMax = delEjercicio.maxWithOrNull(
                compareBy<SerieRealizada> { it.repeticiones }.thenBy { it.pesoKg }
            )
            val evolucion = delEjercicio
                .groupBy { Instant.ofEpochMilli(it.fecha).atZone(zona).toLocalDate() }
                .entries
                .sortedBy { it.key }
                .map { (fecha, delDia) ->
                    PuntoEvolucionEjercicio(
                        fecha = fecha,
                        unRMEstimadoKg = delDia.maxOf {
                            if (it.repeticiones == 1) it.pesoKg
                            else CalculoUnRM.calcular(it.pesoKg, it.repeticiones)
                        }
                    )
                }
            RendimientoEjercicio(
                ejercicioId = ejercicioId,
                nombre = nombres[ejercicioId] ?: ejercicioId,
                unRMRealKg = unRMReal,
                unRMEstimadoKg = estimado,
                repeticionesMaximas = serieRepsMax?.repeticiones ?: 0,
                pesoRepeticionesMaximasKg = serieRepsMax?.pesoKg ?: 0.0,
                totalSeriesEfectivas = delEjercicio.size,
                evolucion = evolucion
            )
        }
        .sortedByDescending { it.unRMEstimadoKg }
}

/** Punto de la gráfica de un grupo muscular: volumen efectivo del día. */
data class PuntoVolumenGrupo(
    val fecha: LocalDate,
    val volumenKg: Double
)

/**
 * Rendimiento agregado de un grupo muscular desde las series efectivas:
 * volumen total (kg × repeticiones), series, mejor 1RM estimado de sus
 * ejercicios y evolución del volumen por día de entreno.
 */
data class RendimientoGrupoMuscular(
    val grupo: String,
    val volumenTotalKg: Double = 0.0,
    val totalSeriesEfectivas: Int = 0,
    val mejorUnRMEstimadoKg: Double = 0.0,
    val evolucionVolumen: List<PuntoVolumenGrupo> = emptyList()
)

/**
 * Calcula el rendimiento por grupo muscular principal. [grupos] mapea
 * ejercicio → grupo principal; las series de ejercicios sin grupo
 * conocido caen en «OTROS» para no perder volumen ni inventar grupo.
 * Solo series efectivas con peso y repeticiones válidos.
 */
fun calcularRendimientoPorGrupo(
    series: List<SerieRealizada>,
    grupos: Map<String, String> = emptyMap(),
    zona: ZoneId = ZoneId.systemDefault()
): List<RendimientoGrupoMuscular> {
    val efectivas = series.filter {
        !it.esCalentamiento && it.pesoKg > 0.0 && it.repeticiones >= 1
    }
    return efectivas.groupBy { grupos[it.ejercicioId]?.takeIf { g -> g.isNotBlank() } ?: "OTROS" }
        .map { (grupo, delGrupo) ->
            val evolucion = delGrupo
                .groupBy { Instant.ofEpochMilli(it.fecha).atZone(zona).toLocalDate() }
                .entries
                .sortedBy { it.key }
                .map { (fecha, delDia) ->
                    PuntoVolumenGrupo(
                        fecha = fecha,
                        volumenKg = delDia.sumOf { it.pesoKg * it.repeticiones }
                    )
                }
            RendimientoGrupoMuscular(
                grupo = grupo,
                volumenTotalKg = delGrupo.sumOf { it.pesoKg * it.repeticiones },
                totalSeriesEfectivas = delGrupo.size,
                mejorUnRMEstimadoKg = delGrupo.maxOf {
                    if (it.repeticiones == 1) it.pesoKg
                    else CalculoUnRM.calcular(it.pesoKg, it.repeticiones)
                },
                evolucionVolumen = evolucion
            )
        }
        .sortedByDescending { it.volumenTotalKg }
}

/** Cambio de peso entre dos controles, o null si falta el peso en alguno. */
fun cambioPesoEntreControles(
    anterior: ControlEvolucion,
    posterior: ControlEvolucion
): Double? {
    val a = anterior.pesoKg ?: return null
    val b = posterior.pesoKg ?: return null
    return b - a
}

/** Días entre dos controles (siempre positivo). */
fun diasEntreControles(a: ControlEvolucion, b: ControlEvolucion): Long =
    abs(b.fecha.toEpochDay() - a.fecha.toEpochDay())
