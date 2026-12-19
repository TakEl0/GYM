/**
 * @file AgendaEntrenos.kt
 * @brief Agenda real de entrenos: sesiones hechas y rutinas previstas.
 *
 * Hasta ahora la Agenda y el Inicio leían solo la tabla de entrenamientos
 * importados (Naturvitia), así que una sesión hecha en el entrenamiento en
 * vivo no aparecía en el calendario y el contador semanal contaba todos
 * los entrenos completos de la historia, no los de la semana. Este modelo
 * puro cruza las tres fuentes reales sin inventar nada:
 *
 * - Sesiones realizadas ([SesionEntrenamiento]): lo que de verdad se hizo.
 * - Rutinas con días de semana ([Rutina.diasSemana], 1 = lunes): lo previsto.
 * - Entrenamientos importados ([Entrenamiento]): se siguen enseñando tal
 *   cual, sin duplicar una sesión real con el mismo nombre y día.
 */
package com.gym.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * @class DiaAgenda
 * @brief Todo lo que la agenda sabe de un día concreto.
 * @property fecha Día consultado.
 * @property sesionesHechas Sesiones reales registradas ese día, recientes primero.
 * @property rutinasPrevistas Rutinas cuyo día de semana coincide con la fecha.
 * @property entrenosImportados Entrenamientos importados de ese día que no
 * duplican una sesión real ya registrada.
 */
data class DiaAgenda(
    val fecha: LocalDate,
    val sesionesHechas: List<SesionEntrenamiento> = emptyList(),
    val rutinasPrevistas: List<Rutina> = emptyList(),
    val entrenosImportados: List<Entrenamiento> = emptyList()
) {
    /** True si ese día hay algo que enseñar (hecho, previsto o importado). */
    val tieneActividad: Boolean
        get() = sesionesHechas.isNotEmpty() ||
            rutinasPrevistas.isNotEmpty() ||
            entrenosImportados.isNotEmpty()

    /**
     * Rutinas previstas que aún no constan hechas ese día. En un día pasado
     * significa «sin registrar», no necesariamente «no entrenó»: la app solo
     * afirma lo que tiene guardado.
     */
    val previstasSinRegistrar: List<Rutina>
        get() {
            val nombresHechos = sesionesHechas.map { it.nombreRutina.trim().lowercase() }.toSet()
            return rutinasPrevistas.filter { it.nombre.trim().lowercase() !in nombresHechos }
        }
}

/**
 * @class ResumenSemanaAgenda
 * @brief Semana real (lunes a domingo) para el Inicio.
 * @property sesionesCompletadas Sesiones completas registradas esta semana.
 * @property sesionesPrevistas Días de rutina previstos en la semana.
 * @property entrenamientoDeHoy Rutina que toca hoy (o el importado de hoy).
 * @property rutinaHoyId Id de la rutina prevista hoy, para lanzarla en vivo;
 * null si lo de hoy viene solo de un entrenamiento importado.
 */
data class ResumenSemanaAgenda(
    val sesionesCompletadas: Int = 0,
    val sesionesPrevistas: Int = 0,
    val entrenamientoDeHoy: Entrenamiento? = null,
    val rutinaHoyId: String? = null
)

/** Lógica pura de la agenda, sin Android ni base de datos. */
object AgendaEntrenos {

    /** Fecha local de un epoch en milisegundos (0 o negativo = sin fecha). */
    fun fechaDeEpoch(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): LocalDate? =
        if (epochMillis <= 0L) {
            null
        } else {
            Instant.ofEpochMilli(epochMillis).atZone(zona).toLocalDate()
        }

    /** Rutinas previstas para una fecha según su día de semana (1 = lunes). */
    fun rutinasPrevistasEn(fecha: LocalDate, rutinas: List<Rutina>): List<Rutina> =
        rutinas.filter { fecha.dayOfWeek.value in it.diasSemana.distinct() }

    /** Sesiones reales de una fecha, la más reciente primero. */
    fun sesionesEn(
        fecha: LocalDate,
        sesiones: List<SesionEntrenamiento>,
        zona: ZoneId = ZoneId.systemDefault()
    ): List<SesionEntrenamiento> =
        sesiones
            .filter { fechaDeEpoch(it.fecha, zona) == fecha }
            .sortedByDescending { it.fecha }

    /** Día completo de agenda cruzando sesiones, rutinas e importados. */
    fun diaAgenda(
        fecha: LocalDate,
        sesiones: List<SesionEntrenamiento>,
        rutinas: List<Rutina>,
        importados: List<Entrenamiento>,
        zona: ZoneId = ZoneId.systemDefault()
    ): DiaAgenda {
        val hechas = sesionesEn(fecha, sesiones, zona)
        val nombresHechos = hechas.map { it.nombreRutina.trim().lowercase() }.toSet()
        return DiaAgenda(
            fecha = fecha,
            sesionesHechas = hechas,
            rutinasPrevistas = rutinasPrevistasEn(fecha, rutinas),
            entrenosImportados = importados.filter { entreno ->
                fechaDeEpoch(entreno.fecha, zona) == fecha &&
                    entreno.nombre.trim().lowercase() !in nombresHechos
            }
        )
    }

