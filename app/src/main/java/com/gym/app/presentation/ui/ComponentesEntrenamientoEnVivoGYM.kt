/**
 * @file ComponentesEntrenamientoEnVivoGYM.kt
 * @brief Componentes del entrenamiento en vivo: cabecera, ejercicio, sustitución, descanso y series.
 * Muestra la sesión activa: cabecera con el nombre de la rutina y el cronómetro total,
 * barra de progreso de series, lista de ejercicios con sus máquinas reales y chips de
 * series registradas, barra inferior de descanso con avisos (sonido y vibración) y el
 * diálogo de registro/edición de series. Al finalizar la sesión, el resumen estadístico
 * se muestra dentro de la misma pantalla (sin navegación adicional).
 */
package com.gym.app.presentation.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.CatalogoGuiasMaquinaria
import com.gym.app.domain.model.EjercicioConMaquina
import com.gym.app.domain.model.GuiaMaquina
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.OpcionSustitucion
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.TipoSerie
import com.gym.app.presentation.viewmodel.SesionActivaViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Estado del diálogo de serie: registro de una nueva serie o edición de una existente. */
private sealed interface DialogoSerie {

    /** Registro de una serie para el ejercicio indicado. */
    data class Registrar(val ejercicioId: String) : DialogoSerie

    /** Edición de una serie ya registrada. */
    data class Editar(val serie: SerieRealizada) : DialogoSerie
}

/**
 * @brief Cabecera de la sesión en vivo con el nombre de la rutina, el cronómetro
 * total en `mm:ss`, la barra de progreso de series y el botón de finalizar.
 * @param nombreRutina Nombre de la rutina ejecutada.
 * @param segundos Segundos transcurridos de la sesión.
 * @param seriesCompletadas Series registradas hasta el momento.
 * @param seriesTotales Series totales planificadas.
 * @param alVolver Acción de navegación de retroceso.
 * @param onFinalizar Acción al pulsar el botón de finalizar la sesión.
 */
