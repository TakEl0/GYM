/**
 * @file MotorEntrenadorIA.kt
 * @brief Motor de reglas explicables del entrenador IA.
 *
 * Primera capa del entrenador acordada con Manu: reglas sobre datos reales,
 * sin modelo de lenguaje inventando cifras. Cada regla mira lo registrado y,
 * si se cumple, produce una recomendación en lenguaje llano enseñando el
 * dato que la respalda. El modelo de lenguaje, cuando llegue en la Fase 3,
 * resumirá y conversará sobre estas recomendaciones ya calculadas.
 *
 * Sin diagnósticos médicos: se habla de cargas, constancia, descanso y
 * técnica, nunca de salud clínica.
 */
package com.gym.app.domain.usecase.entrenador

import com.gym.app.domain.model.CalculoUnRM
import com.gym.app.domain.model.DatosEntrenador
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.PrioridadRecomendacion
import com.gym.app.domain.model.RecomendacionEntrenador
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.TipoRecomendacionEntrenador
import com.gym.app.domain.model.calcularResumenSemanalAdherencia
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * @brief Analiza los datos registrados y devuelve recomendaciones ordenadas.
 * @param datos Foto de datos reales del usuario.
 * @return Recomendaciones por prioridad; si no hay datos, una sola que pide
 * registrar en vez de inventar consejos.
 */
fun analizarEntrenador(datos: DatosEntrenador): List<RecomendacionEntrenador> {
    if (datos.sinDatos) {
        return listOf(
            RecomendacionEntrenador(
                tipo = TipoRecomendacionEntrenador.SIN_DATOS,
                prioridad = PrioridadRecomendacion.ALTA,
                titulo = "Registra tu primer entreno y te aconsejo con datos",
                explicacion = "Todavía no hay sesiones, series, comidas ni peso " +
                    "registrados, así que no voy a inventarme consejos. " +
                    "Entrena con la app, marca tus comidas y pésate: con eso " +
                    "empiezo a decirte cuándo subir carga y qué ajustar.",
                datoRespaldo = "Datos registrados ahora mismo: ninguno."
            )
        )
    }

    val recomendaciones = mutableListOf<RecomendacionEntrenador>()
    recomendaciones += reglaSubirCarga(datos)
    recomendaciones += reglaEstancamiento(datos)
    recomendaciones += reglaRecordReciente(datos)
    reglaAdherencia(datos)?.let(recomendaciones::add)
    reglaDescanso(datos)?.let(recomendaciones::add)
    reglaHidratacion(datos)?.let(recomendaciones::add)
    reglaTecnica(datos)?.let(recomendaciones::add)
    reglaEvolucionPeso(datos)?.let(recomendaciones::add)
    reglaProximaSesion(datos)?.let(recomendaciones::add)

    if (recomendaciones.isEmpty()) {
        recomendaciones += RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.SIN_DATOS,
            prioridad = PrioridadRecomendacion.MEDIA,
            titulo = "Sigue registrando: aún no hay patrón que ajustar",
            explicacion = "Hay algo registrado, pero todavía no lo bastante " +
                "para detectar subidas de carga, estancamientos o semanas " +
                "flojas. Unas cuantas sesiones y marcas más y empiezo a " +
                "afinar.",
            datoRespaldo = "Sesiones registradas: ${datos.sesiones.size}; " +
                "series: ${datos.series.size}; marcas de comida esta " +
                "semana: ${datos.adherenciaSemana.size}."
        )
    }
    return recomendaciones.sortedBy { it.prioridad.ordinal }
}

/** Series efectivas (el calentamiento no cuenta) agrupadas por ejercicio. */
private fun seriesEfectivasPorEjercicio(
    datos: DatosEntrenador
): Map<String, List<SerieRealizada>> =
    datos.series.filter { !it.esCalentamiento && it.pesoKg > 0.0 }
        .groupBy { it.ejercicioId }

/** Fecha local de una serie, desde su marca de tiempo. */
private fun fechaDe(serie: SerieRealizada): LocalDate =
    Instant.ofEpochMilli(serie.fecha).atZone(ZoneId.systemDefault()).toLocalDate()

