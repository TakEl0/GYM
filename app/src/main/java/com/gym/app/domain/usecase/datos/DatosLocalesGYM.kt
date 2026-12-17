/**
 * @file DatosLocalesGYM.kt
 * @brief Privacidad y control de los datos locales: textos en lenguaje
 * llano, exportación legible en CSV y confirmación fuerte de borrado.
 *
 * Lógica pura, sin Android ni Room, para poder probarla con tests
 * unitarios. La pantalla «Tus datos y privacidad» enseña estos textos tal
 * cual: si un día la app empieza a enviar datos a algún sitio, este
 * archivo es el que hay que actualizar en el mismo cambio, para que lo
 * que la app promete y lo que la app hace nunca se separen.
 *
 * Estado real a 2026-12-17 (Fase 3 en curso): todo vive en el móvil.
 * Supabase (cuenta/sincronización/comunidad) y Huawei Health Service Kit
 * están construidos pero inactivos sin credenciales ni aprobación, así
 * que hoy no sale ningún dato personal hacia ellos.
 */
package com.gym.app.domain.usecase.datos

import com.gym.app.domain.model.CopiaSeguridad
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Palabra que hay que escribir para confirmar el borrado total. */
const val PALABRA_CONFIRMACION_BORRADO: String = "BORRAR"

/**
 * @brief Un apartado de la explicación de privacidad.
 * @property titulo Pregunta en lenguaje llano.
 * @property texto Respuesta honesta, sin letra pequeña.
 */
data class ApartadoPrivacidad(
    val titulo: String,
    val texto: String
)

/**
 * @brief Privacidad y exportación legible de los datos locales.
 *
 * El CSV usa punto y coma como separador y coma decimal, que es lo que
 * Excel y LibreOffice en español abren sin pelearse. Un solo archivo con
 * secciones (peso, medidas, sesiones, series, comidas…) para que se
 * pueda abrir, filtrar y guardar donde el usuario quiera. No sustituye
 * a la copia de seguridad JSON, que es la que restaura la app entera.
 */
object DatosLocalesGYM {

    /** Apartados de privacidad que enseña la pantalla, en orden. */
    val apartadosPrivacidad: List<ApartadoPrivacidad> = listOf(
        ApartadoPrivacidad(
            titulo = "¿Dónde viven tus datos?",
            texto = "En este móvil y solo en este móvil: perfil, " +
                "rutinas, sesiones y series, comidas y planes, agua, " +
                "peso y medidas, gimnasio y máquinas, lista de la " +
                "compra, análisis de técnica, tests de tiempo y las " +
                "fotos de evolución (en el almacenamiento interno de " +
                "la app). La copia automática de Android está " +
                "desactivada para MMG Performance, así que tampoco suben por ahí."
        ),
        ApartadoPrivacidad(
            titulo = "¿Qué sale del móvil?",
            texto = "Hoy, ningún dato personal. Solo hay tres salidas " +
                "y ninguna lleva tus registros: el modelo de técnica " +
                "por vídeo se descarga una vez (el vídeo se analiza " +
                "en el móvil, no se guarda ni se sube); el mapa de " +
                "gimnasios carga las imágenes del mapa de " +
                "OpenStreetMap; y si conectas Health Connect, las " +
                "sesiones que terminas se escriben ahí porque tú lo " +
                "has autorizado, con permisos por tipo de dato que " +
                "puedes quitar cuando quieras."
        ),
        ApartadoPrivacidad(
            titulo = "¿Y la cuenta y la comunidad?",
            texto = "Todavía no existen en funcionamiento: la cuenta " +
                "con Supabase y el conector de Huawei están " +
                "preparados pero inactivos, sin credenciales. Cuando " +
                "se activen, será con tu consentimiento, se te dirá " +
                "qué se sincroniza y esta pantalla se actualizará " +
                "antes de que salga el primer dato."
        ),
        ApartadoPrivacidad(
            titulo = "Permisos: solo si los pides tú",
            texto = "Cámara solo para la técnica en directo, al " +
                "tocar el botón y con explicación previa. Ubicación " +
                "aproximada solo si tocas «Cerca de mí» en el mapa; " +
                "el mapa funciona sin darla. Salud solo los tipos " +
                "que aceptes en la hoja del sistema. Ningún permiso " +
                "es obligatorio para entrenar y registrar."
        ),
        ApartadoPrivacidad(
            titulo = "Tus derechos, sin pedir permiso a nadie",
            texto = "Ver todo lo que hay guardado (abajo, con " +
                "conteos reales), llevártelo en un archivo legible " +
                "(CSV) o en la copia completa que restaura la app " +
                "(JSON, en Herramientas → Copia de seguridad) y " +
                "borrarlo todo de este móvil cuando quieras, fotos " +
                "incluidas. Sin cuenta no hay nadie a quien pedirle " +
                "que lo borre por ti: lo borras tú, aquí."
        ),
        ApartadoPrivacidad(
            titulo = "Qué no borra el botón de abajo",
            texto = "Borrar deja la app como recién instalada en " +
                "este móvil, pero no toca lo que vive fuera: los " +
                "datos de Health Connect o de Huawei Health, los " +
                "archivos de copia que hayas guardado tú, ni los " +
                "permisos que diste a la app (esos se quitan en los " +
                "ajustes de Android). Tampoco cierra tu sesión."
        )
    )

