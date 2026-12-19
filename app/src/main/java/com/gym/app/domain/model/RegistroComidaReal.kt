/**
 * @file RegistroComidaReal.kt
 * @brief Lógica pura del registro de la comida realmente consumida.
 *
 * Hasta este bloque Nutrición solo permitía marcar la adherencia
 * (cumple/libre/no cumple): el repositorio de ingestas existía, pero no
 * había forma de registrar lo comido, así que el resumen planificado
 * frente a consumido y el rebalanceo trabajaban siempre con cero
 * consumido. Aquí vive la validación de lo que escribe el usuario
 * (coma decimal incluida, el fallo que ya costó un «62,5» guardado
 * como 625 en series), los totales del día y el momento del día según
 * la hora, todo sin Android para poder probarlo en tests unitarios.
 */
package com.gym.app.domain.model

import java.time.LocalTime

/**
 * Datos ya validados de una comida real lista para guardar.
 *
 * @property nombre Nombre descriptivo (nunca vacío: si el usuario no
 * escribe nada se usa el nombre de la toma).
 * @property tipoIngesta Tipo de toma (DESAYUNO, COMIDA, CENA...).
 * @property kcal Kilocalorías de la comida.
 * @property proteinasG Gramos de proteína (0 si no se indica).
 * @property carbohidratosG Gramos de carbohidratos (0 si no se indica).
 * @property grasasG Gramos de grasas (0 si no se indica).
 */
data class ComidaRealValidada(
    val nombre: String,
    val tipoIngesta: String,
    val kcal: Double,
    val proteinasG: Double,
    val carbohidratosG: Double,
    val grasasG: Double
)

/**
 * Totales de lo realmente comido en un día.
 *
 * @property numeroComidas Cuántas comidas hay registradas.
 * @property kcal Kilocalorías totales consumidas.
 * @property proteinasG Proteína total en gramos.
 * @property carbohidratosG Carbohidratos totales en gramos.
 * @property grasasG Grasas totales en gramos.
 */
data class TotalesComidaReal(
    val numeroComidas: Int = 0,
    val kcal: Double = 0.0,
    val proteinasG: Double = 0.0,
    val carbohidratosG: Double = 0.0,
    val grasasG: Double = 0.0
)

/** Tipos de toma que se pueden registrar como comida real. */
val TIPOS_TOMA_COMIDA_REAL: List<String> = TIPOS_TOMA_FIJOS_ADHERENCIA +
    Toma.TIPO_POST_ENTRENO

/** Nombre legible de una toma para nombrar la comida si no hay nombre. */
fun nombreTomaComidaReal(tipoIngesta: String): String = when (tipoIngesta) {
    Toma.TIPO_DESAYUNO -> "Desayuno"
    Toma.TIPO_MEDIA_MAÑANA -> "Almuerzo"
    Toma.TIPO_COMIDA -> "Comida"
    Toma.TIPO_MERIENDA -> "Merienda"
    Toma.TIPO_CENA -> "Cena"
    Toma.TIPO_POST_ENTRENO -> "Post-entreno"
    else -> "Comida"
}

/**
 * Momento del día según la hora, con los valores que ya usa el modelo
 * de ingesta (MAÑANA/TARDE/NOCHE).
 */
fun momentoDiaComidaReal(hora: LocalTime): String = when (hora.hour) {
    in 5..13 -> "MAÑANA"
    in 14..20 -> "TARDE"
    else -> "NOCHE"
}

/**
 * Parsea un número escrito por el usuario admitiendo coma decimal
 * («62,5» es 62.5, nunca 625). Texto vacío devuelve null para que el
 * llamante decida si es opcional u obligatorio; texto no numérico,
 * negativo o absurdo también devuelve null.
 *
 * @param texto Texto tal cual lo escribió el usuario.
 * @param maximo Valor máximo razonable aceptado.
 * @return El número, o null si está vacío o no es válido.
 */
fun parsearNumeroComidaReal(texto: String, maximo: Double): Double? {
    val limpio = texto.trim().replace(" ", "").replace(',', '.')
    if (limpio.isEmpty()) return null
    val numero = limpio.toDoubleOrNull() ?: return null
    if (numero.isNaN() || numero.isInfinite() || numero < 0.0) return null
    if (numero > maximo) return null
    return numero
}

/**
 * Valida el formulario de comida real. Las kcal son obligatorias y
 * deben ser mayores que cero (una comida de 0 kcal no aporta nada al
 * resumen y suele ser un despiste); los macros son opcionales, pero si
 * se escriben tienen que ser números válidos. Nada se guarda a medias:
 * o todo valida o se devuelve el motivo en lenguaje llano.
 *
 * @return La comida validada, o el motivo del rechazo como error.
 */
fun validarComidaReal(
    nombre: String,
    tipoIngesta: String,
    kcalTexto: String,
    proteinasTexto: String,
    carbohidratosTexto: String,
    grasasTexto: String
): Result<ComidaRealValidada> {
    if (tipoIngesta !in TIPOS_TOMA_COMIDA_REAL) {
        return Result.failure(
            IllegalArgumentException("Elige a qué comida corresponde.")
        )
    }
    val kcal = parsearNumeroComidaReal(kcalTexto, MAXIMO_KCAL_COMIDA)
    if (kcal == null || kcal <= 0.0) {
        return Result.failure(
            IllegalArgumentException(
                "Escribe las kcal de la comida, por ejemplo 650 o 62,5 " +
                    "si es algo pequeño."
            )
        )
    }
    fun macro(texto: String, etiqueta: String): Double? {
        if (texto.isBlank()) return 0.0
        return parsearNumeroComidaReal(texto, MAXIMO_MACRO_COMIDA)
            ?: throw IllegalArgumentException(
                "Revisa $etiqueta: escribe solo el número en gramos, " +
                    "por ejemplo 40 o 12,5."
            )
    }
    return try {
        Result.success(
            ComidaRealValidada(
                nombre = nombre.trim().ifEmpty { nombreTomaComidaReal(tipoIngesta) },
                tipoIngesta = tipoIngesta,
                kcal = kcal,
                proteinasG = macro(proteinasTexto, "la proteína") ?: 0.0,
                carbohidratosG = macro(carbohidratosTexto, "los carbohidratos") ?: 0.0,
                grasasG = macro(grasasTexto, "las grasas") ?: 0.0
            )
        )
    } catch (excepcion: IllegalArgumentException) {
        Result.failure(excepcion)
    }
}

/** Suma lo realmente comido en el día a partir de las ingestas guardadas. */
fun totalesComidaReal(ingestas: List<IngestaRegistrada>): TotalesComidaReal =
    TotalesComidaReal(
        numeroComidas = ingestas.size,
        kcal = ingestas.sumOf { it.kcal },
        proteinasG = ingestas.sumOf { it.proteinasG },
        carbohidratosG = ingestas.sumOf { it.carbohidratosG },
        grasasG = ingestas.sumOf { it.grasasG }
    )

/** Tope razonable de kcal en una sola comida; más es casi seguro un despiste. */
const val MAXIMO_KCAL_COMIDA: Double = 10_000.0

/** Tope razonable de gramos de un macro en una sola comida. */
const val MAXIMO_MACRO_COMIDA: Double = 1_000.0