/** Nombre visible de un ejercicio, o su id si no consta en el catálogo. */
private fun nombreEjercicio(datos: DatosEntrenador, ejercicioId: String): String =
    datos.nombresEjercicio[ejercicioId] ?: ejercicioId

/** Formato de kilos en lenguaje llano: sin decimales si es entero. */
private fun kilos(valor: Double): String =
    if (valor == valor.roundToInt().toDouble()) {
        "${valor.roundToInt()} kg"
    } else {
        "${(valor * 10).roundToInt() / 10.0} kg".replace('.', ',')
    }

/**
 * Regla: subir carga. Si en las dos últimas sesiones de un ejercicio todas
 * las series efectivas salieron con RPE 7 o menos (quedaban 3+ repeticiones)
 * y con el mismo peso máximo, toca probar un poco más.
 */
private fun reglaSubirCarga(datos: DatosEntrenador): List<RecomendacionEntrenador> {
    val salida = mutableListOf<RecomendacionEntrenador>()
    for ((ejercicioId, series) in seriesEfectivasPorEjercicio(datos)) {
        val porSesion = series.groupBy { it.sesionId }
            .values.sortedBy { grupo -> grupo.maxOf { it.fecha } }
        if (porSesion.size < 2) continue
        val ultimasDos = porSesion.takeLast(2)
        val conRpe = ultimasDos.flatten().filter { it.rpe != null }
        if (conRpe.size < 4) continue
        if (conRpe.any { (it.rpe ?: 10.0) > 7.0 }) continue
        val pesoMaximo = ultimasDos.flatten().maxOf { it.pesoKg }
        val nombre = nombreEjercicio(datos, ejercicioId)
        salida += RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.SUBIR_CARGA,
            prioridad = PrioridadRecomendacion.ALTA,
            titulo = "Sube carga en $nombre",
            explicacion = "Las dos últimas sesiones te salieron cómodas, " +
                "con margen de sobra. La próxima prueba con 2,5 kg más y " +
                "mantén las repeticiones; si el RPE sube a 8-9, es tu " +
                "nuevo peso de trabajo.",
            datoRespaldo = "${conRpe.size} series con RPE anotado entre las " +
                "dos últimas sesiones, todas a RPE 7 o menos, con " +
                "${kilos(pesoMaximo)} de peso máximo."
        )
    }
    return salida
}

/**
 * Regla: estancamiento. Si el mejor 1RM estimado de un ejercicio no mejora
 * en 4 o más sesiones repartidas en al menos 3 semanas, se avisa con el
 * dato y se sugiere cambiar el estímulo, sin dramatizar.
 */
private fun reglaEstancamiento(datos: DatosEntrenador): List<RecomendacionEntrenador> {
    val salida = mutableListOf<RecomendacionEntrenador>()
    for ((ejercicioId, series) in seriesEfectivasPorEjercicio(datos)) {
        val porSesion = series.groupBy { it.sesionId }.values
            .map { grupo ->
                grupo.maxOf { it.fecha } to grupo.maxOf {
                    CalculoUnRM.calcular(it.pesoKg, it.repeticiones)
                }
            }
            .sortedBy { it.first }
        if (porSesion.size < 4) continue
        val primera = Instant.ofEpochMilli(porSesion.first().first)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        val ultima = Instant.ofEpochMilli(porSesion.last().first)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        if (ChronoUnit.DAYS.between(primera, ultima) < 21) continue
        val mejorInicial = porSesion.take(2).maxOf { it.second }
        val mejorReciente = porSesion.takeLast(2).maxOf { it.second }
        if (mejorReciente > mejorInicial * 1.01) continue
        val nombre = nombreEjercicio(datos, ejercicioId)
        salida += RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.ESTANCAMIENTO,
            prioridad = PrioridadRecomendacion.MEDIA,
            titulo = "$nombre lleva semanas sin progresar",
            explicacion = "No es un drama: pasa cuando el cuerpo se " +
                "acostumbra. Prueba una semana con una serie más, o cambia " +
                "el rango de repeticiones, o sustituye el ejercicio por uno " +
                "similar dos semanas y vuelve.",
            datoRespaldo = "${porSesion.size} sesiones en " +
                "${ChronoUnit.DAYS.between(primera, ultima)} días; mejor " +
                "1RM estimado ${kilos(mejorReciente)} frente a " +
                "${kilos(mejorInicial)} al principio del periodo."
        )
    }
    return salida
}

