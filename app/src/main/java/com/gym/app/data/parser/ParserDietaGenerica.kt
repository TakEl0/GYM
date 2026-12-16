/**
 * @file ParserDietaGenerica.kt
 * @brief Parser genérico de dietas en texto (PDF de cualquier profesional).
 *
 * Convierte el texto extraído de un PDF de dieta en borradores editables:
 * detecta cabeceras de día (lunes…domingo, «Día 1»…), tomas (desayuno,
 * almuerzo/media mañana, comida, merienda, cena, post-entreno) y alimentos
 * con cantidad («200 g de pechuga de pollo», «Pechuga de pollo 200 g»,
 * «2 huevos», «250 ml de leche»). Nada se guarda aquí: el resultado se
 * revisa y edita antes de persistir. Lo que el PDF no dice no se rellena:
 * sin gramaje, [AlimentoImportado.cantidadGramos] queda a null y la
 * cantidad original se conserva en [AlimentoImportado.cantidadTexto].
 */
package com.gym.app.data.parser

import com.gym.app.domain.model.IngredienteToma
import com.gym.app.domain.model.Toma
import java.text.Normalizer

/**
 * @data class AlimentoImportado
 * @brief Alimento detectado en el PDF, aún sin guardar.
 * @property nombre Nombre tal y como lo trae la pauta (sin la cantidad si
 * esta se pudo separar; con ella si es por unidades, p. ej. «2 huevos»).
 * @property cantidadGramos Gramaje si el PDF lo indica en g/kg; null si
 * viene en unidades, ml o rango (no se convierte ni se inventa).
 * @property cantidadTexto Cantidad original legible («250 ml», «150-200 g»).
 * @property pesaje CRUDO si la pauta dice «en crudo/en seco»; COCINADO en
 * el resto, editable en la revisión.
 */
data class AlimentoImportado(
    val nombre: String,
    val cantidadGramos: Double? = null,
    val cantidadTexto: String? = null,
    val pesaje: String = IngredienteToma.PESAJE_COCINADO
)

/**
 * @data class TomaImportada
 * @brief Toma detectada en el PDF con sus alimentos.
 * @property tipoIngesta Tipo de [Toma] (DESAYUNO, MEDIA_MAÑANA, COMIDA…).
 * @property horaSugerida Hora «HH:mm» si la cabecera la trae; null si no.
 */
data class TomaImportada(
    val tipoIngesta: String,
    val horaSugerida: String? = null,
    val alimentos: List<AlimentoImportado> = emptyList()
)

/**
 * @data class BorradorDietaImportada
 * @brief Día de dieta detectado en el PDF, pendiente de revisión.
 * @property diaSemana 1=lunes … 7=domingo, o null si el PDF no lo indica.
 * @property numeroDia Número de «Día N» si la pauta numera los días.
 */
data class BorradorDietaImportada(
    val nombre: String,
    val diaSemana: Int? = null,
    val numeroDia: Int? = null,
    val tomas: List<TomaImportada> = emptyList()
)

/**
 * @object ParserDietaGenerica
 * @brief Extrae borradores de dieta de texto plano en castellano.
 */
object ParserDietaGenerica {

    private val DIAS: Map<String, Int> = mapOf(
        "lunes" to 1, "martes" to 2, "miercoles" to 3, "jueves" to 4,
        "viernes" to 5, "sabado" to 6, "domingo" to 7
    )

    /** Palabra de cabecera normalizada -> tipo de ingesta, en orden de prueba. */
    private val TOMAS: List<Pair<String, String>> = listOf(
        "media manana" to Toma.TIPO_MEDIA_MAÑANA,
        "post-entreno" to Toma.TIPO_POST_ENTRENO,
        "post entreno" to Toma.TIPO_POST_ENTRENO,
        "postentreno" to Toma.TIPO_POST_ENTRENO,
        "desayuno" to Toma.TIPO_DESAYUNO,
        "almuerzo" to Toma.TIPO_MEDIA_MAÑANA,
        "tentempie" to Toma.TIPO_MEDIA_MAÑANA,
        "comida" to Toma.TIPO_COMIDA,
        "merienda" to Toma.TIPO_MERIENDA,
        "cena" to Toma.TIPO_CENA,
        "recena" to Toma.TIPO_CENA
    )

    private val REGEX_DIA_NUMERO = Regex("""^dia\s*(\d{1,2})\b""")
    private val REGEX_HORA = Regex("""\b(\d{1,2})[:.](\d{2})\b""")
    private val REGEX_RANGO = Regex(
        """^(\d+(?:[.,]\d+)?)\s*[-–]\s*(\d+(?:[.,]\d+)?)\s*(kg|g|gr|gramos|ml|l)\b\s*(?:de\s+)?(.+)$"""
    )
    private val REGEX_CANTIDAD_INICIAL = Regex(
        """^(\d+(?:[.,]\d+)?)\s*(kg|g|gr|gramos|ml|l|litros?)\b\s*(?:de\s+)?(.+)$"""
    )
    private val REGEX_CANTIDAD_FINAL = Regex(
        """^(.+?)\s*[:\-–]?\s*(\d+(?:[.,]\d+)?)\s*(kg|g|gr|gramos|ml|l)\b.*$"""
    )
    private val REGEX_UNIDADES = Regex("""^\d+(?:[.,]\d+)?\s+\S.*$""")
    private val REGEX_SEPARADORES = Regex("""\s*;\s*|\s+\+\s+|,\s+(?=\d)""")

