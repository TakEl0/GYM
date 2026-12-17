/**
 * @file ComponentesEvolucionGYM.kt
 * @brief Componentes de evolución: comparador, controles, rendimiento y fotos.
 *
 * Fotos frente/perfil/espalda desde cámara o galería, guardadas solo en
 * el móvil (nunca se suben sin cuenta y consentimiento), comparador
 * antes/después con fechas, peso y medidas, rendimiento por ejercicio
 * (1RM real y estimado, repeticiones máximas y gráfica) desde el
 * historial y tests de tiempo con cronómetro integrado (plancha,
 * paseo del granjero, personalizados…). La app muestra cambios, no
 * dictamina salud.
 */
package com.gym.app.presentation.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.data.repository.RepositorioFotosEvolucionRoom
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.ControlEvolucion
import com.gym.app.domain.model.FotoEvolucion
import com.gym.app.domain.model.RendimientoEjercicio
import com.gym.app.domain.model.CronometroTestTiempo
import com.gym.app.domain.model.RendimientoGrupoMuscular
import com.gym.app.domain.model.ResultadoTestTiempo
import com.gym.app.domain.model.ResumenTestTiempo
import com.gym.app.domain.model.TipoTestTiempo
import com.gym.app.domain.model.formatearCambioTiempo
import com.gym.app.domain.model.formatearTiempo
import com.gym.app.domain.model.formatearTiempoConDecimas
import com.gym.app.domain.model.validarResultadoTestTiempo
import com.gym.app.domain.model.VistaFoto
import com.gym.app.domain.usecase.evolucion.ComparacionEstructural
import com.gym.app.domain.model.cambioPesoEntreControles
import com.gym.app.domain.model.diasEntreControles
import com.gym.app.presentation.viewmodel.EvolucionViewModel
import java.io.File
import java.io.FileOutputStream
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.delay

internal val formatoFechaEvolucion: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault())

@Composable
internal fun ComparadorEvolucion(
    controles: List<ControlEvolucion>,
    comparacionEstructural: ComparacionEstructural?,
    analizandoEstructural: Boolean,
    alAnalizarEstructural: (FotoEvolucion, FotoEvolucion) -> Unit
) {
    if (controles.size < 2) return
    var vista by remember { mutableStateOf(VistaFoto.FRENTE) }
    val conVista = controles.filter { it.fotoDe(vista) != null }
    TituloSeccionPremium(texto = "Comparador antes / después")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VistaFoto.entries.forEach { opcion ->
            FilterChip(
                selected = vista == opcion,
                onClick = { vista = opcion },
                label = { Text(opcion.nombreVisible) }
            )
        }
    }
    if (conVista.size < 2) {
        Text(
            text = "Necesitas dos controles con foto de " +
                "${vista.nombreVisible.lowercase()} para comparar.",
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }
    val despues = conVista.first()
    val antes = conVista.last()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ColumnaComparador("Antes", antes, vista, Modifier.weight(1f))
        ColumnaComparador("Después", despues, vista, Modifier.weight(1f))
    }
    val cambio = cambioPesoEntreControles(antes, despues)
    Text(
        text = buildString {
            append("${diasEntreControles(antes, despues)} días entre controles")
            if (cambio != null) {
                append(" · peso ${formatearCambio(cambio)} kg")
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold
    )
    val fotoAntes = antes.fotoDe(vista)
    val fotoDespues = despues.fotoDe(vista)
    if (fotoAntes != null && fotoDespues != null) {
        Button(
            onClick = { alAnalizarEstructural(fotoAntes, fotoDespues) },
            enabled = !analizandoEstructural,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (analizandoEstructural) {
                    "Analizando en tu móvil…"
                } else {
                    "Comparación estructural por imagen"
                }
            )
        }
        Text(
            text = "Mide inclinación de hombros, caderas y tronco y la " +
                "proporción hombros/cadera en ambas fotos, en tu móvil. " +
                "Las fotos no salen del dispositivo.",
            style = MaterialTheme.typography.bodySmall
        )
    }
    comparacionEstructural?.takeIf { it.vista == vista }?.let { comparacion ->
        TarjetaComparacionEstructural(comparacion)
    }
}