/**
 * Regla: récord reciente. Si en los últimos 7 días se superó el peso máximo
 * histórico anterior de un ejercicio, se celebra con el dato.
 */
private fun reglaRecordReciente(datos: DatosEntrenador): List<RecomendacionEntrenador> {
    val salida = mutableListOf<RecomendacionEntrenador>()
    val haceUnaSemana = datos.hoy.minusDays(7)
    for ((ejercicioId, series) in seriesEfectivasPorEjercicio(datos)) {
        val anteriores = series.filter { fechaDe(it).isBefore(haceUnaSemana) }
        val recientes = series.filter { !fechaDe(it).isBefore(haceUnaSemana) }
        if (anteriores.isEmpty() || recientes.isEmpty()) continue
        val maximoAnterior = anteriores.maxOf { it.pesoKg }
        val mejorReciente = recientes.maxByOrNull { it.pesoKg } ?: continue
        if (mejorReciente.pesoKg <= maximoAnterior) continue
        val nombre = nombreEjercicio(datos, ejercicioId)
        salida += RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.RECORD,
            prioridad = PrioridadRecomendacion.BAJA,
            titulo = "Récord en $nombre: ${kilos(mejorReciente.pesoKg)}",
            explicacion = "Nuevo peso máximo esta semana. Consolídalo una " +
                "sesión más antes de volver a subir, para que la técnica " +
                "lo acompañe.",
            datoRespaldo = "${kilos(mejorReciente.pesoKg)} x " +
                "${mejorReciente.repeticiones} el ${fechaDe(mejorReciente)}; " +
                "tu máximo anterior era ${kilos(maximoAnterior)}."
        )
    }
    return salida
}

/**
 * Regla: adherencia. Semana con porcentaje de cumplimiento bajo el 60 % y
 * marcas suficientes: se avisa sin sermón y con el conteo real.
 */
private fun reglaAdherencia(datos: DatosEntrenador): RecomendacionEntrenador? {
    val resumen = calcularResumenSemanalAdherencia(datos.adherenciaSemana)
    val porcentaje = resumen.porcentajeCumplimiento ?: return null
    if (resumen.cumple + resumen.noCumple < 5) return null
    if (porcentaje >= 60) return null
    return RecomendacionEntrenador(
        tipo = TipoRecomendacionEntrenador.ADHERENCIA,
        prioridad = PrioridadRecomendacion.MEDIA,
        titulo = "Semana floja de dieta: a retomar sin drama",
        explicacion = "Una semana floja no borra el trabajo. Elige la toma " +
            "que más se te escapa y asegura solo esa los próximos tres " +
            "días; el resto suele seguir solo.",
        datoRespaldo = "Esta semana: ${resumen.cumple} cumple, " +
            "${resumen.noCumple} no cumple y ${resumen.libre} libre " +
            "($porcentaje % de cumplimiento)."
    )
}

/**
 * Regla: descanso. Sueño corto anoche según Health Connect, o racha de
 * sesiones sin día de descanso en la última semana.
 */