    /** Líneas que nunca son alimento aunque estén dentro de una toma. */
    private val PREFIJOS_IGNORADOS = listOf(
        "nota", "observaciones", "recomendaciones", "agua", "total",
        "kcal", "calorias", "opcion", "alternativa", "suplementacion"
    )

    /**
     * @brief Parsea el texto completo y devuelve un borrador por día.
     * Sin cabeceras de día, todo cae en un único borrador «Dieta importada».
     * Las líneas fuera de una toma se ignoran (portadas, consejos, etc.).
     */
    fun parsear(texto: String): List<BorradorDietaImportada> {
        val borradores = mutableListOf<BorradorDietaImportada>()
        var nombreDia = "Dieta importada"
        var diaSemana: Int? = null
        var numeroDia: Int? = null
        var tomas = linkedMapOf<String, TomaImportada>()
        var tipoActual: String? = null

        fun cerrarDia() {
            val conAlimentos = tomas.values.filter { it.alimentos.isNotEmpty() }
            if (conAlimentos.isNotEmpty()) {
                borradores += BorradorDietaImportada(nombreDia, diaSemana, numeroDia, conAlimentos)
            }
            tomas = linkedMapOf()
            tipoActual = null
        }

        for (lineaCruda in texto.lines()) {
            val linea = lineaCruda.trim().trim('-', '•', '*', '·').trim()
            if (linea.isEmpty()) continue
            val normalizada = normalizar(linea)

            val dia = detectarDia(linea, normalizada)
            if (dia != null) {
                cerrarDia()
                nombreDia = dia.nombre
                diaSemana = dia.diaSemana
                numeroDia = dia.numeroDia
                continue
            }

            val cabeceraToma = detectarToma(linea, normalizada)
            if (cabeceraToma != null) {
                tipoActual = cabeceraToma.tipoIngesta
                val existente = tomas[tipoActual]
                tomas[tipoActual!!] = TomaImportada(
                    tipoIngesta = tipoActual!!,
                    horaSugerida = cabeceraToma.horaSugerida ?: existente?.horaSugerida,
                    alimentos = existente?.alimentos ?: emptyList()
                )
                // «Desayuno: 2 huevos; 80 g de pan» trae alimentos en la misma línea.
                cabeceraToma.resto?.let { resto ->
                    anadirAlimentos(tomas, tipoActual!!, resto)
                }
                continue
            }

            val tipo = tipoActual ?: continue
            anadirAlimentos(tomas, tipo, linea)
        }
        cerrarDia()
        return borradores
    }

    private data class DiaDetectado(val nombre: String, val diaSemana: Int?, val numeroDia: Int?)

    /** Cabecera de día: «Lunes», «Martes - entreno», «Día 2». Null si no lo es. */
    private fun detectarDia(linea: String, normalizada: String): DiaDetectado? {
        if (linea.length > 60) return null
        for ((dia, numero) in DIAS) {
            if (normalizada == dia || normalizada.startsWith("$dia ") ||
                normalizada.startsWith("$dia:") || normalizada.startsWith("$dia -")
            ) {
                // «Lunes: desayuno…» es toma con día delante, no cabecera sola:
                // solo se acepta si tras el día no viene una toma.
                val resto = normalizada.drop(dia.length).trim(' ', ':', '-', '–')
                if (TOMAS.any { resto.startsWith(it.first) }) return null
                val nombre = dia.replaceFirstChar { it.uppercase() }
                return DiaDetectado(nombre, numero, null)
            }
        }
        REGEX_DIA_NUMERO.find(normalizada)?.let { match ->
            val numero = match.groupValues[1].toIntOrNull() ?: return null
            if (numero !in 1..31) return null
            return DiaDetectado("Día $numero", numero.takeIf { it in 1..7 }, numero)
        }
        return null
    }

    private data class TomaDetectada(
        val tipoIngesta: String,
        val horaSugerida: String?,
        val resto: String?
    )

