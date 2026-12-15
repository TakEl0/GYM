/**
 * @file ParserRutinaGenerica.kt
 * @brief Parser genérico de rutinas en texto (PDF de cualquier entrenador).
 *
 * Convierte el texto extraído de un PDF de rutina en borradores editables:
 * detecta cabeceras de día (lunes…domingo, «Día 1», «Pierna», «Empuje»…)
 * y líneas de ejercicio con series x repeticiones («Press banca 4x10»,
 * «Sentadilla 4 series de 8 repeticiones 80 kg descanso 2 min»).
 * Nada se guarda aquí: el resultado se revisa en el editor antes de persistir.
 */
package com.gym.app.data.parser

import java.text.Normalizer

/**
 * @data class EjercicioImportado
 * @brief Ejercicio detectado en el PDF, aún sin resolver contra el catálogo.
 */
data class EjercicioImportado(
    val nombre: String,
    val series: Int,
    val repeticiones: Int,
    val pesoKg: Double? = null,
    val descansoSegundos: Int = 90
)

/**
 * @data class BorradorRutinaImportada
 * @brief Rutina detectada en el PDF (un día o bloque), pendiente de revisión.
 * @property diaSemana 1=lunes … 7=domingo, o null si el PDF no lo indica.
 */
data class BorradorRutinaImportada(
    val nombre: String,
    val diaSemana: Int? = null,
    val ejercicios: List<EjercicioImportado> = emptyList()
)

/**
 * @object ParserRutinaGenerica
 * @brief Extrae borradores de rutina de texto plano en castellano.
 */
object ParserRutinaGenerica {

    private val DIAS: Map<String, Int> = mapOf(
        "lunes" to 1, "martes" to 2, "miercoles" to 3, "jueves" to 4,
        "viernes" to 5, "sabado" to 6, "domingo" to 7
    )

    private val GRUPOS: List<String> = listOf(
        "pierna", "piernas", "empuje", "tiron", "pecho", "espalda", "hombro",
        "hombros", "brazo", "brazos", "biceps", "triceps", "gluteo", "gluteos",
        "torso", "cuerpo completo", "full body", "push", "pull", "legs",
        "upper", "lower", "abdomen", "core"
    )

    // «4x10», «4 x 10-12», «4×8»
    private val REGEX_SERIES_REPS = Regex("""(\d{1,2})\s*[x×]\s*(\d{1,3})(?:\s*[-–]\s*(\d{1,3}))?""")
    // «4 series de 10 repeticiones», «3 series x 12 reps»
    private val REGEX_SERIES_TEXTO = Regex(
        """(\d{1,2})\s*series?\s*(?:de|x|×)\s*(\d{1,3})(?:\s*[-–]\s*(\d{1,3}))?\s*(?:repeticiones|reps?)?"""
    )
    private val REGEX_PESO = Regex("""(\d{1,3}(?:[.,]\d{1,2})?)\s*kg""")
    private val REGEX_DESCANSO_MIN = Regex("""descanso[^0-9]{0,12}(\d{1,2})\s*min""")
    private val REGEX_DESCANSO_SEG = Regex("""descanso[^0-9]{0,12}(\d{2,3})\s*(?:s|seg)""")
    private val REGEX_DIA_NUMERO = Regex("""^dia\s*(\d{1,2})\b""")

    /**
     * @brief Parsea el texto completo y devuelve un borrador por día/bloque.
     * Sin cabeceras, todo cae en un único borrador «Rutina importada».
     * Las líneas sin series x repeticiones se ignoran (no se inventa nada).
     */
    fun parsear(texto: String): List<BorradorRutinaImportada> {
        val borradores = mutableListOf<BorradorRutinaImportada>()
        var nombreActual = "Rutina importada"
        var diaActual: Int? = null
        var ejercicios = mutableListOf<EjercicioImportado>()

        fun cerrar() {
            if (ejercicios.isNotEmpty()) {
                borradores += BorradorRutinaImportada(nombreActual, diaActual, ejercicios.toList())
            }
            ejercicios = mutableListOf()
        }

        for (lineaCruda in texto.lines()) {
            val linea = lineaCruda.trim().trim('-', '•', '*', '·').trim()
            if (linea.isEmpty()) continue
            val normalizada = normalizar(linea)

            val cabecera = detectarCabecera(linea, normalizada)
            if (cabecera != null) {
                cerrar()
                nombreActual = cabecera.first
                diaActual = cabecera.second
                continue
            }

            parsearEjercicio(linea, normalizada)?.let { ejercicios += it }
        }
        cerrar()
        return borradores
    }

