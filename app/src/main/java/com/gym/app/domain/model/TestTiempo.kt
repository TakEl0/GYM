/**
 * @file TestTiempo.kt
 * @brief Tests de rendimiento por tiempo con cronómetro integrado.
 *
 * Aguantes isométricos y paseo del granjero medidos en segundos, con el
 * cronómetro de la propia app o anotados a mano si se midieron fuera.
 * Todo queda en local: historial por test, mejor marca, último resultado
 * y evolución, calculados solo desde lo registrado. Sin marcas
 * inventadas y sin diagnósticos médicos: la app muestra tus tiempos,
 * no dictamina salud ni nivel.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Tipo de test de tiempo que ofrece la app.
 *
 * @property nombreVisible Nombre en lenguaje llano para la pantalla.
 * @property descripcion Cómo se hace el test, en una frase, para que el
 * aguante se repita igual en cada control y los tiempos sean comparables.
 * @property admitePeso Si el test se hace con carga y tiene sentido
 * anotar el peso junto al tiempo (paseo del granjero y personalizado).
 */
enum class TipoTestTiempo(
    val nombreVisible: String,
    val descripcion: String,
    val admitePeso: Boolean = false
) {
    PLANCHA(
        "Plancha",
        "Antebrazos en el suelo, cuerpo en línea recta. Para cuando " +
            "pierdas la postura."
    ),
    PLANCHA_LATERAL(
        "Plancha lateral",
        "Apoyado en un antebrazo, cadera arriba y cuerpo en línea. " +
            "Anota en las notas el lado si alternas."
    ),
    SENTADILLA_ISOMETRICA_PARED(
        "Sentadilla isométrica en pared",
        "Espalda en la pared y rodillas a unos 90°. Para cuando no " +
            "puedas mantener la posición."
    ),
    PUENTE_GLUTEO_ISOMETRICO(
        "Puente de glúteo isométrico",
        "Tumbado boca arriba, cadera arriba apretando glúteos. Para " +
            "cuando la cadera caiga."
    ),
    DOMINADA_ISOMETRICA(
        "Dominada isométrica",
        "Aguante colgado con la barbilla sobre la barra. Para cuando " +
            "la barbilla baje de la barra."
    ),
    PASEO_GRANJERO(
        "Paseo del granjero",
        "Camina agarrando peso en cada mano (farmer carry). Para " +
            "cuando tengas que soltar. Anota el peso total si quieres " +
            "comparar entre controles.",
        admitePeso = true
    ),
    PERSONALIZADO(
        "Test personalizado",
        "Cualquier aguante que quieras seguir en el tiempo, con el " +
            "nombre que tú le pongas.",
        admitePeso = true
    )
}

/** Segundos máximos que se aceptan en un resultado (24 horas). */
const val SEGUNDOS_MAXIMOS_TEST_TIEMPO: Double = 86_400.0

/** Peso máximo que se acepta anotar en un test, en kg. */
const val PESO_MAXIMO_TEST_TIEMPO_KG: Double = 1_000.0

/** Longitud máxima del nombre de un test personalizado. */
const val LONGITUD_MAXIMA_NOMBRE_TEST: Int = 60

/** Longitud máxima de las notas de un resultado. */
const val LONGITUD_MAXIMA_NOTAS_TEST: Int = 500

/**
 * Resultado de un test de tiempo registrado por el usuario.
 *
 * @property id Identificador único del resultado.
 * @property tipo Tipo de test realizado.
 * @property nombrePersonalizado Nombre libre; solo para
 * [TipoTestTiempo.PERSONALIZADO], donde distingue un test de otro.
 * @property segundos Tiempo aguantado, en segundos (con décimas si
 * salió del cronómetro).
 * @property fecha Día en que se hizo el test.
 * @property creadoEpochMs Momento en que se guardó, para ordenar
 * resultados del mismo día.
 * @property pesoKg Peso usado, si el test admite carga y se anotó.
 * @property notas Notas opcionales (lado, sensaciones, material…).
 */