private fun reglaDescanso(datos: DatosEntrenador): RecomendacionEntrenador? {
    val minutosSueno = datos.salud.minutosSuenoAnoche
    if (minutosSueno != null && minutosSueno in 1 until 360) {
        val horas = minutosSueno / 60
        val minutos = minutosSueno % 60
        return RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.DESCANSO,
            prioridad = PrioridadRecomendacion.ALTA,
            titulo = "Hoy entrena con cabeza: dormiste poco",
            explicacion = "Con una noche corta el rendimiento y la técnica " +
                "bajan. Mantén la sesión si te apetece, pero deja 2-3 " +
                "repeticiones en reserva y no busques récord hoy.",
            datoRespaldo = "Sueño de anoche registrado en Health Connect: " +
                "${horas} h ${minutos} min."
        )
    }
    val diasConSesion = datos.sesiones
        .map {
            Instant.ofEpochMilli(it.fecha).atZone(ZoneId.systemDefault())
                .toLocalDate()
        }
        .filter { !it.isBefore(datos.hoy.minusDays(6)) && !it.isAfter(datos.hoy) }
        .toSet()
    if (diasConSesion.size >= 6) {
        return RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.DESCANSO,
            prioridad = PrioridadRecomendacion.MEDIA,
            titulo = "Casi sin descanso esta semana",
            explicacion = "Entrenar mucho sin pausa acaba pasando factura " +
                "en cargas y articulaciones. Mete un día de descanso o de " +
                "cardio suave antes de la próxima sesión dura.",
            datoRespaldo = "Sesiones registradas en ${diasConSesion.size} de " +
                "los últimos 7 días."
        )
    }
    return null
}

/** Regla: hidratación. Agua de hoy muy por debajo del objetivo a estas horas. */
private fun reglaHidratacion(datos: DatosEntrenador): RecomendacionEntrenador? {
    val agua = datos.aguaHoyMl ?: return null
    if (datos.objetivoAguaMl <= 0) return null
    if (agua >= datos.objetivoAguaMl * 0.6) return null
    return RecomendacionEntrenador(
        tipo = TipoRecomendacionEntrenador.HIDRATACION,
        prioridad = PrioridadRecomendacion.BAJA,
        titulo = "Vas corto de agua hoy",
        explicacion = "Llegar hidratado al entreno se nota en el " +
            "rendimiento. Un vaso ahora y otro con la comida y te pones " +
            "al día.",
        datoRespaldo = "Agua registrada hoy: $agua ml de un objetivo de " +
            "${datos.objetivoAguaMl} ml."
    )
}

/**
 * Regla: técnica repetida. Si el mismo aviso aparece en varios análisis de
 * vídeo recientes, se señala con el conteo real.
 */
private fun reglaTecnica(datos: DatosEntrenador): RecomendacionEntrenador? {
    val recientes = datos.analisisTecnica
        .sortedByDescending { it.fechaHoraEpochMs }
        .take(5)
    if (recientes.size < 2) return null
    val avisosPorRegla = mutableMapOf<String, Int>()
    val ejercicioPorRegla = mutableMapOf<String, String>()
    for (analisis in recientes) {
        val reglasConAviso = analisis.repeticiones
            .flatMap { it.resultados }
            .filter { it.estado == EstadoReglaTecnica.A_REVISAR }
            .map { it.reglaId }
            .toSet()
        for (reglaId in reglasConAviso) {
            avisosPorRegla[reglaId] = (avisosPorRegla[reglaId] ?: 0) + 1
            ejercicioPorRegla[reglaId] = analisis.ejercicioNombre
        }
    }
    val (reglaId, veces) = avisosPorRegla.maxByOrNull { it.value } ?: return null
    if (veces < 2) return null
    return RecomendacionEntrenador(
        tipo = TipoRecomendacionEntrenador.TECNICA,
        prioridad = PrioridadRecomendacion.MEDIA,
        titulo = "Un aviso de técnica se repite: ${ejercicioPorRegla[reglaId]}",
        explicacion = "El mismo punto a revisar sale en varios análisis. " +
            "Baja un poco la carga una sesión, grábate de nuevo y mira si " +
            "el aviso desaparece antes de volver a subir.",
        datoRespaldo = "La regla «$reglaId» salió a revisar en $veces de " +
            "tus últimos ${recientes.size} análisis de vídeo."
    )
}

/**
 * Regla: evolución de peso. Cambio claro en 30 días con registros
 * suficientes: se muestra el dato sin juzgar ni diagnosticar.
 */