/** Tarjeta con las medidas estructurales antes/después y su lectura en llano. */
@Composable
internal fun TarjetaComparacionEstructural(comparacion: ComparacionEstructural) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = androidx.compose.material3.CardDefaults
            .cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Estructura en la foto de " +
                    comparacion.vista.nombreVisible.lowercase(),
                fontWeight = FontWeight.SemiBold
            )
            FilaMedidaEstructural(
                "Inclinación de hombros",
                comparacion.antes.inclinacionHombrosGrados,
                comparacion.despues.inclinacionHombrosGrados,
                "°"
            )
            FilaMedidaEstructural(
                "Inclinación de caderas",
                comparacion.antes.inclinacionCaderasGrados,
                comparacion.despues.inclinacionCaderasGrados,
                "°"
            )
            FilaMedidaEstructural(
                "Inclinación del tronco",
                comparacion.antes.inclinacionTroncoGrados,
                comparacion.despues.inclinacionTroncoGrados,
                "°"
            )
            val proporcionAntes = comparacion.antes.proporcionHombrosCadera
            val proporcionDespues = comparacion.despues.proporcionHombrosCadera
            if (proporcionAntes != null && proporcionDespues != null) {
                FilaMedidaEstructural(
                    "Proporción hombros/cadera",
                    proporcionAntes,
                    proporcionDespues,
                    ""
                )
            }
            comparacion.mensajes.forEach { mensaje ->
                Text(text = "• $mensaje", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Una medida estructural: antes → después con su cambio. */
@Composable
internal fun FilaMedidaEstructural(
    nombre: String,
    antes: Double,
    despues: Double,
    unidad: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(nombre, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "${formatearDecimal(antes)}$unidad → " +
                "${formatearDecimal(despues)}$unidad " +
                "(${formatearCambioDecimal(despues - antes)}$unidad)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Una columna del comparador: foto con etiqueta, fecha y peso encima. */
@Composable
internal fun ColumnaComparador(
    titulo: String,
    control: ControlEvolucion,
    vista: VistaFoto,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(RadioTarjetaPremium))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            control.fotoDe(vista)?.let { foto ->
                FotoEvolucionImagen(
                    foto,
                    Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                ChipPremium(
                    texto = titulo.uppercase(),
                    colorFondo = if (titulo == "Después") {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    },
                    colorTexto = if (titulo == "Después") {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = control.fecha.format(formatoFechaEvolucion),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                control.pesoKg?.let {
                    Text(
                        text = "${formatearNumero(it)} kg",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        control.medidas?.let { medidas ->
            medidas.cinturaCm?.let { Text("Cintura ${formatearNumero(it)} cm") }
            medidas.pechoCm?.let { Text("Pecho ${formatearNumero(it)} cm") }
            medidas.brazoCm?.let { Text("Brazo ${formatearNumero(it)} cm") }
            medidas.musloCm?.let { Text("Muslo ${formatearNumero(it)} cm") }
            medidas.caderaCm?.let { Text("Cadera ${formatearNumero(it)} cm") }
        }
    }
}

/** Tarjeta de un control con sus fotos y opción de eliminar cada una. */
@Composable
internal fun TarjetaControl(
    control: ControlEvolucion,
    alEliminar: (FotoEvolucion) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = androidx.compose.material3.CardDefaults
            .cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = buildString {
                    append(control.fecha.format(formatoFechaEvolucion))
                    control.pesoKg?.let { append(" · ${formatearNumero(it)} kg") }
                    control.medidas?.cinturaCm?.let {
                        append(" · cintura ${formatearNumero(it)} cm")
                    }
                },
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                control.fotos.forEach { foto ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FotoEvolucionImagen(
                            foto,
                            Modifier.fillMaxWidth().aspectRatio(0.75f)
                        )
                        Text(
                            foto.vista.nombreVisible,
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(onClick = { alEliminar(foto) }) {
                            Text("Eliminar")
                        }
                    }
                }
            }
        }
    }
}

/** Tarjeta de rendimiento de un ejercicio con su gráfica de evolución. */
@Composable
internal fun TarjetaRendimiento(rendimiento: RendimientoEjercicio) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = androidx.compose.material3.CardDefaults
            .cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(rendimiento.nombre, fontWeight = FontWeight.SemiBold)
            Text(
                text = buildString {
                    rendimiento.unRMRealKg?.let {
                        append("1RM real ${formatearNumero(it)} kg · ")
                    }
                    append("1RM estimado ${formatearNumero(rendimiento.unRMEstimadoKg)} kg")
                    append(
                        " · reps máx ${rendimiento.repeticionesMaximas} " +
                            "con ${formatearNumero(rendimiento.pesoRepeticionesMaximasKg)} kg"
                    )
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (rendimiento.evolucion.size >= 2) {
                GraficaEvolucionEjercicio(rendimiento)
                Text(
                    text = "Evolución del 1RM estimado por día de entreno",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Tarjeta de un grupo muscular con volumen, mejor marca y gráfica. */
@Composable
internal fun TarjetaGrupoMuscular(grupo: RendimientoGrupoMuscular) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = androidx.compose.material3.CardDefaults
            .cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = grupo.grupo.lowercase()
                    .replaceFirstChar { it.uppercase() },
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Volumen total ${formatearNumero(grupo.volumenTotalKg)} kg · " +
                    "${grupo.totalSeriesEfectivas} series efectivas · " +
                    "mejor 1RM estimado ${formatearNumero(grupo.mejorUnRMEstimadoKg)} kg",
                style = MaterialTheme.typography.bodyMedium
            )
            if (grupo.evolucionVolumen.size >= 2) {
                GraficaVolumenGrupo(grupo)
                Text(
                    text = "Volumen efectivo por día de entreno",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Gráfica de barras del volumen efectivo por día de un grupo muscular. */
@Composable
internal fun GraficaVolumenGrupo(grupo: RendimientoGrupoMuscular) {
    val colorBarra = MaterialTheme.colorScheme.secondary
    val puntos = grupo.evolucionVolumen
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                RoundedCornerShape(14.dp)
            )
            .padding(8.dp)
    ) {
        val maximo = puntos.maxOf { it.volumenKg }.takeIf { it > 0.0 } ?: 1.0
        val anchoHueco = size.width / puntos.size
        val anchoBarra = anchoHueco * 0.6f
        puntos.forEachIndexed { indice, punto ->
            val alto = (punto.volumenKg / maximo).toFloat() * size.height
            drawRect(
                color = colorBarra,
                topLeft = Offset(
                    x = indice * anchoHueco + (anchoHueco - anchoBarra) / 2f,
                    y = size.height - alto
                ),
                size = androidx.compose.ui.geometry.Size(anchoBarra, alto)
            )
        }
    }
}

/** Gráfica de línea del 1RM estimado por día. */
@Composable
internal fun GraficaEvolucionEjercicio(rendimiento: RendimientoEjercicio) {
    val colorLinea = MaterialTheme.colorScheme.primary
    val puntos = rendimiento.evolucion
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                RoundedCornerShape(14.dp)
            )
            .padding(8.dp)
    ) {
        val min = puntos.minOf { it.unRMEstimadoKg }
        val max = puntos.maxOf { it.unRMEstimadoKg }
        val rango = (max - min).takeIf { it > 0.0 } ?: 1.0
        fun punto(indice: Int): Offset {
            val x = if (puntos.size == 1) size.width / 2f
            else size.width * indice / (puntos.size - 1)
            val y = size.height -
                ((puntos[indice].unRMEstimadoKg - min) / rango).toFloat() * size.height
            return Offset(x, y)
        }
        for (i in 0 until puntos.size - 1) {
            drawLine(
                color = colorLinea,
                start = punto(i),
                end = punto(i + 1),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
        puntos.indices.forEach { i ->
            drawCircle(color = colorLinea, radius = 5f, center = punto(i))
        }
    }
}

/** Imagen de una foto de evolución desde el almacenamiento interno. */
@Composable
internal fun FotoEvolucionImagen(foto: FotoEvolucion, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val bitmap = remember(foto.nombreArchivo) {
        val archivo = File(
            RepositorioFotosEvolucionRoom.carpetaEvolucion(contexto),
            foto.nombreArchivo
        )
        if (archivo.exists()) decodificarMuestreado(archivo) else null
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Foto de ${foto.vista.nombreVisible.lowercase()} " +
                "del ${foto.fecha.format(formatoFechaEvolucion)}",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(RadioTarjetaPremium))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(RadioTarjetaPremium))
                .background(Color.Gray)
        ) {
            Text("Foto no encontrada en el móvil", modifier = Modifier.padding(8.dp))
        }
    }
}

/** Decodifica una imagen muestreada para no cargar la foto entera en memoria. */
internal fun decodificarMuestreado(archivo: File): Bitmap? {
    val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(archivo.absolutePath, opciones)
    var muestra = 1
    while (opciones.outWidth / (muestra * 2) >= 600 &&
        opciones.outHeight / (muestra * 2) >= 600
    ) {
        muestra *= 2
    }
    return BitmapFactory.decodeFile(
        archivo.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = muestra }
    )
}

/** Guarda el bitmap de la cámara en la carpeta privada; devuelve el nombre. */
internal fun guardarBitmapEvolucion(contexto: Context, bitmap: Bitmap): String? {
    return try {
        val nombre = "evolucion_${UUID.randomUUID()}.jpg"
        val archivo = File(
            RepositorioFotosEvolucionRoom.carpetaEvolucion(contexto), nombre
        )
        FileOutputStream(archivo).use { salida ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, salida)
        }
        nombre
    } catch (_: Exception) {
        null
    }
}

/** Copia una imagen de la galería a la carpeta privada; devuelve el nombre. */
internal fun copiarUriEvolucion(contexto: Context, uri: Uri): String? {
    return try {
        val nombre = "evolucion_${UUID.randomUUID()}.jpg"
        val archivo = File(
            RepositorioFotosEvolucionRoom.carpetaEvolucion(contexto), nombre
        )
        contexto.contentResolver.openInputStream(uri)?.use { entrada ->
            FileOutputStream(archivo).use { salida -> entrada.copyTo(salida) }
        } ?: return null
        nombre
    } catch (_: Exception) {
        null
    }
}

internal fun formatearNumero(valor: Double): String =
    if (valor % 1.0 == 0.0) valor.toInt().toString()
    else String.format(Locale.getDefault(), "%.1f", valor)

internal fun formatearCambio(valor: Double): String =
    (if (valor > 0) "+" else "") + formatearNumero(valor)

internal fun formatearDecimal(valor: Double): String =
    String.format(Locale.getDefault(), "%.1f", valor)

internal fun formatearCambioDecimal(valor: Double): String =
    (if (valor > 0) "+" else "") + formatearDecimal(valor)

/**
 * @brief Resumen premium de evolución como en la maqueta: gráfica de peso
 * corporal entre controles, medidas actuales con su cambio y mejor marca.
 * Solo se muestra lo que existe de verdad; sin datos no se inventa nada.
 * @param controles Controles del más reciente al más antiguo.
 * @param rendimiento Rendimiento por ejercicio desde las series reales.
 */
@Composable
internal fun ResumenEvolucionPremium(
    controles: List<ControlEvolucion>,
    rendimiento: List<RendimientoEjercicio>
) {
    val conPeso = controles.filter { it.pesoKg != null }
        .sortedBy { it.fecha }
    if (conPeso.size >= 2) {
        TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Peso corporal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    val cambio = conPeso.last().pesoKg!! - conPeso.first().pesoKg!!
                    ChipPremium(
                        texto = "${formatearCambio(cambio)} kg",
                        colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                        colorTexto = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                GraficaPesoControles(conPeso)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${formatearNumero(conPeso.first().pesoKg!!)} kg · " +
                            conPeso.first().fecha.format(formatoFechaEvolucion),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatearNumero(conPeso.last().pesoKg!!)} kg · " +
                            conPeso.last().fecha.format(formatoFechaEvolucion),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    val ultimoConMedidas = controles.firstOrNull { it.medidas != null }
    val anteriorConMedidas = controles.drop(1)
        .firstOrNull { it.medidas != null }
    if (ultimoConMedidas?.medidas != null) {
        val medidas = ultimoConMedidas.medidas!!
        val anteriores = anteriorConMedidas?.medidas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            medidas.cinturaCm?.let {
                TarjetaMedidaActual(
                    nombre = "Cintura",
                    valorCm = it,
                    cambioCm = anteriores?.cinturaCm?.let { antes -> it - antes },
                    modifier = Modifier.weight(1f)
                )
            }
            medidas.pechoCm?.let {
                TarjetaMedidaActual(
                    nombre = "Pecho",
                    valorCm = it,
                    cambioCm = anteriores?.pechoCm?.let { antes -> it - antes },
                    modifier = Modifier.weight(1f)
                )
            }
            medidas.brazoCm?.let {
                TarjetaMedidaActual(
                    nombre = "Brazo",
                    valorCm = it,
                    cambioCm = anteriores?.brazoCm?.let { antes -> it - antes },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    val mejor = rendimiento.maxByOrNull { it.unRMEstimadoKg }
    if (mejor != null && mejor.unRMEstimadoKg > 0.0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(RadioTarjetaPremium),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            ),
            elevation = androidx.compose.material3.CardDefaults
                .cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            MaterialTheme.colorScheme.onSecondaryContainer
                                .copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mejor marca",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "1RM estimado · ${mejor.nombre}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                            .copy(alpha = 0.85f)
                    )
                }
                Text(
                    text = "${formatearNumero(mejor.unRMEstimadoKg)} kg",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/** Medida actual en tarjeta pequeña con su cambio frente al control anterior. */
@Composable
internal fun TarjetaMedidaActual(
    nombre: String,
    valorCm: Double,
    cambioCm: Double?,
    modifier: Modifier = Modifier
) {
    TarjetaPremium(modifier = modifier) {
        Column {
            Text(
                text = nombre,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${formatearNumero(valorCm)} cm",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            if (cambioCm != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${formatearCambio(cambioCm)} cm",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Gráfica de línea con área del peso corporal entre controles. */
@Composable
internal fun GraficaPesoControles(controles: List<ControlEvolucion>) {
    val colorLinea = MaterialTheme.colorScheme.primary
    val colorArea = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val pesos = controles.mapNotNull { it.pesoKg }
    if (pesos.size < 2) return
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        val min = pesos.min()
        val max = pesos.max()
        val rango = (max - min).takeIf { it > 0.0 } ?: 1.0
        fun punto(indice: Int): Offset {
            val x = size.width * indice / (pesos.size - 1)
            val y = size.height -
                ((pesos[indice] - min) / rango).toFloat() * size.height
            return Offset(x, y)
        }
        val area = Path().apply {
            moveTo(punto(0).x, size.height)
            pesos.indices.forEach { i -> lineTo(punto(i).x, punto(i).y) }
            lineTo(punto(pesos.lastIndex).x, size.height)
            close()
        }
        drawPath(path = area, color = colorArea)
        for (i in 0 until pesos.size - 1) {
            drawLine(
                color = colorLinea,
                start = punto(i),
                end = punto(i + 1),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
        pesos.indices.forEach { i ->
            drawCircle(color = colorLinea, radius = 6f, center = punto(i))
            drawCircle(
                color = Color.White,
                radius = 2.5f,
                center = punto(i)
            )
        }
    }
}