data class ResultadoTestTiempo(
    val id: String,
    val tipo: TipoTestTiempo,
    val nombrePersonalizado: String? = null,
    val segundos: Double,
    val fecha: LocalDate,
    val creadoEpochMs: Long,
    val pesoKg: Double? = null,
    val notas: String? = null
) {
    /** Nombre que se enseña: el libre si es personalizado, si no el del tipo. */
    val nombreVisible: String
        get() = if (tipo == TipoTestTiempo.PERSONALIZADO) {
            nombrePersonalizado?.trim()?.takeIf { it.isNotEmpty() }
                ?: TipoTestTiempo.PERSONALIZADO.nombreVisible
        } else {
            tipo.nombreVisible
        }

    /**
     * Clave de historial: los personalizados se agrupan por nombre
     * normalizado (sin distinguir mayúsculas ni espacios de sobra) y el
     * resto por tipo. Así «Colgado de la barra» y «colgado de la barra»
     * comparten historial y no se mezclan tests distintos.
     */
    val claveHistorial: String
        get() = if (tipo == TipoTestTiempo.PERSONALIZADO) {
            "PERSONALIZADO:" + nombreVisible.lowercase()
                .replace(Regex("\\s+"), " ")
        } else {
            tipo.name
        }
}

/**
 * Valida un resultado antes de guardarlo.
 *
 * @param tipo Tipo de test.
 * @param nombrePersonalizado Nombre libre, obligatorio si es personalizado.
 * @param segundos Tiempo en segundos: mayor que cero y como mucho un día.
 * @param fecha Día del test; no puede ser futuro.
 * @param hoy Día actual, inyectable para las pruebas.
 * @param pesoKg Peso opcional; solo en tests que admiten carga.
 * @param notas Notas opcionales con longitud limitada.
 * @return El motivo en lenguaje llano si algo no vale, o null si vale.
 */
fun validarResultadoTestTiempo(
    tipo: TipoTestTiempo,
    nombrePersonalizado: String?,
    segundos: Double,
    fecha: LocalDate,
    hoy: LocalDate = LocalDate.now(),
    pesoKg: Double? = null,
    notas: String? = null
): String? {
    if (!segundos.isFinite() || segundos <= 0.0) {
        return "El tiempo tiene que ser mayor que cero: cronometra el " +
            "test o anota los segundos que aguantaste."
    }
    if (segundos > SEGUNDOS_MAXIMOS_TEST_TIEMPO) {
        return "Ese tiempo pasa de 24 horas: revisa los segundos anotados."
    }
    if (fecha.isAfter(hoy)) {
        return "La fecha no puede ser futura: el test se registra " +
            "cuando ya está hecho."
    }
    if (tipo == TipoTestTiempo.PERSONALIZADO) {
        val nombre = nombrePersonalizado?.trim().orEmpty()
        if (nombre.isEmpty()) {
            return "Ponle un nombre a tu test personalizado para poder " +
                "seguir su historial."
        }
        if (nombre.length > LONGITUD_MAXIMA_NOMBRE_TEST) {
            return "El nombre del test es demasiado largo " +
                "(máximo $LONGITUD_MAXIMA_NOMBRE_TEST caracteres)."
        }
    }
    if (pesoKg != null) {
        if (!tipo.admitePeso) {
            return "Este test no se registra con peso: déjalo en blanco."
        }
        if (!pesoKg.isFinite() || pesoKg <= 0.0 ||
            pesoKg > PESO_MAXIMO_TEST_TIEMPO_KG
        ) {
            return "Revisa el peso: tiene que ser mayor que cero y " +
                "como mucho ${PESO_MAXIMO_TEST_TIEMPO_KG.toInt()} kg."
        }
    }
    if ((notas?.length ?: 0) > LONGITUD_MAXIMA_NOTAS_TEST) {
        return "Las notas son demasiado largas " +
            "(máximo $LONGITUD_MAXIMA_NOTAS_TEST caracteres)."
    }
    return null
}

/**
 * Formatea un tiempo en segundos como `m:ss` (o `h:mm:ss` desde una
 * hora), redondeando al segundo entero más cercano. Los valores
 * negativos o no finitos se enseñan como `0:00`: nunca un tiempo
 * imposible en pantalla.
 */
