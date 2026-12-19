/**
 * @file ControlCorporal.kt
 * @brief Reglas puras del control corporal con fecha: peso y medidas.
 *
 * Un control se anota en la fecha en la que se tomó (hoy o un día
 * pasado si se te olvidó apuntarlo), nunca en el futuro. Hay un único
 * registro de peso y un único control de medidas por día: corregir un
 * día sustituye ese registro, no crea un duplicado que ensucie la
 * gráfica ni la tendencia.
 */
package com.gym.app.domain.model

import java.time.LocalDate

/** Peso corporal mínimo plausible en kg para aceptar un registro. */
const val PESO_MINIMO_KG = 20.0

/** Peso corporal máximo plausible en kg para aceptar un registro. */
const val PESO_MAXIMO_KG = 400.0

/** Grasa corporal mínima plausible en porcentaje. */
const val GRASA_MINIMA_PORCENTAJE = 1.0

/** Grasa corporal máxima plausible en porcentaje. */
const val GRASA_MAXIMA_PORCENTAJE = 75.0

/** Medida corporal mínima plausible en centímetros. */
const val MEDIDA_MINIMA_CM = 10.0

/** Medida corporal máxima plausible en centímetros. */
const val MEDIDA_MAXIMA_CM = 300.0

/**
 * @brief Lee un número escrito con coma o punto decimal («81,5» es
 * 81.5, nunca 815). Texto vacío o no numérico devuelve null.
 */
fun leerDecimalControl(texto: String): Double? =
    texto.trim().replace(',', '.').toDoubleOrNull()

/**
 * @brief Valida un registro de peso con fecha.
 * @return Motivo en lenguaje llano si no se puede guardar, o null si vale.
 */
fun validarRegistroPeso(
    fecha: LocalDate,
    pesoKg: Double?,
    grasaPorcentaje: Double?,
    grasaEscrita: Boolean,
    hoy: LocalDate = LocalDate.now()
): String? = when {
    fecha.isAfter(hoy) ->
        "La fecha no puede ser futura: elige hoy o un día pasado."
    pesoKg == null ->
        "Introduce un peso válido en kilogramos."
    pesoKg < PESO_MINIMO_KG || pesoKg > PESO_MAXIMO_KG ->
        "Ese peso no parece correcto: debe estar entre " +
            "${PESO_MINIMO_KG.toInt()} y ${PESO_MAXIMO_KG.toInt()} kg."
    grasaEscrita && grasaPorcentaje == null ->
        "El porcentaje de grasa no es un número válido."
    grasaPorcentaje != null &&
        (grasaPorcentaje < GRASA_MINIMA_PORCENTAJE ||
            grasaPorcentaje > GRASA_MAXIMA_PORCENTAJE) ->
        "Ese porcentaje de grasa no parece correcto: debe estar entre " +
            "${GRASA_MINIMA_PORCENTAJE.toInt()} y " +
            "${GRASA_MAXIMA_PORCENTAJE.toInt()} %."
    else -> null
}

/**
 * @brief Valida un control de medidas con fecha: al menos una medida
 * informada, todas dentro de un rango plausible y fecha no futura.
 * @return Motivo en lenguaje llano si no se puede guardar, o null si vale.
 */
fun validarRegistroMedidas(
    registro: RegistroMedidas,
    hoy: LocalDate = LocalDate.now()
): String? {
    if (registro.fecha.isAfter(hoy)) {
        return "La fecha no puede ser futura: elige hoy o un día pasado."
    }
    val medidas = listOf(
        "cintura" to registro.cinturaCm,
        "pecho" to registro.pechoCm,
        "brazo" to registro.brazoCm,
        "muslo" to registro.musloCm,
        "cadera" to registro.caderaCm
    )
    if (medidas.all { it.second == null }) {
        return "Informa al menos una medida en centímetros."
    }
    val fueraDeRango = medidas.firstOrNull { (_, valor) ->
        valor != null && (valor < MEDIDA_MINIMA_CM || valor > MEDIDA_MAXIMA_CM)
    }
    if (fueraDeRango != null) {
        return "La medida de ${fueraDeRango.first} no parece correcta: " +
            "debe estar entre ${MEDIDA_MINIMA_CM.toInt()} y " +
            "${MEDIDA_MAXIMA_CM.toInt()} cm."
    }
    return null
}

/**
 * @brief Identificador estable del registro de peso de un día: el mismo
 * usuario y la misma fecha siempre dan el mismo id, así que corregir
 * ese día sustituye el registro en vez de duplicarlo.
 */
fun idRegistroPeso(userId: String, fecha: LocalDate): String =
    "${userId}_peso_$fecha"

/** Cambio de una medida entre el primer y el último control que la informan. */
data class CambioMedidaCorporal(
    val nombre: String,
    val cambioCm: Double,
    val ultimoCm: Double
)

/**
 * @brief Cambios de todas las medidas con al menos dos controles que
 * las informen, en orden cintura, pecho, brazo, muslo y cadera.
 */
fun cambiosMedidas(historial: List<RegistroMedidas>): List<CambioMedidaCorporal> {
    val definiciones: List<Pair<String, (RegistroMedidas) -> Double?>> = listOf(
        "Cintura" to { it.cinturaCm },
        "Pecho" to { it.pechoCm },
        "Brazo" to { it.brazoCm },
        "Muslo" to { it.musloCm },
        "Cadera" to { it.caderaCm }
    )
    return definiciones.mapNotNull { (nombre, selector) ->
        val valores = historial.sortedBy { it.fecha }.mapNotNull(selector)
        if (valores.size < 2) {
            null
        } else {
            CambioMedidaCorporal(
                nombre = nombre,
                cambioCm = valores.last() - valores.first(),
                ultimoCm = valores.last()
            )
        }
    }
}