    /** Cabecera de toma al inicio de línea, con hora y alimentos opcionales. */
    private fun detectarToma(linea: String, normalizada: String): TomaDetectada? {
        for ((palabra, tipo) in TOMAS) {
            if (!normalizada.startsWith(palabra)) continue
            val siguiente = normalizada.getOrNull(palabra.length)
            // «Cena» sí; «Cenas navideñas» no es cabecera.
            if (siguiente != null && siguiente.isLetter()) continue
            var resto = linea.drop(palabra.length).trim()
            val hora = REGEX_HORA.find(normalizar(resto))?.let { match ->
                val h = match.groupValues[1].toIntOrNull()
                val m = match.groupValues[2].toIntOrNull()
                if (h != null && m != null && h in 0..23 && m in 0..59) {
                    "%02d:%02d".format(h, m)
                } else {
                    null
                }
            }
            // Quita la hora y los separadores para quedarse con los alimentos.
            resto = resto.replace(Regex("""\(?\d{1,2}[:.]\d{2}\)?"""), "")
                .trim(' ', ':', '-', '–', '(', ')')
            return TomaDetectada(tipo, hora, resto.takeIf { it.length >= 3 })
        }
        return null
    }

    /** Parte una línea en alimentos y los añade a la toma indicada. */
    private fun anadirAlimentos(
        tomas: MutableMap<String, TomaImportada>,
        tipo: String,
        linea: String
    ) {
        val normalizada = normalizar(linea)
        if (PREFIJOS_IGNORADOS.any { normalizada.startsWith(it) }) return
        if ("kcal" in normalizada && !REGEX_CANTIDAD_INICIAL.containsMatchIn(normalizada)) return

        val alimentos = linea.split(REGEX_SEPARADORES)
            .map { it.trim(' ', '-', '•') }
            .filter { it.length >= 3 }
            .mapNotNull { parsearAlimento(it) }
        if (alimentos.isEmpty()) return
        val toma = tomas[tipo] ?: TomaImportada(tipo)
        tomas[tipo] = toma.copy(alimentos = toma.alimentos + alimentos)
    }

    /** Un alimento con su cantidad si la trae; null si no parece alimento. */
    private fun parsearAlimento(segmento: String): AlimentoImportado? {
        val normalizado = normalizar(segmento)
        if (segmento.length > 90) return null
        if (PREFIJOS_IGNORADOS.any { normalizado.startsWith(it) }) return null

        val pesaje = if ("crudo" in normalizado || "en seco" in normalizado) {
            IngredienteToma.PESAJE_CRUDO
        } else {
            IngredienteToma.PESAJE_COCINADO
        }

        REGEX_RANGO.find(normalizado)?.let { match ->
            val nombre = limpiarNombre(segmento.substring(match.groups[4]!!.range.first))
            if (nombre.length < 3) return null
            return AlimentoImportado(
                nombre = nombre,
                cantidadGramos = null,
                cantidadTexto = "${match.groupValues[1]}-${match.groupValues[2]} ${match.groupValues[3]}",
                pesaje = pesaje
            )
        }
        REGEX_CANTIDAD_INICIAL.find(normalizado)?.let { match ->
            val nombre = limpiarNombre(segmento.substring(match.groups[3]!!.range.first))
            if (nombre.length < 3) return null
            return conCantidad(nombre, match.groupValues[1], match.groupValues[2], pesaje)
        }
        REGEX_CANTIDAD_FINAL.find(normalizado)?.let { match ->
            val nombre = limpiarNombre(segmento.substring(0, match.groups[1]!!.range.last + 1))
            if (nombre.length < 3) return null
            return conCantidad(nombre, match.groupValues[2], match.groupValues[3], pesaje)
        }
        // Por unidades («2 huevos») o sin cantidad («Ensalada variada»):
        // se conserva el texto entero, sin inventar gramaje.
        val nombre = limpiarNombre(segmento)
        if (nombre.length < 3) return null
        val cantidadTexto = if (REGEX_UNIDADES.matches(normalizado)) {
            normalizado.substringBefore(' ')
        } else {
            null
        }
        return AlimentoImportado(nombre, null, cantidadTexto, pesaje)
    }

    /** Convierte cantidad+unidad: solo g/kg dan gramaje; ml/l se conservan. */
    private fun conCantidad(
        nombre: String,
        cantidad: String,
        unidad: String,
        pesaje: String
    ): AlimentoImportado {
        val valor = cantidad.replace(',', '.').toDoubleOrNull()
        val gramos = when (unidad) {
            "g", "gr", "gramos" -> valor
            "kg" -> valor?.times(1000.0)
            else -> null
        }?.takeIf { it in 1.0..5000.0 }
        return AlimentoImportado(
            nombre = nombre,
            cantidadGramos = gramos,
            cantidadTexto = if (gramos == null) "$cantidad $unidad" else null,
            pesaje = pesaje
        )
    }

    /** Nombre visible: sin coletillas de pesaje ni puntuación final. */
    private fun limpiarNombre(texto: String): String = texto
        .replace(Regex("""(?i)\(?\s*en (crudo|seco|cocinado|cocido)\)?"""), "")
        .replace(Regex("""(?i)\(?\s*(crudo|cocinado|cocido)\)?$"""), "")
        .trim(' ', '-', ':', '–', '.', '(', ')')
        .replaceFirstChar { it.uppercase() }

    /** Minúsculas sin acentos para comparar patrones. */
    private fun normalizar(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
}
