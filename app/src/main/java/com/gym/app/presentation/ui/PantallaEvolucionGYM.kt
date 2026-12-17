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