fun formatearTiempo(segundos: Double): String {
    val total = segundosEnterosSeguros(segundos)
    val horas = total / 3600
    val minutos = (total % 3600) / 60
    val resto = total % 60
    return if (horas > 0) {
        "%d:%02d:%02d".format(horas, minutos, resto)
    } else {
        "%d:%02d".format(minutos, resto)
    }
}

/**
 * Formatea un tiempo con décimas (`m:ss.d`), como lo enseña el
 * cronómetro mientras corre y al parar.
 */
fun formatearTiempoConDecimas(segundos: Double): String {
    val seguro = if (segundos.isFinite() && segundos > 0.0) segundos else 0.0
    val decimasTotales = floor(seguro * 10.0).toLong()
    val enteros = decimasTotales / 10
    val decima = decimasTotales % 10
    return formatearTiempo(enteros.toDouble()) + ".$decima"
}

/**
 * Formatea un cambio de tiempo con signo (`+0:15`, `-0:05`, `0:00`),
 * para comparar un resultado con el anterior o con la mejor marca.
 */
fun formatearCambioTiempo(segundos: Double): String {
    val redondeado = if (segundos.isFinite()) segundos.roundToLong() else 0L
    return when {
        redondeado > 0 -> "+" + formatearTiempo(redondeado.toDouble())
        redondeado < 0 -> "-" + formatearTiempo(-redondeado.toDouble())
        else -> "0:00"
    }
}

/** Segundos enteros seguros para formatear: finitos, no negativos. */
private fun segundosEnterosSeguros(segundos: Double): Long =
    if (segundos.isFinite() && segundos > 0.0) segundos.roundToLong() else 0L

/**
 * Resumen de un test de tiempo a partir de su historial registrado.
 *
 * @property clave Clave de historial (ver [ResultadoTestTiempo.claveHistorial]).
 * @property tipo Tipo de test.
 * @property nombreVisible Nombre que se enseña.
 * @property mejor Resultado con más segundos; si se repite la marca,
 * la primera vez que se consiguió.
 * @property ultimo Resultado más reciente.
 * @property anterior Resultado anterior al último, si hay más de uno.
 * @property cambioUltimoSegundos Último menos anterior, en segundos;
 * null con un solo resultado: no se inventa comparativa.
 * @property diferenciaConMejorSegundos Último menos mejor marca;
 * cero si el último es la mejor marca.
 * @property totalResultados Cuántos resultados hay registrados.
 * @property historial Todos los resultados, del más antiguo al más
 * reciente, para la gráfica de evolución.
 */
data class ResumenTestTiempo(
    val clave: String,
    val tipo: TipoTestTiempo,
    val nombreVisible: String,
    val mejor: ResultadoTestTiempo,
    val ultimo: ResultadoTestTiempo,
    val anterior: ResultadoTestTiempo?,
    val cambioUltimoSegundos: Double?,
    val diferenciaConMejorSegundos: Double,
    val totalResultados: Int,
    val historial: List<ResultadoTestTiempo>
) {
    /** Si el último resultado es también la mejor marca registrada. */
    val ultimoEsMejorMarca: Boolean get() = ultimo.id == mejor.id
}

/**
 * Agrupa los resultados por test y calcula mejor marca, último
 * resultado, cambio y evolución de cada uno. Solo cuentan resultados
 * válidos (tiempo mayor que cero); el resto se ignora en vez de
 * enseñar una marca imposible. Orden: primero el test con el
 * resultado más reciente.
 */
