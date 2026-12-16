/**
 * @file MapeoSalud.kt
 * @brief Lógica pura de mapeo y formato de los datos de Health Connect.
 *
 * Sin dependencias de Android: recibe valores simples ya extraídos de los
 * registros de Health Connect y calcula el resumen que ve el usuario. Así se
 * prueba con tests unitarios sin móvil ni permisos.
 */
package com.gym.app.domain.usecase.salud

import com.gym.app.domain.model.ResumenSalud
import java.time.Duration
import java.time.Instant

/**
 * @brief Sesión de sueño simple (inicio y fin) para el cálculo del resumen.
 * @property inicio Inicio de la sesión de sueño.
 * @property fin Fin de la sesión de sueño.
 */
data class SesionSuenoSimple(val inicio: Instant, val fin: Instant)

/**
 * @brief Entrenamiento simple (inicio y fin) para el cálculo del resumen.
 * @property inicio Inicio del entrenamiento.
 * @property fin Fin del entrenamiento.
 */
data class EntrenamientoSimple(val inicio: Instant, val fin: Instant)

/**
 * @brief Construye el [ResumenSalud] a partir de los datos crudos leídos.
 *
 * Reglas: el sueño es la sesión más reciente que ya terminó (si hay varias
 * la misma noche, se suman las que acaban el mismo día natural en UTC de la
 * más reciente); las pulsaciones medias son la media de las muestras de hoy
 * y la última es la muestra más reciente; sin datos, null, nunca cero
 * inventado salvo pasos/entrenamientos cuando el permiso existe y la
 * consulta devolvió vacío (eso sí es un cero real).
 *
 * @param pasosHoy Pasos agregados de hoy, o null sin permiso.
 * @param sesionesSueno Sesiones de sueño recientes, o null sin permiso.
 * @param muestrasFrecuenciaHoy Muestras de pulsaciones de hoy (ppm), o null sin permiso.
 * @param pesoUltimoKg Último peso en kg, o null sin permiso o sin datos.
 * @param entrenamientosSemana Entrenamientos de los últimos 7 días, o null sin permiso.
 * @return Resumen listo para mostrar.
 */
fun construirResumenSalud(
    pasosHoy: Long?,
    sesionesSueno: List<SesionSuenoSimple>?,
    muestrasFrecuenciaHoy: List<Long>?,
    pesoUltimoKg: Double?,
    entrenamientosSemana: List<EntrenamientoSimple>?
): ResumenSalud {
    val minutosSueno = sesionesSueno
        ?.filter { it.fin.isAfter(it.inicio) }
        ?.takeIf { it.isNotEmpty() }
        ?.let { sesiones ->
            val finMasReciente = sesiones.maxOf { it.fin }
            // Suma las sesiones que terminan en las 12 h previas al fin más
            // reciente: cubre siestas y sueño partido de la misma noche.
            sesiones
                .filter { !it.fin.isBefore(finMasReciente.minus(Duration.ofHours(12))) }
                .sumOf { Duration.between(it.inicio, it.fin).toMinutes() }
        }

    val mediaFrecuencia = muestrasFrecuenciaHoy
        ?.filter { it in 20..250 }
        ?.takeIf { it.isNotEmpty() }
        ?.average()
        ?.toLong()

    return ResumenSalud(
        pasosHoy = pasosHoy,
        minutosSuenoAnoche = minutosSueno,
        frecuenciaCardiacaMediaHoy = mediaFrecuencia,
        frecuenciaCardiacaUltima = muestrasFrecuenciaHoy
            ?.filter { it in 20..250 }
            ?.lastOrNull(),
        pesoUltimoKg = pesoUltimoKg?.takeIf { it in 20.0..400.0 },
        entrenamientosSemana = entrenamientosSemana?.size,
        minutosEntrenamientoSemana = entrenamientosSemana
            ?.filter { it.fin.isAfter(it.inicio) }
            ?.sumOf { Duration.between(it.inicio, it.fin).toMinutes() }
    )
}

/**
 * @brief Formatea una duración en minutos como «7 h 32 min» o «45 min».
 * @param minutos Minutos totales.
 * @return Texto en lenguaje llano.
 */
fun formatearDuracion(minutos: Long): String {
    if (minutos < 60) return "$minutos min"
    val horas = minutos / 60
    val resto = minutos % 60
    return if (resto == 0L) "$horas h" else "$horas h $resto min"
}

/**
 * @brief Formatea pasos con separador de miles español: 8432 -> «8.432».
 * @param pasos Número de pasos.
 * @return Texto formateado.
 */
fun formatearPasos(pasos: Long): String =
    "%,d".format(java.util.Locale("es", "ES"), pasos).replace(',', '.')
