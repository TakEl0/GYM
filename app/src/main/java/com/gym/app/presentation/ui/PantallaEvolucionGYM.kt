/**
 * @file PantallaEvolucionGYM.kt
 * @brief Evolución con fotos de control y tests de rendimiento.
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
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

private val formatoFechaEvolucion: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault())

/**
 * @brief Pantalla de evolución con fotos y tests de rendimiento.
 * @param contenedor Contenedor de dependencias.
 * @param alVolver Acción para volver atrás.
 */
@Composable
fun PantallaEvolucionGYM(
    contenedor: ContenedorDependencias,
    alVolver: () -> Unit = {}
) {
    val viewModel: EvolucionViewModel = viewModel { EvolucionViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    // Calidad completa, app premium: la cámara escribe la foto a máxima
    // resolución directamente en el archivo privado vía FileProvider.
    var archivoCamara by remember { mutableStateOf<File?>(null) }
    val camara = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { exito ->
        val archivo = archivoCamara
        if (exito && archivo != null && archivo.exists() && archivo.length() > 0) {
            viewModel.registrarFoto(archivo.name)
        } else {
            archivo?.delete()
        }
        archivoCamara = null
    }
    fun lanzarCamara() {
        val carpeta = File(contexto.filesDir, "evolucion").apply { mkdirs() }
        val archivo = File(carpeta, "evolucion-${System.currentTimeMillis()}.jpg")
        archivoCamara = archivo
        val uri = FileProvider.getUriForFile(
            contexto, contexto.packageName + ".fileprovider", archivo
        )
        camara.launch(uri)
    }
    val galeria = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val nombre = copiarUriEvolucion(contexto, uri)
            if (nombre != null) viewModel.registrarFoto(nombre)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Evolución",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Fotos de control y tests de rendimiento. Las fotos se " +
                "guardan solo en tu móvil: nunca se suben sin cuenta y " +
                "sin tu consentimiento. La app muestra cambios, no " +
                "dictamina salud.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Nuevo control de hoy",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Misma postura y misma luz en cada control: frente, " +
                "perfil y espalda. Registra también tu peso y medidas " +
                "de hoy para que el comparador los enseñe.",
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VistaFoto.entries.forEach { vista ->
                FilterChip(
                    selected = estado.vistaSeleccionada == vista,
                    onClick = { viewModel.seleccionarVista(vista) },
                    label = { Text(vista.nombreVisible) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { lanzarCamara() },
                modifier = Modifier.weight(1f)
            ) { Text("Hacer foto") }
            OutlinedButton(
                onClick = { galeria.launch("image/*") },
                modifier = Modifier.weight(1f)
            ) { Text("Desde galería") }
        }
        estado.mensaje?.let {
            Text(it, color = MaterialTheme.colorScheme.tertiary)
        }
        estado.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        ComparadorEvolucion(
            controles = estado.controles,
            comparacionEstructural = estado.comparacionEstructural,
            analizandoEstructural = estado.analizandoEstructural,
            alAnalizarEstructural = viewModel::analizarComparacionEstructural
        )

        Text(
            text = "Controles",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (estado.controles.isEmpty()) {
            Text(
                text = "Todavía no hay fotos de control. Haz la primera " +
                    "hoy: dentro de unas semanas será tu «antes».",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            estado.controles.forEach { control ->
                TarjetaControl(
                    control = control,
                    alEliminar = viewModel::eliminarFoto
                )
            }
        }

        Text(
            text = "Tests de rendimiento",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Desde tus series efectivas registradas: 1RM real si " +
                "has hecho una serie de 1 repetición, 1RM estimado y " +
                "repeticiones máximas por ejercicio.",
            style = MaterialTheme.typography.bodySmall
        )
        if (estado.rendimiento.isEmpty()) {
            Text(
                text = "Aún no hay series efectivas registradas. Entrena " +
                    "en vivo y aquí aparecerán tus marcas por ejercicio.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            estado.rendimiento.forEach { rendimiento ->
                TarjetaRendimiento(rendimiento)
            }
        }

        if (estado.rendimientoPorGrupo.isNotEmpty()) {
            Text(
                text = "Rendimiento por grupo muscular",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Volumen efectivo (kg × repeticiones) y mejor 1RM " +
                    "estimado por grupo principal, con la evolución del " +
                    "volumen por día de entreno.",
                style = MaterialTheme.typography.bodySmall
            )
            estado.rendimientoPorGrupo.forEach { grupo ->
                TarjetaGrupoMuscular(grupo)
            }
        }
        SeccionTestsTiempo(
            resumenes = estado.testsTiempo,
            alGuardar = viewModel::registrarTestTiempo,
            alEliminar = viewModel::eliminarTestTiempo
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** Comparador antes/después lado a lado por vista, con análisis estructural. */
@Composable
private fun ComparadorEvolucion(
    controles: List<ControlEvolucion>,
    comparacionEstructural: ComparacionEstructural?,
    analizandoEstructural: Boolean,
    alAnalizarEstructural: (FotoEvolucion, FotoEvolucion) -> Unit
) {
    if (controles.size < 2) return
    var vista by remember { mutableStateOf(VistaFoto.FRENTE) }
    val conVista = controles.filter { it.fotoDe(vista) != null }
    Text(
        text = "Comparador antes / después",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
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
private fun TarjetaComparacionEstructural(comparacion: ComparacionEstructural) {
    Card(modifier = Modifier.fillMaxWidth()) {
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
private fun FilaMedidaEstructural(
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

/** Una columna del comparador: foto, fecha, peso y medidas del control. */
@Composable
private fun ColumnaComparador(
    titulo: String,
    control: ControlEvolucion,
    vista: VistaFoto,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, fontWeight = FontWeight.Bold)
        control.fotoDe(vista)?.let { foto ->
            FotoEvolucionImagen(foto, Modifier.fillMaxWidth().aspectRatio(0.75f))
        }
        Text(control.fecha.format(formatoFechaEvolucion))
        control.pesoKg?.let { Text("${formatearNumero(it)} kg") }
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
private fun TarjetaControl(
    control: ControlEvolucion,
    alEliminar: (FotoEvolucion) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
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
private fun TarjetaRendimiento(rendimiento: RendimientoEjercicio) {
    Card(modifier = Modifier.fillMaxWidth()) {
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
private fun TarjetaGrupoMuscular(grupo: RendimientoGrupoMuscular) {
    Card(modifier = Modifier.fillMaxWidth()) {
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
private fun GraficaVolumenGrupo(grupo: RendimientoGrupoMuscular) {
    val colorBarra = MaterialTheme.colorScheme.secondary
    val puntos = grupo.evolucionVolumen
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(8.dp)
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
private fun GraficaEvolucionEjercicio(rendimiento: RendimientoEjercicio) {
    val colorLinea = MaterialTheme.colorScheme.primary
    val puntos = rendimiento.evolucion
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(8.dp)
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
private fun FotoEvolucionImagen(foto: FotoEvolucion, modifier: Modifier = Modifier) {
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
            modifier = modifier.clip(RoundedCornerShape(8.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Gray)
        ) {
            Text("Foto no encontrada en el móvil", modifier = Modifier.padding(8.dp))
        }
    }
}

/** Decodifica una imagen muestreada para no cargar la foto entera en memoria. */
private fun decodificarMuestreado(archivo: File): Bitmap? {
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
private fun guardarBitmapEvolucion(contexto: Context, bitmap: Bitmap): String? {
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
private fun copiarUriEvolucion(contexto: Context, uri: Uri): String? {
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

private fun formatearNumero(valor: Double): String =
    if (valor % 1.0 == 0.0) valor.toInt().toString()
    else String.format(Locale.getDefault(), "%.1f", valor)

private fun formatearCambio(valor: Double): String =
    (if (valor > 0) "+" else "") + formatearNumero(valor)

private fun formatearDecimal(valor: Double): String =
    String.format(Locale.getDefault(), "%.1f", valor)

private fun formatearCambioDecimal(valor: Double): String =
    (if (valor > 0) "+" else "") + formatearDecimal(valor)

/**
 * Sección de tests de tiempo: cronómetro integrado para aguantes
 * isométricos y paseo del granjero, registro del resultado de hoy e
 * historial por test con mejor marca, último resultado, cambio y
 * gráfica. Todo en local y solo desde lo registrado.
 */
@Composable
private fun SeccionTestsTiempo(
    resumenes: List<ResumenTestTiempo>,
    alGuardar: (TipoTestTiempo, String?, Double, Double?, String?) -> Unit,
    alEliminar: (ResultadoTestTiempo) -> Unit
) {
    Text(
        text = "Tests de tiempos",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        text = "Cronometra el aguante con la app o anota los segundos " +
            "si lo mediste fuera. Cada test guarda su historial con " +
            "tu mejor marca: compárate contigo, sin marcas inventadas.",
        style = MaterialTheme.typography.bodySmall
    )
    TarjetaCronometroTestTiempo(alGuardar)
    if (resumenes.isEmpty()) {
        Text(
            text = "Todavía no hay tests de tiempo registrados. El " +
                "primero de hoy será tu marca a batir.",
            style = MaterialTheme.typography.bodyMedium
        )
    } else {
        resumenes.forEach { resumen ->
            TarjetaResumenTestTiempo(resumen, alEliminar)
        }
    }
}

/**
 * Tarjeta del cronómetro: elige el test, cuenta atrás de 3 segundos
 * para colocarte, tiempo grande en pantalla (que no se apaga mientras
 * corre), pausa, parar y guardar el resultado de hoy. También permite
 * anotar los segundos a mano sin cronometrar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaCronometroTestTiempo(
    alGuardar: (TipoTestTiempo, String?, Double, Double?, String?) -> Unit
) {
    val contexto = LocalContext.current
    var tipo by remember { mutableStateOf(TipoTestTiempo.PLANCHA) }
    var nombrePersonalizado by remember { mutableStateOf("") }
    var pesoTexto by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var segundosManuales by remember { mutableStateOf("") }
    var errorLocal by remember { mutableStateOf<String?>(null) }

    val cronometro = remember { CronometroTestTiempo() }
    var corriendo by remember { mutableStateOf(false) }
    var cuentaAtras by remember { mutableStateOf<Int?>(null) }
    var tiempoMostradoMs by remember { mutableStateOf(0L) }
    var tiempoDetenidoSegundos by remember { mutableStateOf<Double?>(null) }

    // Mientras el cronómetro corre (o cuenta atrás), la pantalla no se
    // apaga: el móvil suele estar en el suelo durante la plancha.
    val vista = LocalView.current
    DisposableEffect(corriendo, cuentaAtras) {
        val ventana = (vista.context as? android.app.Activity)?.window
        if (corriendo || cuentaAtras != null) {
            ventana?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            ventana?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            ventana?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Cuenta atrás de salida: 3, 2, 1 con vibración corta y arranque.
    LaunchedEffect(cuentaAtras) {
        val restante = cuentaAtras ?: return@LaunchedEffect
        vibrarTestTiempo(contexto, 80L)
        delay(1_000L)
        if (cuentaAtras == restante) {
            if (restante > 1) {
                cuentaAtras = restante - 1
            } else {
                cuentaAtras = null
                cronometro.reiniciar()
                cronometro.arrancar(SystemClock.elapsedRealtime())
                tiempoDetenidoSegundos = null
                corriendo = true
                vibrarTestTiempo(contexto, 300L)
            }
        }
    }

    // Refresco del tiempo en pantalla mientras corre.
    LaunchedEffect(corriendo) {
        while (corriendo) {
            tiempoMostradoMs =
                cronometro.transcurridoMs(SystemClock.elapsedRealtime())
            delay(100L)
        }
    }

    fun reiniciarCronometro() {
        cuentaAtras = null
        corriendo = false
        cronometro.reiniciar()
        tiempoMostradoMs = 0L
        tiempoDetenidoSegundos = null
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Cronómetro de test",
                fontWeight = FontWeight.SemiBold
            )
            // Selector de test: chips que fluyen según el ancho.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoTestTiempo.entries.forEach { opcion ->
                    FilterChip(
                        selected = tipo == opcion,
                        onClick = {
                            tipo = opcion
                            errorLocal = null
                        },
                        enabled = !corriendo && cuentaAtras == null,
                        label = { Text(opcion.nombreVisible) }
                    )
                }
            }
            Text(
                text = tipo.descripcion,
                style = MaterialTheme.typography.bodySmall
            )
            if (tipo == TipoTestTiempo.PERSONALIZADO) {
                OutlinedTextField(
                    value = nombrePersonalizado,
                    onValueChange = { nombrePersonalizado = it },
                    label = { Text("Nombre de tu test") },
                    placeholder = { Text("Ej.: colgado de la barra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = when {
                    cuentaAtras != null -> cuentaAtras.toString()
                    else -> formatearTiempoConDecimas(
                        tiempoMostradoMs / 1_000.0
                    )
                },
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    cuentaAtras != null -> {
                        OutlinedButton(
                            onClick = { reiniciarCronometro() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancelar") }
                    }
                    corriendo -> {
                        Button(
                            onClick = {
                                val segundos = cronometro.detener(
                                    SystemClock.elapsedRealtime()
                                )
                                corriendo = false
                                tiempoMostradoMs =
                                    cronometro.transcurridoMs(
                                        SystemClock.elapsedRealtime()
                                    )
                                tiempoDetenidoSegundos = segundos
                                vibrarTestTiempo(contexto, 300L)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Parar") }
                        OutlinedButton(
                            onClick = {
                                cronometro.pausar(
                                    SystemClock.elapsedRealtime()
                                )
                                corriendo = false
                                tiempoMostradoMs =
                                    cronometro.transcurridoMs(
                                        SystemClock.elapsedRealtime()
                                    )
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Pausa") }
                    }
                    tiempoDetenidoSegundos != null ||
                        tiempoMostradoMs > 0L -> {
                        Button(
                            onClick = {
                                cronometro.arrancar(
                                    SystemClock.elapsedRealtime()
                                )
                                tiempoDetenidoSegundos = null
                                corriendo = true
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Seguir") }
                        OutlinedButton(
                            onClick = { reiniciarCronometro() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Reiniciar") }
                    }
                    else -> {
                        Button(
                            onClick = {
                                errorLocal = null
                                cuentaAtras = 3
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Empezar (cuenta atrás)") }
                    }
                }
            }

            if (tipo.admitePeso) {
                OutlinedTextField(
                    value = pesoTexto,
                    onValueChange = { pesoTexto = it },
                    label = { Text("Peso usado (kg, opcional)") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = notas,
                onValueChange = { notas = it },
                label = { Text("Notas (opcional)") },
                placeholder = {
                    Text("Ej.: lado izquierdo, con magnesio…")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = segundosManuales,
                onValueChange = { segundosManuales = it },
                label = { Text("O anota los segundos a mano") },
                placeholder = { Text("Ej.: 75 si lo mediste fuera") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            errorLocal?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val manual = segundosManuales.trim()
                        .replace(',', '.').toDoubleOrNull()
                    val segundos = when {
                        segundosManuales.isNotBlank() -> manual
                        else -> tiempoDetenidoSegundos
                            ?: (tiempoMostradoMs / 1_000.0)
                                .takeIf { it > 0.0 }
                    }
                    val peso = if (pesoTexto.isBlank()) {
                        null
                    } else {
                        pesoTexto.trim().replace(',', '.').toDoubleOrNull()
                    }
                    when {
                        segundos == null -> errorLocal =
                            "Cronometra el test y para el cronómetro, o " +
                                "anota los segundos a mano."
                        pesoTexto.isNotBlank() && peso == null ->
                            errorLocal = "Revisa el peso: escribe solo " +
                                "el número en kg, o déjalo en blanco."
                        else -> {
                            val motivo = validarResultadoTestTiempo(
                                tipo = tipo,
                                nombrePersonalizado = nombrePersonalizado,
                                segundos = segundos,
                                fecha = LocalDate.now(),
                                pesoKg = peso,
                                notas = notas
                            )
                            if (motivo != null) {
                                errorLocal = motivo
                            } else {
                                alGuardar(
                                    tipo,
                                    nombrePersonalizado,
                                    segundos,
                                    peso,
                                    notas
                                )
                                errorLocal = null
                                segundosManuales = ""
                                notas = ""
                                reiniciarCronometro()
                            }
                        }
                    }
                },
                enabled = !corriendo && cuentaAtras == null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar resultado de hoy") }
        }
    }
}

/** Vibración corta de aviso del cronómetro; si falla, se ignora. */
private fun vibrarTestTiempo(contexto: Context, duracionMs: Long) {
    try {
        val vibrador = contexto.getSystemService(Vibrator::class.java)
        vibrador?.vibrate(
            VibrationEffect.createOneShot(
                duracionMs,
                VibrationEffect.DEFAULT_AMPLITUDE
            )
        )
    } catch (_: Exception) {
        // Sin vibración el cronómetro sigue funcionando igual.
    }
}

/**
 * Tarjeta de historial de un test de tiempo: mejor marca con su
 * fecha, último resultado y su cambio frente al anterior y frente a
 * la mejor marca, gráfica de evolución y resultados con opción de
 * eliminar. Sin comparativa inventada: con un solo resultado no hay
 * cambio que enseñar.
 */
@Composable
private fun TarjetaResumenTestTiempo(
    resumen: ResumenTestTiempo,
    alEliminar: (ResultadoTestTiempo) -> Unit
) {
    var verTodo by remember(resumen.clave) { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(resumen.nombreVisible, fontWeight = FontWeight.SemiBold)
            Text(
                text = buildString {
                    append(
                        "Mejor marca ${formatearTiempo(resumen.mejor.segundos)}" +
                            " (${resumen.mejor.fecha.format(formatoFechaEvolucion)}"
                    )
                    resumen.mejor.pesoKg?.let {
                        append(", con ${formatearNumero(it)} kg")
                    }
                    append(")")
                    append(
                        " · último ${formatearTiempo(resumen.ultimo.segundos)}" +
                            " (${resumen.ultimo.fecha.format(formatoFechaEvolucion)}"
                    )
                    resumen.ultimo.pesoKg?.let {
                        append(", con ${formatearNumero(it)} kg")
                    }
                    append(")")
                },
                style = MaterialTheme.typography.bodyMedium
            )
            val cambio = resumen.cambioUltimoSegundos
            Text(
                text = when {
                    cambio == null ->
                        "Un solo resultado registrado: el próximo " +
                            "traerá la comparativa."
                    resumen.ultimoEsMejorMarca ->
                        "El último es tu mejor marca " +
                            "(${formatearCambioTiempo(cambio)} frente " +
                            "al anterior)."
                    resumen.diferenciaConMejorSegundos == 0.0 ->
                        "El último iguala tu mejor marca " +
                            "(${formatearCambioTiempo(cambio)} frente " +
                            "al anterior)."
                    else ->
                        "Último frente al anterior: " +
                            "${formatearCambioTiempo(cambio)} · " +
                            "a ${formatearTiempo(-resumen.diferenciaConMejorSegundos)} " +
                            "de tu mejor marca."
                },
                style = MaterialTheme.typography.bodySmall
            )
            if (resumen.tipo.admitePeso) {
                Text(
                    text = "Compara tiempos con pesos parecidos: más " +
                        "peso y mismo tiempo también es progreso.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (resumen.historial.size >= 2) {
                GraficaTestTiempo(resumen)
                Text(
                    text = "Evolución del tiempo por resultado " +
                        "(${resumen.totalResultados} registrados)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            val visibles = if (verTodo) {
                resumen.historial.reversed()
            } else {
                resumen.historial.reversed().take(5)
            }
            visibles.forEach { resultado ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                append(
                                    resultado.fecha
                                        .format(formatoFechaEvolucion)
                                )
                                append(
                                    " · ${formatearTiempo(resultado.segundos)}"
                                )
                                resultado.pesoKg?.let {
                                    append(" · ${formatearNumero(it)} kg")
                                }
                                if (resultado.id == resumen.mejor.id) {
                                    append(" · mejor marca")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        resultado.notas?.let { nota ->
                            Text(
                                text = nota,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    OutlinedButton(onClick = { alEliminar(resultado) }) {
                        Text("Eliminar")
                    }
                }
            }
            if (resumen.historial.size > 5) {
                OutlinedButton(
                    onClick = { verTodo = !verTodo },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (verTodo) {
                            "Ver solo los últimos 5"
                        } else {
                            "Ver todo el historial " +
                                "(${resumen.totalResultados})"
                        }
                    )
                }
            }
        }
    }
}

/** Gráfica de línea de los segundos por resultado de un test. */
@Composable
private fun GraficaTestTiempo(resumen: ResumenTestTiempo) {
    val colorLinea = MaterialTheme.colorScheme.primary
    val puntos = resumen.historial
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(8.dp)
            )
            .padding(8.dp)
    ) {
        val min = puntos.minOf { it.segundos }
        val max = puntos.maxOf { it.segundos }
        val rango = (max - min).takeIf { it > 0.0 } ?: 1.0
        fun punto(indice: Int): Offset {
            val x = if (puntos.size == 1) size.width / 2f
            else size.width * indice / (puntos.size - 1)
            val y = size.height -
                ((puntos[indice].segundos - min) / rango).toFloat() *
                size.height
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
