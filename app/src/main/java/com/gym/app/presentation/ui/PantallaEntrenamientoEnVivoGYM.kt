/**
 * @file PantallaEntrenamientoEnVivoGYM.kt
 * @brief Pantalla de entrenamiento en vivo de la aplicación GYM en Jetpack Compose.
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
 * @brief Pantalla de entrenamiento en vivo.
 *
 * Crea el [SesionActivaViewModel] a partir del [ContenedorDependencias] e inicia la
 * sesión de la rutina indicada. Muestra la cabecera (nombre, cronómetro total y barra
 * de progreso), la lista de ejercicios con sus series registradas, la barra inferior
 * de descanso y los diálogos de registro/edición de series. Cuando la sesión finaliza,
 * muestra el resumen estadístico dentro de la propia pantalla reutilizando
 * [PantallaResumenSesionGYM].
 *
 * @param rutinaId Identificador de la rutina a ejecutar.
 * @param contenedor Contenedor de dependencias de la aplicación.
 * @param alVolver Acción de navegación de retroceso.
 * @param alFinalizar Acción tras finalizar la sesión con su identificador (opcional;
 * el resumen se muestra dentro de la propia pantalla, por lo que por defecto no navega).
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun PantallaEntrenamientoEnVivoGYM(
    rutinaId: String,
    contenedor: ContenedorDependencias,
    alVolver: () -> Unit,
    alFinalizar: (sesionId: String) -> Unit = {}
) {
    val viewModel: SesionActivaViewModel = viewModel { SesionActivaViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }

    var dialogoSerie by remember { mutableStateOf<DialogoSerie?>(null) }
    var mostrarConfirmacionFinalizar by remember { mutableStateOf(false) }
    var guiaVisible by remember { mutableStateOf<GuiaMaquina?>(null) }

    // Inicia la sesión en vivo al entrar en la pantalla.
    LaunchedEffect(rutinaId) { viewModel.iniciarSesion(rutinaId) }

    // Muestra los errores del ViewModel mediante Snackbar.
    LaunchedEffect(estado.error) {
        estado.error?.let { mensaje ->
            snackbarHost.showSnackbar(mensaje)
            viewModel.limpiarError()
        }
    }

    // Cuando la sesión finaliza se muestra el resumen dentro de la misma pantalla,
    // evitando pasar objetos complejos por argumentos de navegación.
    if (estado.finalizada) {
        estado.resumen?.let { resumen ->
            val duracionMinutos = if (estado.segundosTranscurridos > 0) {
                (estado.segundosTranscurridos / SEGUNDOS_POR_MINUTO).coerceAtLeast(1L).toInt()
            } else {
                0
            }
            PantallaResumenSesionGYM(
                resumen = resumen,
                duracionMinutos = duracionMinutos,
                alVolver = alVolver
            )
        }
        return
    }

    // La barra de descanso se muestra mientras hay tiempo de descanso (corriendo o
    // pausado) o cuando el descanso terminó y queda el aviso pendiente.
    val mostrarBarraDescanso = estado.descansoRestante > 0 || estado.descansoTerminado

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
        bottomBar = {
            if (mostrarBarraDescanso) {
                BarraDescanso(
                    descansoRestante = estado.descansoRestante,
                    descansoTotal = estado.descansoTotal,
                    descansoActivo = estado.descansoActivo,
                    descansoTerminado = estado.descansoTerminado,
                    nombreEjercicio = estado.ejercicios
                        .firstOrNull { it.bloque.ejercicioId == estado.ejercicioActualId }
                        ?.ejercicio?.nombre,
                    onSaltar = viewModel::saltarDescanso,
                    onAjustar = viewModel::ajustarDescanso,
                    onPausarReanudar = viewModel::pausarReanudarDescanso
                )
            }
        }
    ) { innerPadding ->
        if (estado.cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                CabeceraSesionEnVivo(
                    nombreRutina = estado.rutina?.nombre.orEmpty(),
                    segundos = estado.segundosTranscurridos,
                    seriesCompletadas = estado.seriesCompletadas,
                    seriesTotales = estado.seriesTotales,
                    alVolver = alVolver,
                    onFinalizar = {
                        val sinCompletar = estado.totalEjercicios - estado.ejerciciosCompletados
                        if (sinCompletar > 0) {
                            mostrarConfirmacionFinalizar = true
                        } else {
                            viewModel.finalizarSesion()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (estado.ejercicios.isEmpty()) {
                    EstadoVacioGYM(
                        icono = Icons.Filled.FitnessCenter,
                        titulo = "Esta rutina no tiene ejercicios",
                        mensaje = "Vuelve atrás y añade ejercicios a la rutina " +
                            "antes de entrenar, o importa una rutina en PDF.",
                        textoAccion = "Volver a rutinas",
                        alPulsarAccion = alVolver
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(estado.ejercicios, key = { it.bloque.ejercicioId }) { ejercicio ->
                        val seriesDelEjercicio = estado.series.filter {
                            it.ejercicioId in ejercicio.idsParaSeries
                        }
                        TarjetaEjercicioEnVivo(
                            ejercicio = ejercicio,
                            seriesDelEjercicio = seriesDelEjercicio,
                            onRegistrar = {
                                dialogoSerie = DialogoSerie.Registrar(ejercicio.bloque.ejercicioId)
                            },
                            onEditarSerie = { serie -> dialogoSerie = DialogoSerie.Editar(serie) },
                            onMaquinaOcupada = {
                                viewModel.pedirSustituciones(ejercicio.bloque.ejercicioId)
                            },
                            onRepetirUltima = {
                                viewModel.repetirUltimaSerie(ejercicio.bloque.ejercicioId)
                            },
                            onVerGuia = {
                                guiaVisible = ejercicio.maquina?.let {
                                    CatalogoGuiasMaquinaria.paraMaquina(it)
                                } ?: CatalogoGuiasMaquinaria.paraNombreEjercicio(
                                    ejercicio.ejercicio.nombre
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    guiaVisible?.let { guia ->
        DialogoGuiaMaquina(guia = guia, onCerrar = { guiaVisible = null })
    }

    // Diálogo de registro o edición de una serie.
    when (val dialogo = dialogoSerie) {
        is DialogoSerie.Registrar -> {
            val ejercicio = estado.ejercicios
                .firstOrNull { it.bloque.ejercicioId == dialogo.ejercicioId }
            val cargaSugerida = viewModel.cargaSugeridaDe(dialogo.ejercicioId)
            DialogoSerieEntrenamiento(
                titulo = "Registrar serie",
                pesoInicial = cargaSugerida?.let(::formatearKgEnVivo) ?: "",
                repeticionesInicial = ejercicio?.bloque?.repeticiones?.toString() ?: "",
                textoAyuda = cargaSugerida?.let { "Sugerido: ${formatearKgEnVivo(it)} kg" },
                onGuardar = { peso, repeticiones, tipo, rpe ->
                    viewModel.registrarSerie(dialogo.ejercicioId, peso, repeticiones, tipo, rpe)
                    dialogoSerie = null
                },
                onCancelar = { dialogoSerie = null }
            )
        }

        is DialogoSerie.Editar -> {
            DialogoSerieEntrenamiento(
                titulo = "Editar serie",
                pesoInicial = formatearKgEnVivo(dialogo.serie.pesoKg),
                repeticionesInicial = dialogo.serie.repeticiones.toString(),
                textoAyuda = null,
                tipoInicial = dialogo.serie.tipo,
                rpeInicial = dialogo.serie.rpe,
                onGuardar = { peso, repeticiones, tipo, rpe ->
                    viewModel.editarSerie(
                        dialogo.serie.id, peso, repeticiones, tipo, rpe,
                        limpiarRpe = rpe == null
                    )
                    dialogoSerie = null
                },
                onCancelar = { dialogoSerie = null }
            )
        }

        null -> Unit
    }

    // Sustitución rápida: máquina ocupada o ausente en el gimnasio.
    if (estado.sustitucionParaEjercicioId != null) {
        DialogoSustitucion(
            opciones = estado.opcionesSustitucion,
            consultando = estado.consultandoSustituciones,
            onElegir = viewModel::aplicarSustitucion,
            onCerrar = viewModel::cerrarSustituciones
        )
    }

    // Confirmación al finalizar la sesión con ejercicios sin completar.
    if (mostrarConfirmacionFinalizar) {
        val sinCompletar = estado.totalEjercicios - estado.ejerciciosCompletados
        AlertDialog(
            onDismissRequest = { mostrarConfirmacionFinalizar = false },
            title = { Text("Finalizar sesión") },
            text = {
                Text(
                    text = "Te quedan $sinCompletar ejercicios sin completar. " +
                        "¿Finalizar de todos modos?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarConfirmacionFinalizar = false
                        viewModel.finalizarSesion()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Finalizar", color = MaterialTheme.colorScheme.onPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacionFinalizar = false }) {
                    Text("Seguir entrenando", color = MaterialTheme.colorScheme.secondary)
                }
            }
        )
    }
}
