/**
 * @file PantallaTecnicaDirectoGYM.kt
 * @brief Técnica por vídeo en directo con CameraX y MediaPipe Pose.
 *
 * Cámara en vivo con el esqueleto dibujado encima, conteo de repeticiones y
 * avisos por repetición en lenguaje llano, con las mismas reglas versionadas
 * que el análisis grabado y para cualquier ejercicio. El vídeo nunca sale
 * del móvil ni se guarda: cada fotograma se analiza en memoria y se descarta;
 * solo se guarda el resumen si el usuario termina y guarda la serie.
 */
package com.gym.app.presentation.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.gym.app.data.tecnica.DetectorPoseDirectoMediaPipe
import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.ResumenTecnicaSerie
import com.gym.app.domain.usecase.tecnica.EstadoDirecto
import com.gym.app.domain.usecase.tecnica.SesionTecnicaDirecto
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * @brief Pantalla de técnica en directo para un ejercicio.
 * @param nombreEjercicio Ejercicio elegido en la pantalla de técnica.
 * @param patron Patrón con cuyas reglas se juzga en directo.
 * @param alTerminarYGuardar Recibe el resumen de la serie para guardarlo.
 * @param alSalir Sale sin guardar nada.
 */
@Composable
fun PantallaTecnicaDirectoGYM(
    nombreEjercicio: String,
    patron: PatronMovimiento,
    alTerminarYGuardar: (ResumenTecnicaSerie) -> Unit,
    alSalir: () -> Unit
) {
    val contexto = LocalContext.current
    var permisoCamara by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permisoDenegado by remember { mutableStateOf(false) }
    val pedirPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permisoCamara = concedido
        permisoDenegado = !concedido
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TituloPantallaPremium(
            titulo = "Técnica en directo",
            subtitulo = "$nombreEjercicio · ${patron.nombreVisible}"
        )
        Text(
            text = "Apoya el móvil de lado, con todo tu cuerpo en cuadro, " +
                "y haz tu serie: la app cuenta las repeticiones y te " +
                "avisa de la técnica al momento.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!permisoCamara) {
            TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Para el directo hace falta la cámara",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "La imagen se analiza en tu móvil, fotograma a " +
                            "fotograma, y se descarta al momento: no se graba, " +
                            "no se guarda y no sale del teléfono. Solo se " +
                            "guarda el resumen de repeticiones y avisos si " +
                            "terminas la serie y lo guardas.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (permisoDenegado) {
                        AvisoPremium(
                            texto = "Sin permiso de cámara no hay directo. " +
                                "Puedes volver a intentarlo con el botón de " +
                                "abajo o usar el análisis de vídeo grabado, " +
                                "que no necesita cámara.",
                            tipo = TipoAvisoPremium.ERROR
                        )
                    }
                    Button(
                        onClick = { pedirPermiso.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Permitir cámara y empezar")
                    }
                }
            }
            OutlinedButton(
                onClick = alSalir,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Volver sin usar la cámara")
            }
        } else {
            // Reintento tras un fallo de cámara/detector: al cambiar la
            // clave se recrea la vista (detector y enlace de cámara
            // nuevos) sin tocar la lógica de CameraX/MediaPipe.
            var intento by remember { mutableStateOf(0) }
            key(intento) {
                VistaCamaraDirecto(
                    nombreEjercicio = nombreEjercicio,
                    patron = patron,
                    alTerminarYGuardar = alTerminarYGuardar,
                    alSalir = alSalir,
                    alReintentar = { intento++ }
                )
            }
        }
    }
}