    /** Cabecera de día/bloque: devuelve nombre visible y día de semana si lo hay. */
    private fun detectarCabecera(linea: String, normalizada: String): Pair<String, Int?>? {
        // Una línea con series x reps es ejercicio, nunca cabecera.
        if (REGEX_SERIES_REPS.containsMatchIn(normalizada) ||
            REGEX_SERIES_TEXTO.containsMatchIn(normalizada)
        ) return null
        if (linea.length > 60) return null

        for ((dia, numero) in DIAS) {
            if (normalizada == dia || normalizada.startsWith("$dia ") ||
                normalizada.startsWith("$dia:") || normalizada.startsWith("$dia -")
            ) {
                val resto = linea.drop(dia.length).trim(' ', ':', '-', '–')
                val nombre = if (resto.isEmpty()) {
                    dia.replaceFirstChar { it.uppercase() }
                } else {
                    "${dia.replaceFirstChar { it.uppercase() }} - $resto"
                }
                return nombre to numero
            }
        }
        REGEX_DIA_NUMERO.find(normalizada)?.let { match ->
            val numero = match.groupValues[1].toIntOrNull()
            val resto = linea.substring(match.range.last + 1).trim(' ', ':', '-', '–')
            val nombre = if (resto.isEmpty()) "Día $numero" else "Día $numero - $resto"
            return nombre to numero?.takeIf { it in 1..7 }
        }
        val sinDosPuntos = normalizada.trimEnd(':')
        if (sinDosPuntos in GRUPOS || GRUPOS.any { sinDosPuntos.startsWith("$it ") && linea.length <= 40 }) {
            return linea.trimEnd(':') to null
        }
        return null
    }

    /** Línea de ejercicio con series x reps; null si no encaja. */
    private fun parsearEjercicio(linea: String, normalizada: String): EjercicioImportado? {
        val match = REGEX_SERIES_TEXTO.find(normalizada)
            ?: REGEX_SERIES_REPS.find(normalizada)
            ?: return null
        val series = match.groupValues[1].toIntOrNull() ?: return null
        val repsMin = match.groupValues[2].toIntOrNull() ?: return null
        val repsMax = match.groupValues.getOrNull(3)?.toIntOrNull()
        if (series !in 1..10 || repsMin !in 1..100) return null
        // Rango 10-12: se guarda el objetivo alto, editable en la revisión.
        val repeticiones = repsMax ?: repsMin

        // Nombre: lo que va antes del patrón de series, sin numeración inicial.
        var nombre = linea.substring(0, match.range.first)
            .replace(Regex("""^\d{1,2}[.)]\s*"""), "")
            .trim(' ', '-', ':', '–', '•')
        if (nombre.length < 3 || nombre.length > 60) return null
        // Descarta cabeceras genéricas que cuelen un patrón numérico.
        if (normalizar(nombre) in setOf("series", "repeticiones", "ejercicio", "total")) return null
        nombre = nombre.replaceFirstChar { it.uppercase() }

        val peso = REGEX_PESO.find(normalizada)?.groupValues?.get(1)
            ?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it in 1.0..500.0 }
        val descanso = REGEX_DESCANSO_MIN.find(normalizada)?.groupValues?.get(1)?.toIntOrNull()
            ?.times(60)
            ?: REGEX_DESCANSO_SEG.find(normalizada)?.groupValues?.get(1)?.toIntOrNull()
            ?: 90

        return EjercicioImportado(
            nombre = nombre,
            series = series,
            repeticiones = repeticiones,
            pesoKg = peso,
            descansoSegundos = descanso.coerceIn(15, 600)
        )
    }

    /** Minúsculas sin acentos para comparar patrones. */
    private fun normalizar(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
}