fun resumirTestsTiempo(
    resultados: List<ResultadoTestTiempo>
): List<ResumenTestTiempo> {
    val validos = resultados.filter {
        it.segundos.isFinite() && it.segundos > 0.0
    }
    return validos.groupBy { it.claveHistorial }
        .values
        .map { delTest ->
            val historial = delTest.sortedWith(
                compareBy<ResultadoTestTiempo> { it.fecha }
                    .thenBy { it.creadoEpochMs }
                    .thenBy { it.id }
            )
            val ultimo = historial.last()
            val anterior = historial.getOrNull(historial.size - 2)
            // Mejor marca: más segundos; en empate, la primera vez.
            val mejor = historial.maxWithOrNull(
                compareBy<ResultadoTestTiempo> { it.segundos }
                    .thenByDescending { it.fecha }
                    .thenByDescending { it.creadoEpochMs }
            ) ?: ultimo
            ResumenTestTiempo(
                clave = ultimo.claveHistorial,
                tipo = ultimo.tipo,
                nombreVisible = ultimo.nombreVisible,
                mejor = mejor,
                ultimo = ultimo,
                anterior = anterior,
                cambioUltimoSegundos = anterior?.let {
                    ultimo.segundos - it.segundos
                },
                diferenciaConMejorSegundos = ultimo.segundos - mejor.segundos,
                totalResultados = historial.size,
                historial = historial
            )
        }
        .sortedWith(
            compareByDescending<ResumenTestTiempo> { it.ultimo.fecha }
                .thenByDescending { it.ultimo.creadoEpochMs }
                .thenBy { it.nombreVisible.lowercase() }
        )
}

/**
 * Si un resultado nuevo supera todo lo registrado antes en su mismo
 * test. Sin historial previo también es mejor marca (la primera), y
 * empatar con la mejor no la supera.
 */
fun esNuevaMejorMarca(
    nuevo: ResultadoTestTiempo,
    anteriores: List<ResultadoTestTiempo>
): Boolean {
    val delMismoTest = anteriores.filter {
        it.claveHistorial == nuevo.claveHistorial && it.id != nuevo.id &&
            it.segundos.isFinite() && it.segundos > 0.0
    }
    return delMismoTest.all { nuevo.segundos > it.segundos }
}

/**
 * Cronómetro de un test de tiempo, como máquina de estados pura.
 *
 * No lee el reloj: cada operación recibe el instante actual en
 * milisegundos de un reloj monótono (en la app,
 * `SystemClock.elapsedRealtime()`), así el tiempo no se mueve si el
 * usuario cambia la hora del móvil y la lógica se prueba sin Android.
 * Estados: parado a cero, corriendo, en pausa y detenido con el
 * resultado listo para guardar.
 */
class CronometroTestTiempo {

    /** Milisegundos acumulados en tramos ya cerrados (pausas). */
    private var acumuladoMs: Long = 0L

    /** Instante en que arrancó el tramo actual, o null si no corre. */
    private var inicioTramoMs: Long? = null

    /** Si el cronómetro está corriendo ahora mismo. */
    val corriendo: Boolean get() = inicioTramoMs != null

    /** Si hay tiempo acumulado (corriendo, en pausa o detenido). */
    val tieneTiempo: Boolean get() = acumuladoMs > 0L || corriendo

    /** Arranca desde cero o reanuda tras una pausa. */
    fun arrancar(ahoraMs: Long) {
        if (inicioTramoMs == null) inicioTramoMs = ahoraMs
    }

    /** Pausa sin perder lo acumulado. */
    fun pausar(ahoraMs: Long) {
        val inicio = inicioTramoMs ?: return
        acumuladoMs += (ahoraMs - inicio).coerceAtLeast(0L)
        inicioTramoMs = null
    }

    /**
     * Detiene el cronómetro y devuelve el tiempo total en segundos
     * (con décimas), listo para registrar como resultado.
     */
    fun detener(ahoraMs: Long): Double {
        pausar(ahoraMs)
        return transcurridoSegundos(ahoraMs)
    }

    /** Vuelve a cero, parado. */
    fun reiniciar() {
        acumuladoMs = 0L
        inicioTramoMs = null
    }

    /** Tiempo transcurrido en milisegundos en el instante dado. */
    fun transcurridoMs(ahoraMs: Long): Long {
        val inicio = inicioTramoMs ?: return acumuladoMs
        return acumuladoMs + (ahoraMs - inicio).coerceAtLeast(0L)
    }

    /** Tiempo transcurrido en segundos, con décimas de precisión útil. */
    fun transcurridoSegundos(ahoraMs: Long): Double =
        transcurridoMs(ahoraMs) / 1_000.0
}