private fun reglaEvolucionPeso(datos: DatosEntrenador): RecomendacionEntrenador? {
    val ordenados = datos.pesos.sortedBy { it.fecha }
    if (ordenados.size < 4) return null
    val ultimo = ordenados.last()
    val referencia = ordenados.lastOrNull {
        !it.fecha.isAfter(ultimo.fecha.minusDays(25))
    } ?: return null
    val cambio = ultimo.pesoKg - referencia.pesoKg
    if (abs(cambio) < 1.0) return null
    val dias = ChronoUnit.DAYS.between(referencia.fecha, ultimo.fecha)
    val direccion = if (cambio > 0) "subido" else "bajado"
    return RecomendacionEntrenador(
        tipo = TipoRecomendacionEntrenador.EVOLUCION,
        prioridad = PrioridadRecomendacion.BAJA,
        titulo = "Tu peso ha $direccion ${kilos(abs(cambio))} en $dias días",
        explicacion = "Si va en la línea de tu objetivo, sigue igual. Si " +
            "no, el ajuste fino es de comida y constancia, no de una " +
            "semana de castigo: coméntalo con tu nutricionista si tienes " +
            "pauta.",
        datoRespaldo = "${kilos(referencia.pesoKg)} el ${referencia.fecha} " +
            "y ${kilos(ultimo.pesoKg)} el ${ultimo.fecha}, con " +
            "${ordenados.size} registros en el historial."
    )
}

/**
 * Regla: próxima sesión. Según los días de rutina y la última sesión
 * registrada, sugiere qué toca hoy o mañana. Sin rutina, no inventa.
 */
private fun reglaProximaSesion(datos: DatosEntrenador): RecomendacionEntrenador? {
    if (datos.rutinas.isEmpty()) return null
    val diaHoy = datos.hoy.dayOfWeek.value
    val rutinaHoy = datos.rutinas.firstOrNull { diaHoy in it.diasSemana }
    val ultimaSesion = datos.sesiones.maxByOrNull { it.fecha }
    val diasDesdeUltima = ultimaSesion?.let {
        val fecha = Instant.ofEpochMilli(it.fecha)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        ChronoUnit.DAYS.between(fecha, datos.hoy)
    }
    if (rutinaHoy != null) {
        val yaEntrenoHoy = diasDesdeUltima == 0L
        if (yaEntrenoHoy) return null
        return RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.PROXIMA_SESION,
            prioridad = PrioridadRecomendacion.MEDIA,
            titulo = "Hoy toca ${rutinaHoy.nombre}",
            explicacion = "Es el día que tu rutina marca para hoy. Entra " +
                "en Rutinas y empieza la sesión en vivo; las cargas " +
                "sugeridas salen de tu historial.",
            datoRespaldo = "Tu rutina «${rutinaHoy.nombre}» está programada " +
                "los ${nombreDia(diaHoy)}" +
                (diasDesdeUltima?.let { " y tu última sesión fue hace $it días." }
                    ?: " y aún no hay sesiones registradas.")
        )
    }
    if (diasDesdeUltima != null && diasDesdeUltima >= 4) {
        return RecomendacionEntrenador(
            tipo = TipoRecomendacionEntrenador.PROXIMA_SESION,
            prioridad = PrioridadRecomendacion.MEDIA,
            titulo = "Llevas $diasDesdeUltima días sin entrenar",
            explicacion = "Hoy no marca rutina, pero la racha se enfría. " +
                "Una sesión suave de cuerpo completo vale más que esperar " +
                "al día perfecto.",
            datoRespaldo = "Última sesión registrada: " +
                "${ultimaSesion?.nombreRutina ?: "sin nombre"}, hace " +
                "$diasDesdeUltima días."
        )
    }
    return null
}

/** Nombre del día de la semana en plural, para frases como «los lunes». */
private fun nombreDia(diaSemana: Int): String = when (diaSemana) {
    1 -> "lunes"
    2 -> "martes"
    3 -> "miércoles"
    4 -> "jueves"
    5 -> "viernes"
    6 -> "sábados"
    else -> "domingos"
}