    /**
     * Días del mes que llevan punto en el calendario: sesiones hechas e
     * importados siempre; rutinas previstas solo desde hoy en adelante,
     * para no pintar como «con entreno» un día pasado que no consta hecho.
     */
    fun fechasConActividad(
        mes: YearMonth,
        sesiones: List<SesionEntrenamiento>,
        rutinas: List<Rutina>,
        importados: List<Entrenamiento>,
        hoy: LocalDate,
        zona: ZoneId = ZoneId.systemDefault()
    ): Set<LocalDate> {
        val fechas = mutableSetOf<LocalDate>()
        sesiones.forEach { sesion ->
            fechaDeEpoch(sesion.fecha, zona)
                ?.takeIf { YearMonth.from(it) == mes }
                ?.let { fechas.add(it) }
        }
        importados.forEach { entreno ->
            fechaDeEpoch(entreno.fecha, zona)
                ?.takeIf { YearMonth.from(it) == mes }
                ?.let { fechas.add(it) }
        }
        var dia = maxOf(mes.atDay(1), hoy)
        val fin = mes.atEndOfMonth()
        while (!dia.isAfter(fin)) {
            if (rutinasPrevistasEn(dia, rutinas).isNotEmpty()) fechas.add(dia)
            dia = dia.plusDays(1)
        }
        return fechas
    }

    /** Lunes de la semana que contiene la fecha. */
    fun inicioSemana(fecha: LocalDate): LocalDate =
        fecha.minusDays((fecha.dayOfWeek.value - 1).toLong())

    /**
     * Resumen semanal real: completadas solo de esta semana (lunes a
     * domingo, domingo incluido) y previstas según los días de rutina.
     * Sin rutinas con días, el total previsto es lo ya hecho, para que el
     * contador nunca enseñe un «3/0» ni un total inventado.
     */
    fun resumenSemana(
        hoy: LocalDate,
        sesiones: List<SesionEntrenamiento>,
        rutinas: List<Rutina>,
        importadoDeHoy: Entrenamiento? = null,
        zona: ZoneId = ZoneId.systemDefault()
    ): ResumenSemanaAgenda {
        val lunes = inicioSemana(hoy)
        val domingo = lunes.plusDays(6)
        val completadas = sesiones.count { sesion ->
            val fecha = fechaDeEpoch(sesion.fecha, zona)
            sesion.completo && fecha != null && !fecha.isBefore(lunes) && !fecha.isAfter(domingo)
        }
        val previstas = rutinas.sumOf { it.diasSemana.distinct().count { dia -> dia in 1..7 } }
        return ResumenSemanaAgenda(
            sesionesCompletadas = completadas,
            sesionesPrevistas = maxOf(previstas, completadas),
            entrenamientoDeHoy = entrenamientoDeHoy(hoy, sesiones, rutinas, importadoDeHoy, zona),
            rutinaHoyId = rutinasPrevistasEn(hoy, rutinas).firstOrNull()?.id
        )
    }

    /**
     * Lo que toca hoy: primero la rutina prevista hoy por día de semana
     * (marcada completa si ya hay sesión suya registrada hoy); si no hay
     * rutina de hoy, el entrenamiento importado de hoy, si existe.
     */
    fun entrenamientoDeHoy(
        hoy: LocalDate,
        sesiones: List<SesionEntrenamiento>,
        rutinas: List<Rutina>,
        importadoDeHoy: Entrenamiento? = null,
        zona: ZoneId = ZoneId.systemDefault()
    ): Entrenamiento? {
        val rutinaHoy = rutinasPrevistasEn(hoy, rutinas).firstOrNull()
            ?: return importadoDeHoy
        val hechaHoy = sesionesEn(hoy, sesiones, zona).any { sesion ->
            sesion.completo &&
                sesion.nombreRutina.trim().equals(rutinaHoy.nombre.trim(), ignoreCase = true)
        }
        return Entrenamiento(
            id = rutinaHoy.id,
            nombre = rutinaHoy.nombre,
            grupoMuscular = listOfNotNull(
                rutinaHoy.descripcion?.takeIf { it.isNotBlank() }
            ),
            seriesTotales = rutinaHoy.bloques.sumOf { it.serie },
            ejerciciosRealizados = if (hechaHoy) rutinaHoy.bloques.size else 0,
            totalEjercicios = rutinaHoy.bloques.size,
            duracionMinutos = 0,
            completo = hechaHoy,
            fecha = hoy.atStartOfDay(zona).toInstant().toEpochMilli()
        )
    }
}
