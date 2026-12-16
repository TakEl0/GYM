/**
 * @file PantallaCopiaSeguridadGYM.kt
 * @brief Pantalla de copia de seguridad local completa.
 *
 * Exportar guarda un único archivo JSON con todos los datos de la app
 * donde el usuario elija (selector del sistema) o lo comparte con otra
 * app. Importar lee un archivo, lo valida, enseña lo que contiene y solo
 * reemplaza los datos tras confirmación explícita. Sin cuenta, sin
 * servidor y sin coste: el archivo es del usuario y no se sube a ningún
 * sitio.
 *
 * Las fotos de evolución van solo como metadatos (fecha, vista y nombre
 * de archivo), sin la imagen: se guardan a máxima resolución y meterlas
 * en el JSON haría la copia enorme. La pantalla lo avisa en claro.
 */
package com.gym.app.presentation.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.ResumenCopiaSeguridad
import com.gym.app.presentation.viewmodel.CopiaSeguridadViewModel
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tamaño máximo aceptado al leer una copia (protege la memoria). */
private const val TAMANO_MAXIMO_COPIA_BYTES: Long = 64L * 1024L * 1024L

/**
 * @brief Pantalla de copia de seguridad local.
 * @param contenedor Contenedor de dependencias.
 * @param alVolver Acción para volver atrás.
 */