@Composable
internal fun CabeceraSesionEnVivo(
    nombreRutina: String,
    segundos: Long,
    seriesCompletadas: Int,
    seriesTotales: Int,
    alVolver: () -> Unit,
    onFinalizar: () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = alVolver) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.size(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nombreRutina.ifBlank { "Sesión de entrenamiento" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatearCronometro(segundos),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Button(
                onClick = onFinalizar,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Finalizar", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        val progreso = if (seriesTotales > 0) {
            seriesCompletadas.toFloat() / seriesTotales
        } else {
            0f
        }
        LinearProgressIndicator(
            progress = { progreso },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Series $seriesCompletadas/$seriesTotales",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * @brief Tarjeta de un ejercicio de la sesión en vivo con su máquina real, los chips
 * de series registradas (pulsables para editar) y el botón de registrar una serie.
 * @param ejercicio Ejercicio con su bloque prescrito y la máquina resuelta.
 * @param seriesDelEjercicio Series registradas de este ejercicio en la sesión.
 * @param onRegistrar Acción al pulsar "Registrar serie".
 * @param onEditarSerie Acción al pulsar un chip de serie (edición).
 * @param onMaquinaOcupada Acción al pulsar "Máquina ocupada": pide la
 * sustitución rápida (misma máquina de otra marca o ejercicio similar).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TarjetaEjercicioEnVivo(
    ejercicio: EjercicioConMaquina,
    seriesDelEjercicio: List<SerieRealizada>,
    onRegistrar: () -> Unit,
    onEditarSerie: (SerieRealizada) -> Unit,
    onMaquinaOcupada: () -> Unit,
    onRepetirUltima: () -> Unit = {},
    onVerGuia: () -> Unit = {}
) {
    val seriesPrescritas = ejercicio.bloque.serie
    val efectivas = seriesDelEjercicio.count { !it.esCalentamiento }
    val completado = efectivas >= seriesPrescritas

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ejercicio.ejercicio.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = descripcionMaquina(ejercicio.maquina),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    ejercicio.nombreOriginal?.let { original ->
                        Text(
                            text = "Sustituido desde $original",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                if (completado) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Ejercicio completado",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (seriesDelEjercicio.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    seriesDelEjercicio.forEach { serie ->
                        SuggestionChip(
                            onClick = { onEditarSerie(serie) },
                            label = {
                                val prefijo = if (serie.esCalentamiento) {
                                    "C${serie.numeroSerie}"
                                } else {
                                    "${serie.numeroSerie}"
                                }
                                val rpe = serie.rpe?.let { " · RPE ${formatearKgEnVivo(it)}" } ?: ""
                                Text(
                                    text = "$prefijo · ${formatearKgEnVivo(serie.pesoKg)} kg " +
                                        "× ${serie.repeticiones}$rpe"
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$efectivas/$seriesPrescritas series",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onVerGuia) {
                    Text("Guía", color = MaterialTheme.colorScheme.tertiary)
                }
                if (!completado) {
                    TextButton(onClick = onMaquinaOcupada) {
                        Text("Máquina ocupada", color = MaterialTheme.colorScheme.secondary)
                    }
                }
                if (efectivas > 0) {
                    TextButton(onClick = onRepetirUltima) {
                        Text("Repetir última", color = MaterialTheme.colorScheme.tertiary)
                    }
                }
                Button(
                    onClick = onRegistrar,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Registrar serie", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}


/**
 * @brief Diálogo de sustitución rápida: un toque en una opción y a seguir
 * entrenando, sin perder series ni descanso. Primero la misma máquina de
 * otra marca libre y después ejercicios similares con el mismo músculo.
 * @param opciones Opciones calculadas por el ViewModel.
 * @param consultando Indica si las opciones se están calculando.
 * @param onElegir Acción al elegir una opción.
 * @param onCerrar Acción al cerrar sin sustituir.
 */
@Composable
internal fun DialogoSustitucion(
    opciones: List<OpcionSustitucion>,
    consultando: Boolean,
    onElegir: (OpcionSustitucion) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Máquina ocupada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    consultando -> Text("Buscando alternativas libres...")
                    opciones.isEmpty() -> Text(
                        "No hay alternativas libres en tu gimnasio ahora mismo. " +
                            "Revisa tu gimnasio en la pestaña Gimnasio."
                    )

                    else -> opciones.forEach { opcion ->
                        val titulo = when (opcion) {
                            is OpcionSustitucion.MismaMaquinaOtraMarca ->
                                descripcionMaquina(opcion.maquina)

                            is OpcionSustitucion.EjercicioSimilar -> opcion.ejercicio.nombre
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onElegir(opcion) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = titulo,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = opcion.motivo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Seguir esperando", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

/**
 * @brief Barra inferior fija de descanso con el círculo de cuenta atrás, el nombre del
 * ejercicio actual y los controles Saltar / +15s / −15s / Pausar-Reanudar. Cuando el
 * descanso llega a cero reproduce la vibración y el tono de aviso y muestra el mensaje
 * "¡Siguiente serie!".
 * @param descansoRestante Segundos restantes del descanso.
 * @param descansoTotal Duración configurada del descanso actual.
 * @param descansoActivo Indica si el cronómetro de descanso está corriendo.
 * @param descansoTerminado Indica si el descanso llegó a cero (aviso pendiente).
 * @param nombreEjercicio Nombre del ejercicio sobre el que se descansa.
 * @param onSaltar Acción de saltar el descanso.
 * @param onAjustar Acción de ajustar el descanso en el delta indicado (segundos).
 * @param onPausarReanudar Acción de pausar o reanudar el cronómetro.
 */
@Composable
internal fun BarraDescanso(
    descansoRestante: Int,
    descansoTotal: Int,
    descansoActivo: Boolean,
    descansoTerminado: Boolean,
    nombreEjercicio: String?,
    onSaltar: () -> Unit,
    onAjustar: (Int) -> Unit,
    onPausarReanudar: () -> Unit
) {
    val contexto = LocalContext.current

    // Aviso sonoro + vibración cuando el descanso llega a cero.
    LaunchedEffect(descansoTerminado) {
        if (descansoTerminado) {
            reproducirAviso(contexto)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (descansoTerminado) {
                Text(
                    text = "¡Siguiente serie!",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = {
                            if (descansoTotal > 0) {
                                descansoRestante.toFloat() / descansoTotal
                            } else {
                                0f
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        color = if (descansoTerminado) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 5.dp
                    )
                    Text(
                        text = formatearMinutosSegundos(descansoRestante.toLong()),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column {
                    Text(
                        text = "Descanso",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = nombreEjercicio ?: "Siguiente ejercicio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onSaltar) {
                    Text("Saltar", color = MaterialTheme.colorScheme.secondary)
                }
                TextButton(onClick = { onAjustar(-SEGUNDOS_AJUSTE) }) {
                    Text("−15 s", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { onAjustar(SEGUNDOS_AJUSTE) }) {
                    Text("+15 s", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onPausarReanudar) {
                    Text(
                        text = if (descansoActivo) "Pausar" else "Reanudar",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

/**
 * @brief Diálogo reutilizable de registro o edición de una serie.
 * Muestra campos numéricos de peso (kg) y repeticiones, con un texto auxiliar opcional
 * de carga sugerida, y los botones Guardar / Cancelar.
 * @param titulo Título del diálogo ("Registrar serie" o "Editar serie").
 * @param pesoInicial Valor inicial del campo de peso.
 * @param repeticionesInicial Valor inicial del campo de repeticiones.
 * @param textoAyuda Texto auxiliar opcional (carga sugerida).
 * @param onGuardar Acción de confirmación con el peso y las repeticiones.
 * @param onCancelar Acción de cancelación del diálogo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DialogoSerieEntrenamiento(
    titulo: String,
    pesoInicial: String,
    repeticionesInicial: String,
    textoAyuda: String?,
    tipoInicial: TipoSerie = TipoSerie.EFECTIVA,
    rpeInicial: Double? = null,
    onGuardar: (pesoKg: Double, repeticiones: Int, tipo: TipoSerie, rpe: Double?) -> Unit,
    onCancelar: () -> Unit
) {
    var peso by remember { mutableStateOf(pesoInicial) }
    var repeticiones by remember { mutableStateOf(repeticionesInicial) }
    var tipo by remember { mutableStateOf(tipoInicial) }
    var rpe by remember { mutableStateOf(rpeInicial) }

    val pesoValido = peso.toDoubleOrNull()?.let { it > 0.0 } == true
    val repeticionesValidas = repeticiones.toIntOrNull()?.let { it >= 1 } == true

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            Column {
                OutlinedTextField(
                    value = peso,
                    onValueChange = { peso = it.filter { caracter -> caracter.isDigit() || caracter == '.' } },
                    label = { Text("Peso (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = textoAyuda?.let { ayuda -> { Text(ayuda) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = repeticiones,
                    onValueChange = { repeticiones = it.filter { caracter -> caracter.isDigit() } },
                    label = { Text("Repeticiones") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tipo == TipoSerie.EFECTIVA,
                        onClick = { tipo = TipoSerie.EFECTIVA },
                        label = { Text("Efectiva") }
                    )
                    FilterChip(
                        selected = tipo == TipoSerie.CALENTAMIENTO,
                        onClick = { tipo = TipoSerie.CALENTAMIENTO },
                        label = { Text("Calentamiento") }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "RPE (esfuerzo 1-10, opcional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf<Double?>(null, 6.0, 7.0, 8.0, 9.0, 10.0).forEach { opcion ->
                        FilterChip(
                            selected = rpe == opcion,
                            onClick = { rpe = opcion },
                            label = { Text(opcion?.let { formatearKgEnVivo(it) } ?: "Sin RPE") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGuardar(
                        peso.toDoubleOrNull() ?: 0.0,
                        repeticiones.toIntOrNull() ?: 0,
                        tipo,
                        rpe
                    )
                },
                enabled = pesoValido && repeticionesValidas,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Guardar", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text("Cancelar", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

/**
 * @brief Reproduce la vibración (300 ms) y el tono breve de aviso cuando el descanso
 * termina. Ambas operaciones se ejecutan en bloques try/catch para no romper la
 * sesión si el dispositivo no las soporta.
 * @param contexto Contexto de la aplicación para acceder al Vibrator.
 */
private suspend fun reproducirAviso(contexto: Context) {
    try {
        val vibrator = contexto.getSystemService(Vibrator::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(
                    DURACION_VIBRACION_MS,
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(DURACION_VIBRACION_MS)
        }
    } catch (_: Exception) {
        // Si el dispositivo no ofrece vibración se ignora silenciosamente.
    }

    var tono: ToneGenerator? = null
    try {
        tono = ToneGenerator(AudioManager.STREAM_MUSIC, VOLUMEN_TONO)
        tono.startTone(ToneGenerator.TONE_PROP_BEEP2, DURACION_TONO_MS)
    } catch (_: Exception) {
        // Si el audio no está disponible se ignora silenciosamente.
    }
    delay(DURACION_TONO_MS + 100L)
    tono?.release()
}

/**
 * @brief Describe la máquina real sobre la que se ejecuta un ejercicio.
 * @param maquina Máquina resuelta (puede ser null para peso libre).
 * @return "Marca · Modelo", el nombre de la máquina o "Peso libre".
 */
internal fun descripcionMaquina(maquina: Maquina?): String = when {
    maquina == null -> "Peso libre"
    !maquina.marca.isNullOrBlank() && !maquina.modelo.isNullOrBlank() ->
        "${maquina.marca} · ${maquina.modelo}"
    maquina.nombre.isNotBlank() -> maquina.nombre
    else -> "Peso libre"
}

/**
 * @brief Formatea los segundos como cronómetro `mm:ss` con dos dígitos.
 * @param segundos Total de segundos.
 * @return Cadena formateada (p. ej. "03:45").
 */
internal fun formatearCronometro(segundos: Long): String {
    val minutos = segundos / SEGUNDOS_POR_MINUTO
    val resto = segundos % SEGUNDOS_POR_MINUTO
    return "%02d:%02d".format(minutos, resto)
}

/**
 * @brief Formatea los segundos como tiempo corto `m:ss` para el descanso.
 * @param segundos Total de segundos.
 * @return Cadena formateada (p. ej. "0:47").
 */
internal fun formatearMinutosSegundos(segundos: Long): String {
    val minutos = segundos / SEGUNDOS_POR_MINUTO
    val resto = segundos % SEGUNDOS_POR_MINUTO
    return "%d:%02d".format(minutos, resto)
}

/**
 * @brief Formatea un peso en kilogramos: entero si no tiene decimales, con un
 * decimal en caso contrario (p. ej. "80" o "62.5").
 * @param valor Peso en kilogramos.
 * @return Cadena formateada del peso.
 */
internal fun formatearKgEnVivo(valor: Double): String {
    val redondeado = (valor * 10.0).roundToInt() / 10.0
    return if (redondeado % 1.0 == 0.0) {
        redondeado.roundToInt().toString()
    } else {
        redondeado.toString()
    }
}

/** Segundos que tiene un minuto (para el cronómetro y la duración). */
internal const val SEGUNDOS_POR_MINUTO: Long = 60L

/** Ajuste rápido del descanso en segundos (+15 / −15). */
internal const val SEGUNDOS_AJUSTE: Int = 15

/** Duración de la vibración de aviso en milisegundos. */
internal const val DURACION_VIBRACION_MS: Long = 300L

/** Duración del tono de aviso en milisegundos. */
internal const val DURACION_TONO_MS: Int = 150

/** Volumen del tono de aviso (1-100). */
internal const val VOLUMEN_TONO: Int = 80
