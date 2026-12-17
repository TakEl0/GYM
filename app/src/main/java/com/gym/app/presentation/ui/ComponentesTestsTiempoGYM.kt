/**
 * @file ComponentesTestsTiempoGYM.kt
 * @brief Componentes de tests de tiempo con cronómetro integrado.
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


/**
 * Sección de tests de tiempo: cronómetro integrado para aguantes
 * isométricos y paseo del granjero, registro del resultado de hoy e
 * historial por test con mejor marca, último resultado, cambio y
 * gráfica. Todo en local y solo desde lo registrado.
 */
@Composable
internal fun SeccionTestsTiempo(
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
internal fun TarjetaCronometroTestTiempo(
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
internal fun vibrarTestTiempo(contexto: Context, duracionMs: Long) {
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