/** Vista previa con overlay, contador y avisos; dueño de cámara y detector. */
@Composable
private fun ColumnScope.VistaCamaraDirecto(
    nombreEjercicio: String,
    patron: PatronMovimiento,
    alTerminarYGuardar: (ResumenTecnicaSerie) -> Unit,
    alSalir: () -> Unit,
    alReintentar: () -> Unit
) {
    val contexto = LocalContext.current
    val propietarioCicloVida = LocalLifecycleOwner.current
    val sesion = remember(nombreEjercicio, patron) {
        SesionTecnicaDirecto(nombreEjercicio, patron)
    }
    var estado by remember { mutableStateOf(EstadoDirecto()) }
    var fotogramaActual by remember { mutableStateOf<FotogramaPose?>(null) }
    var anchoImagen by remember { mutableStateOf(0) }
    var altoImagen by remember { mutableStateOf(0) }
    var camaraFrontal by remember { mutableStateOf(false) }
    var detector by remember { mutableStateOf<DetectorPoseDirectoMediaPipe?>(null) }
    var errorDetector by remember { mutableStateOf<String?>(null) }
    val inicioSesionMs = remember { System.currentTimeMillis() }

    // El modelo se descarga la primera vez: creación fuera del hilo principal.
    LaunchedEffect(Unit) {
        runCatching {
            withContext(Dispatchers.IO) {
                DetectorPoseDirectoMediaPipe(
                    context = contexto.applicationContext,
                    alDetectar = { fotograma ->
                        val nuevoEstado = synchronized(sesion) {
                            sesion.procesar(fotograma)
                        }
                        fotogramaActual = fotograma
                        estado = nuevoEstado
                    },
                    alFallar = { motivo -> errorDetector = motivo }
                )
            }
        }.onSuccess { creado -> detector = creado }
            .onFailure { error ->
                errorDetector = "No se ha podido preparar el detector: " +
                    (error.message ?: "error desconocido")
            }
    }
    // Se cierra el detector vigente al salir de la pantalla.
    DisposableEffect(detector) {
        val vigente = detector
        onDispose { vigente?.cerrar() }
    }

    val vistaPrevia = remember {
        PreviewView(contexto).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Enlace de cámara: se rehace al cambiar frontal/trasera o al tener detector.
    DisposableEffect(camaraFrontal, detector) {
        val detectorActivo = detector
        if (detectorActivo == null) {
            onDispose { }
        } else {
            val ejecutorAnalisis = Executors.newSingleThreadExecutor()
            var ultimoAnalisisMs = 0L
            val proveedorFuturo = ProcessCameraProvider.getInstance(contexto)
            proveedorFuturo.addListener(
                {
                    val proveedor = proveedorFuturo.get()
                    val previa = Preview.Builder().build().also {
                        it.setSurfaceProvider(vistaPrevia.surfaceProvider)
                    }
                    val analisis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(
                            ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                        )
                        .setOutputImageFormat(
                            ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888
                        )
                        .build()
                        .also { casoUso ->
                            casoUso.setAnalyzer(ejecutorAnalisis) { imagen ->
                                val ahoraMs = System.currentTimeMillis()
                                if (ahoraMs - ultimoAnalisisMs >= INTERVALO_DIRECTO_MS) {
                                    ultimoAnalisisMs = ahoraMs
                                    val bitmap = imagenABitmapVertical(imagen)
                                    if (bitmap != null) {
                                        anchoImagen = bitmap.width
                                        altoImagen = bitmap.height
                                        detectorActivo.detectar(
                                            bitmap = bitmap,
                                            instanteMs = ahoraMs - inicioSesionMs
                                        )
                                    }
                                }
                                imagen.close()
                            }
                        }
                    val selector = if (camaraFrontal) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    runCatching {
                        proveedor.unbindAll()
                        proveedor.bindToLifecycle(
                            propietarioCicloVida, selector, previa, analisis
                        )
                    }.onFailure { error ->
                        errorDetector = "No se ha podido abrir la cámara: " +
                            (error.message ?: "error desconocido")
                    }
                },
                ContextCompat.getMainExecutor(contexto)
            )
            onDispose {
                runCatching {
                    ProcessCameraProvider.getInstance(contexto).get().unbindAll()
                }
                ejecutorAnalisis.shutdown()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(Color.Black, RoundedCornerShape(16.dp))
    ) {
        AndroidView(factory = { vistaPrevia }, modifier = Modifier.fillMaxSize())
        OverlayPoseDirecto(
            fotograma = fotogramaActual,
            anchoImagen = anchoImagen,
            altoImagen = altoImagen,
            espejo = camaraFrontal,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${estado.repeticionesCompletadas}",
                color = Color.White,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (estado.enRepeticion) {
                    "repeticiones · en recorrido"
                } else {
                    "repeticiones"
                },
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (detector == null && errorDetector == null) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = Color.White)
                Text(
                    text = "Preparando el detector en tu móvil…",
                    color = Color.White
                )
            }
        }
    }

    when {
        errorDetector != null -> {
            AvisoPremium(
                texto = errorDetector.orEmpty(),
                tipo = TipoAvisoPremium.ERROR
            )
            OutlinedButton(
                onClick = alReintentar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Reintentar cámara y detector")
            }
            Text(
                text = "Al reintentar se prepara todo de nuevo y la " +
                    "serie empieza de cero.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        !estado.cuerpoVisible && detector != null -> AvisoPremium(
            texto = "No te veo entero: aléjate hasta salir de pies a " +
                "cabeza, de lado y con buena luz.",
            tipo = TipoAvisoPremium.INFO
        )
        estado.ultimaRepeticion == null -> Text(
            text = "Te veo. Empieza tu serie cuando quieras.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        else -> {
            val repeticion = estado.ultimaRepeticion!!
            TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Repetición ${repeticion.numero}",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                repeticion.resultados.forEach { resultado ->
                    val icono = when (resultado.estado) {
                        EstadoReglaTecnica.BIEN -> "✅"
                        EstadoReglaTecnica.A_REVISAR -> "⚠️"
                        EstadoReglaTecnica.SIN_DATOS -> "—"
                    }
                    Text(
                        text = "$icono ${resultado.mensaje}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { camaraFrontal = !camaraFrontal },
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Text(if (camaraFrontal) "Cámara trasera" else "Cámara frontal")
        }
        OutlinedButton(
            onClick = alSalir,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Text("Salir sin guardar")
        }
    }
    Button(
        onClick = { alTerminarYGuardar(sesion.resumenFinal()) },
        enabled = estado.fotogramasFiables > 0,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text("Terminar serie y guardar resumen")
    }
    if (estado.fotogramasFiables == 0) {
        Text(
            text = "El botón de guardar se activa en cuanto la cámara te " +
                "vea entero unos instantes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Convierte un fotograma RGBA de CameraX en bitmap ya girado a vertical.
 * El bitmap vive solo en memoria para el detector; no se guarda.
 */
private fun imagenABitmapVertical(imagen: ImageProxy): Bitmap? {
    val plano = imagen.planes.firstOrNull() ?: return null
    val buffer = plano.buffer
    val pasoPixel = plano.pixelStride
    val pasoFila = plano.rowStride
    val rellenoFila = pasoFila - pasoPixel * imagen.width
    val anchoConRelleno = imagen.width + rellenoFila / pasoPixel
    val bitmap = Bitmap.createBitmap(
        anchoConRelleno, imagen.height, Bitmap.Config.ARGB_8888
    )
    buffer.rewind()
    bitmap.copyPixelsFromBuffer(buffer)
    val recortado = if (anchoConRelleno == imagen.width) {
        bitmap
    } else {
        Bitmap.createBitmap(bitmap, 0, 0, imagen.width, imagen.height)
    }
    val rotacion = imagen.imageInfo.rotationDegrees
    if (rotacion == 0) return recortado
    val matriz = Matrix().apply { postRotate(rotacion.toFloat()) }
    return Bitmap.createBitmap(
        recortado, 0, 0, recortado.width, recortado.height, matriz, true
    )
}

/** Muestreo del directo: ~10 fotogramas por segundo, como el grabado. */
private const val INTERVALO_DIRECTO_MS: Long = 100L