    /**
     * Comprueba la confirmación fuerte de borrado: hay que escribir
     * [PALABRA_CONFIRMACION_BORRADO] tal cual (sin importar mayúsculas
     * ni espacios alrededor). Un toque distraído nunca borra nada.
     * @param texto Lo escrito por el usuario.
     * @return True solo si la confirmación es exacta.
     */
    fun esConfirmacionBorrado(texto: String): Boolean =
        texto.trim().uppercase(Locale.ROOT) == PALABRA_CONFIRMACION_BORRADO

    /**
     * Genera el CSV legible con las secciones principales de los datos.
     * @param copia Todos los datos locales (la misma foto que la copia).
     * @param zona Zona horaria para las fechas; por defecto la del móvil.
     * @return Texto CSV con separador «;» y coma decimal.
     */
    fun generarCsv(
        copia: CopiaSeguridad,
        zona: ZoneId = ZoneId.systemDefault()
    ): String {
        val nombreEjercicio = copia.ejercicios.associate { it.id to it.nombre }
        val lineas = mutableListOf<String>()
        lineas += "# MMG Performance - Tus datos exportados"
        lineas += "# Exportado el ${fechaHora(copia.cabecera.fechaExportacionEpochMs, zona)}"
        lineas += "# Archivo legible para Excel/LibreOffice. Para restaurar " +
            "la app usa la copia de seguridad JSON."
        lineas += ""

        seccion(lineas, "PESO", listOf("fecha", "peso_kg", "grasa_corporal_pct")) {
            copia.pesos.sortedBy { it.fecha }.forEach { peso ->
                fila(fechaHora(peso.fecha, zona), numero(peso.pesoKg), numero(peso.grasaCorporal))
            }
        }
        seccion(
            lineas, "MEDIDAS",
            listOf("fecha", "cintura_cm", "pecho_cm", "brazo_cm", "muslo_cm", "cadera_cm")
        ) {
            copia.medidas.sortedBy { it.fechaDia }.forEach { medida ->
                fila(
                    medida.fechaDia, numero(medida.cinturaCm), numero(medida.pechoCm),
                    numero(medida.brazoCm), numero(medida.musloCm), numero(medida.caderaCm)
                )
            }
        }
        seccion(lineas, "AGUA", listOf("fecha", "mililitros")) {
            copia.agua.sortedBy { it.fecha }.forEach { agua ->
                fila(fechaHora(agua.fecha, zona), agua.mililitros.toString())
            }
        }
        seccion(lineas, "ADHERENCIA", listOf("fecha", "toma", "estado", "nota")) {
            copia.adherencia
                .sortedWith(compareBy({ it.fechaDia }, { it.tipoIngesta }))
                .forEach { registro ->
                    fila(registro.fechaDia, registro.tipoIngesta, registro.estado, registro.nota ?: "")
                }
        }
        seccion(
            lineas, "SESIONES",
            listOf("fecha", "rutina", "series", "duracion_min", "completa")
        ) {
            copia.sesiones.sortedBy { it.fecha }.forEach { sesion ->
                fila(
                    fechaHora(sesion.fecha, zona), sesion.nombreRutina,
                    sesion.serieRealizadas.toString(), sesion.duracionMinutos.toString(),
                    if (sesion.completo) "sí" else "no"
                )
            }
        }
        seccion(
            lineas, "SERIES",
            listOf("fecha", "ejercicio", "serie", "tipo", "peso_kg", "repeticiones", "rpe")
        ) {
            copia.series.sortedBy { it.fecha }.forEach { serie ->
                fila(
                    fechaHora(serie.fecha, zona),
                    nombreEjercicio[serie.ejercicioId] ?: serie.ejercicioId,
                    serie.numeroSerie.toString(), serie.tipo,
                    numero(serie.pesoKg), serie.repeticiones.toString(), numero(serie.rpe)
                )
            }
        }
        seccion(
            lineas, "COMIDAS",
            listOf("fecha", "nombre", "toma", "kcal", "proteinas_g", "carbohidratos_g", "grasas_g")
        ) {
            copia.comidas.sortedBy { it.fecha }.forEach { comida ->
                fila(
                    fechaHora(comida.fecha, zona), comida.nombre, comida.tipoIngesta,
                    comida.kcal.toString(), numero(comida.proteinasG),
                    numero(comida.carbohidratosG), numero(comida.grasasG)
                )
            }
        }
        seccion(
            lineas, "INGESTAS",
            listOf("fecha", "nombre", "toma", "kcal", "proteinas_g", "carbohidratos_g", "grasas_g", "origen")
        ) {
            copia.ingestas.sortedBy { it.fecha }.forEach { ingesta ->
                fila(
                    fechaHora(ingesta.fecha, zona), ingesta.nombre, ingesta.tipoIngesta,
                    numero(ingesta.kcal), numero(ingesta.proteinasG),
                    numero(ingesta.carbohidratosG), numero(ingesta.grasasG), ingesta.origen
                )
            }
        }
        seccion(
            lineas, "RUTINAS",
            listOf("rutina", "dias_semana", "descripcion")
        ) {
            copia.rutinas.sortedBy { it.nombre }.forEach { rutina ->
                fila(rutina.nombre, rutina.diasSemana, rutina.descripcion ?: "")
            }
        }
        seccion(
            lineas, "TESTS_DE_TIEMPO",
            listOf("fecha", "test", "segundos", "peso_kg", "notas")
        ) {
            copia.resultadosTestTiempo.sortedBy { it.creadoEpochMs }.forEach { resultado ->
                fila(
                    resultado.fechaDia,
                    resultado.nombrePersonalizado ?: resultado.tipo,
                    numero(resultado.segundos), numero(resultado.pesoKg),
                    resultado.notas ?: ""
                )
            }
        }
        seccion(
            lineas, "TECNICA_POR_VIDEO",
            listOf("fecha", "ejercicio", "repeticiones", "avisos", "nota")
        ) {
            copia.analisisTecnica.sortedBy { it.fechaHoraEpochMs }.forEach { analisis ->
                fila(
                    fechaHora(analisis.fechaHoraEpochMs, zona), analisis.ejercicioNombre,
                    analisis.totalRepeticiones.toString(), analisis.totalAvisos.toString(),
                    analisis.notaGeneral
                )
            }
        }
        seccion(
            lineas, "FOTOS_DE_EVOLUCION_SOLO_REGISTRO",
            listOf("fecha", "vista", "archivo_en_el_movil")
        ) {
            copia.fotosEvolucion.sortedBy { it.fechaDia }.forEach { foto ->
                fila(foto.fechaDia, foto.vista, foto.nombreArchivo)
            }
        }
        return lineas.joinToString("\n") + "\n"
    }