@Composable
fun PantallaCopiaSeguridadGYM(
    contenedor: ContenedorDependencias,
    alVolver: () -> Unit = {}
) {
    val viewModel: CopiaSeguridadViewModel =
        viewModel { CopiaSeguridadViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    // Texto y resumen de la copia ya creada, a la espera de que el
    // selector del sistema diga dónde guardarla.
    var textoParaGuardar by remember { mutableStateOf<String?>(null) }
    var resumenParaGuardar by remember {
        mutableStateOf<ResumenCopiaSeguridad?>(null)
    }
    var mostrarConfirmacion by remember { mutableStateOf(false) }

    val lanzadorGuardar = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val texto = textoParaGuardar
        val resumen = resumenParaGuardar
        textoParaGuardar = null
        resumenParaGuardar = null
        if (uri == null || texto == null || resumen == null) {
            // El usuario canceló el selector: no pasa nada.
            return@rememberLauncherForActivityResult
        }
        alcance.launch {
            val guardado = withContext(Dispatchers.IO) {
                runCatching {
                    contexto.contentResolver.openOutputStream(uri, "wt")
                        ?.use { salida -> salida.write(texto.toByteArray(Charsets.UTF_8)) }
                        ?: error("No se pudo abrir el archivo elegido.")
                }.isSuccess
            }
            if (guardado) {
                viewModel.copiaGuardada(resumen)
            } else {
                viewModel.falloAlGuardar(
                    "No se pudo guardar el archivo en el sitio elegido. " +
                        "Prueba con otra carpeta o compártelo."
                )
            }
        }
    }

    val lanzadorImportar = rememberLauncherForActivityResult(
        // Cualquier tipo: algunos gestores de archivos no reconocen .json.
        // La validación del contenido es la que decide si es una copia.
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        alcance.launch {
            val texto = withContext(Dispatchers.IO) {
                runCatching { leerTextoLimitado(contexto, uri) }.getOrNull()
            }
            if (texto == null) {
                viewModel.falloAlGuardar(
                    "No se pudo leer ese archivo (o es demasiado grande " +
                        "para ser una copia de GYM). No se ha tocado " +
                        "ningún dato."
                )
            } else {
                viewModel.analizarImportacion(texto)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Backup,
                contentDescription = "Copia de seguridad",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = "Copia de seguridad",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Todos tus datos de GYM en un único archivo tuyo: " +
                "perfil, rutinas, sesiones y series, comidas y planes, " +
                "agua, peso y medidas, gimnasio y máquinas, lista de la " +
                "compra y análisis de técnica. Sin cuenta y sin " +
                "servidor: el archivo no se sube a ningún sitio, lo " +
                "guardas tú donde quieras.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        TarjetaAvisoFotos()
        Spacer(modifier = Modifier.height(16.dp))

        if (estado.trabajando) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Trabajando en tu copia…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        estado.mensaje?.let { mensaje ->
            TarjetaAviso(
                icono = Icons.Filled.CheckCircle,
                texto = mensaje,
                esError = false
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        estado.error?.let { error ->
            TarjetaAviso(
                icono = Icons.Filled.ErrorOutline,
                texto = error,
                esError = true
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = "Crear copia",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Se crea un archivo JSON con la fecha de hoy. Guárdalo " +
                "en tu móvil, en tu nube o mándatelo: si cambias de " +
                "móvil o reinstalas, con ese archivo recuperas todo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                viewModel.exportar { texto, resumen ->
                    textoParaGuardar = texto
                    resumenParaGuardar = resumen
                    lanzadorGuardar.launch(nombreArchivoCopia())
                }
            },
            enabled = !estado.trabajando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Guardar copia en un archivo")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                viewModel.exportar { texto, resumen ->
                    alcance.launch {
                        val compartido = withContext(Dispatchers.IO) {
                            runCatching {
                                compartirCopia(contexto, texto)
                            }.isSuccess
                        }
                        if (compartido) {
                            viewModel.copiaGuardada(resumen)
                        } else {
                            viewModel.falloAlGuardar(
                                "No se pudo preparar la copia para " +
                                    "compartir. Prueba a guardarla en un " +
                                    "archivo."
                            )
                        }
                    }
                }
            },
            enabled = !estado.trabajando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Compartir copia")
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Restaurar una copia",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Elige un archivo de copia creado por GYM. Primero se " +
                "comprueba que es válido y se te enseña lo que contiene; " +
                "no se toca nada hasta que confirmes.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = { lanzadorImportar.launch(arrayOf("*/*")) },
            enabled = !estado.trabajando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Elegir archivo de copia")
        }

        estado.resumenPendiente?.let { resumen ->
            Spacer(modifier = Modifier.height(16.dp))
            TarjetaResumenCopia(resumen = resumen)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { mostrarConfirmacion = true },
                enabled = !estado.trabajando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Restaurar esta copia")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { viewModel.cancelarImportacion() },
                enabled = !estado.trabajando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancelar, no tocar nada")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(onClick = alVolver) {
            Text("Volver")
        }
    }

    val resumenPendiente = estado.resumenPendiente
    if (mostrarConfirmacion && resumenPendiente != null) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacion = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("¿Reemplazar tus datos actuales?") },
            text = {
                Text(
                    "Se borrarán los datos que tienes ahora en la app y " +
                        "se pondrán los de la copia del " +
                        formatearFecha(resumenPendiente.fechaExportacionEpochMs) +
                        " (${resumenPendiente.totalRegistros} registros). " +
                        "Lo que hayas registrado después de esa copia se " +
                        "perderá. Si dudas, crea antes una copia de lo " +
                        "que tienes ahora."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarConfirmacion = false
                        viewModel.confirmarRestauracion()
                    }
                ) {
                    Text("Sí, reemplazar mis datos")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacion = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/** Aviso honesto sobre las fotos: solo metadatos, sin la imagen. */
@Composable
private fun TarjetaAvisoFotos() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Ojo con las fotos de evolución",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "De las fotos solo se guarda el registro (fecha y " +
                    "vista), no la imagen: se guardan a máxima " +
                    "resolución y meterlas en el archivo haría la copia " +
                    "enorme. Si restauras en este mismo móvil, las fotos " +
                    "se siguen viendo; en un móvil nuevo se restaura " +
                    "todo lo demás y las fotos quedan sin imagen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Tarjeta de mensaje de éxito o error.
 * @param icono Icono del aviso.
 * @param texto Mensaje en lenguaje llano.
 * @param esError True si es un error (color de error).
 */
@Composable
private fun TarjetaAviso(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    texto: String,
    esError: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (esError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = if (esError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyMedium,
                color = if (esError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
    }
}

/**
 * Resumen de la copia leída: fecha, total y conteos por tipo de dato.
 * @param resumen Resumen ya validado de la copia pendiente.
 */
@Composable
private fun TarjetaResumenCopia(resumen: ResumenCopiaSeguridad) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Copia del " +
                    formatearFecha(resumen.fechaExportacionEpochMs),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${resumen.totalRegistros} registros en total. " +
                    "Esto es lo que contiene:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            val conDatos = resumen.conteos.filter { it.cantidad > 0 }
            if (conDatos.isEmpty()) {
                Text(
                    text = "La copia está vacía: no contiene ningún " +
                        "registro. Restaurarla dejaría la app sin datos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                conDatos.forEach { conteo ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = conteo.etiqueta,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = conteo.cantidad.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            if (resumen.fotosSoloMetadatos > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Recuerda: de las ${resumen.fotosSoloMetadatos} " +
                        "fotos de evolución solo va el registro, sin la " +
                        "imagen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Nombre del archivo de copia con fecha y hora, p. ej. gym-copia-2026-12-16-1703.json. */
private fun nombreArchivoCopia(): String {
    val formato = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")
    return "gym-copia-${LocalDateTime.now().format(formato)}.json"
}

/** Fecha legible en castellano a partir de epoch millis. */
private fun formatearFecha(epochMs: Long): String {
    val formato = DateTimeFormatter.ofPattern(
        "d 'de' MMMM 'de' yyyy, HH:mm",
        Locale("es", "ES")
    )
    return Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(formato)
}

/**
 * Lee el texto de un archivo elegido, con límite de tamaño.
 * @return Texto del archivo, o null si no se pudo leer o supera el límite.
 */
private fun leerTextoLimitado(contexto: Context, uri: Uri): String? {
    val entrada = contexto.contentResolver.openInputStream(uri) ?: return null
    entrada.use { flujo ->
        val buffer = ByteArray(64 * 1024)
        val salida = java.io.ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val leidos = flujo.read(buffer)
            if (leidos < 0) break
            total += leidos
            if (total > TAMANO_MAXIMO_COPIA_BYTES) return null
            salida.write(buffer, 0, leidos)
        }
        return salida.toString(Charsets.UTF_8.name())
    }
}

/**
 * Escribe la copia en caché privada y abre el selector de compartir.
 * @param contexto Contexto de la pantalla.
 * @param textoJson Contenido JSON de la copia.
 */
private fun compartirCopia(contexto: Context, textoJson: String) {
    val carpeta = File(contexto.cacheDir, "copias").apply { mkdirs() }
    val archivo = File(carpeta, nombreArchivoCopia())
    archivo.writeText(textoJson, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(
        contexto,
        "${contexto.packageName}.fileprovider",
        archivo
    )
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Copia de seguridad de GYM")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    contexto.startActivity(
        Intent.createChooser(envio, "Compartir copia de seguridad")
    )
}
