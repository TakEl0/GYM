/**
 * @file PantallaEvolucionGYM.kt
 * @brief Evolución con fotos de control y tests de rendimiento.
 *
 * Fotos frente/perfil/espalda desde cámara o galería, guardadas solo en
 * el móvil (nunca se suben sin cuenta y consentimiento), comparador
 * antes/después con fechas, peso y medidas, y rendimiento por ejercicio
 * (1RM real y estimado, repeticiones máximas y gráfica) desde el
 * historial. La app muestra cambios, no dictamina salud.
 */
package com.gym.app.presentation.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.data.repository.RepositorioFotosEvolucionRoom
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.ControlEvolucion
import com.gym.app.domain.model.FotoEvolucion
import com.gym.app.domain.model.RendimientoEjercicio
import com.gym.app.domain.model.RendimientoGrupoMuscular
import com.gym.app.domain.model.VistaFoto
import com.gym.app.domain.usecase.evolucion.ComparacionEstructural
import com.gym.app.domain.model.cambioPesoEntreControles
import com.gym.app.domain.model.diasEntreControles
import com.gym.app.presentation.viewmodel.EvolucionViewModel
import java.io.File
import java.io.FileOutputStream
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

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