    /** Nombre del archivo CSV con la fecha, p. ej. gym-datos-2026-12-17.csv. */
    fun nombreArchivoCsv(ahoraEpochMs: Long, zona: ZoneId = ZoneId.systemDefault()): String {
        val fecha = Instant.ofEpochMilli(ahoraEpochMs).atZone(zona).toLocalDate()
        return "gym-datos-$fecha.csv"
    }

    /** Añade una sección con su cabecera; sin filas lo dice en claro. */
    private fun seccion(
        lineas: MutableList<String>,
        titulo: String,
        columnas: List<String>,
        filas: ConstructorSeccion.() -> Unit
    ) {
        lineas += "## $titulo"
        lineas += columnas.joinToString(";") { escaparCeldaCsv(it) }
        val constructor = ConstructorSeccion(lineas)
        constructor.filas()
        if (constructor.filasAnadidas == 0) {
            lineas += "# (sin registros)"
        }
        lineas += ""
    }

    /** Acumula filas CSV escapadas dentro de una sección. */
    private class ConstructorSeccion(private val lineas: MutableList<String>) {
        var filasAnadidas: Int = 0
            private set

        fun fila(vararg celdas: String) {
            lineas += celdas.joinToString(";") { escaparCeldaCsv(it) }
            filasAnadidas++
        }
    }

    /** Número con coma decimal y sin ceros de relleno; null queda vacío. */
    private fun numero(valor: Double?): String {
        if (valor == null) return ""
        val texto = if (valor == valor.toLong().toDouble()) {
            valor.toLong().toString()
        } else {
            // Dos decimales bastan para peso, macros y tiempos; se
            // recortan los ceros finales para que se lea limpio.
            String.format(Locale.ROOT, "%.2f", valor).trimEnd('0').trimEnd('.')
        }
        return texto.replace('.', ',')
    }

    /** Fecha y hora legibles en la zona indicada. */
    private fun fechaHora(epochMs: Long, zona: ZoneId): String =
        if (epochMs <= 0L) {
            ""
        } else {
            Instant.ofEpochMilli(epochMs).atZone(zona)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        }
}

/** Escapa una celda CSV: comillas si lleva separador, comillas o saltos. */
private fun escaparCeldaCsv(celda: String): String =
    if (celda.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + celda.replace("\"", "\"\"") + "\""
    } else {
        celda
    }
