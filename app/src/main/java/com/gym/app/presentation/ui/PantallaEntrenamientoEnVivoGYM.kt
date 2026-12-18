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
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.LocalView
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
    var mostrarConfirmacionSalir by remember { mutableStateOf(false) }
    var guiaVisible by remember { mutableStateOf<GuiaMaquina?>(null) }

    // Salir con series sin finalizar ya no pierde el entreno (queda
    // guardado para continuarlo desde Inicio), pero se pregunta antes
    // para que un toque accidental, también con el gesto atrás, no saque
    // a nadie de la sesión sin darse cuenta.
    val pedirSalir: () -> Unit = {
        if (estado.series.isNotEmpty() && !estado.finalizada) {
            mostrarConfirmacionSalir = true
        } else {
            alVolver()
        }
    }
    BackHandler(enabled = !estado.finalizada) { pedirSalir() }

    // Pantalla encendida mientras se entrena: entre serie y serie no hay
    // que desbloquear el móvil con las manos sudadas para ver el descanso.
    // Al salir de la pantalla se restaura el comportamiento normal.
    val vista = LocalView.current
    DisposableEffect(Unit) {
        vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = false }
    }

    // Inicia la sesión en vivo al entrar en la pantalla.
    LaunchedEffect(rutinaId) { viewModel.iniciarSesion(rutinaId) }

    // Muestra los errores del ViewModel mediante Snackbar, salvo el de
    // carga inicial (sin sesión), que se enseña fijo en pantalla con su
    // botón de reintentar para que no se pierda en un aviso fugaz.
    LaunchedEffect(estado.error) {
        val mensaje = estado.error
        if (mensaje != null && estado.sesionId != null) {
            snackbarHost.showSnackbar(mensaje)
            viewModel.limpiarError()
        }
    }

    // Cuando la sesión finaliza se muestra el resumen dentro de la misma pantalla,
    // evitando pasar objetos complejos por argumentos de navegación.
    if (estado.finalizada) {
        if (estado.resumen == null) {
            // Defensa: finalizar sin resumen no debe dejar la pantalla en
            // blanco; la sesión ya está guardada y se puede volver.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                AvisoPremium(
                    texto = "La sesión quedó guardada, pero no se pudo " +
                        "calcular el resumen.",
                    tipo = TipoAvisoPremium.ERROR
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = alVolver,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Volver a rutinas", fontWeight = FontWeight.Bold)
                }
            }
            return
        }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Preparando tu sesión…",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Resolviendo cada ejercicio a su máquina real " +
                        "de tu gimnasio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (estado.sesionId == null) {
            // La rutina no se pudo cargar: error fijo y reintento, en vez de
            // decir que la rutina no tiene ejercicios cuando no es verdad.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                AvisoPremium(
                    texto = estado.error
                        ?: "No se pudo preparar la sesión de entrenamiento.",
                    tipo = TipoAvisoPremium.ERROR
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        viewModel.limpiarError()
                        viewModel.iniciarSesion(rutinaId)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Reintentar", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = alVolver,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Volver a rutinas",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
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
                    alVolver = pedirSalir,
                    finalizando = estado.finalizando,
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

                if (estado.sesionReanudada) {
                    AvisoPremium(
                        texto = "Entreno recuperado: tus series siguen " +
                            "aquí y el cronómetro continúa donde iba. " +
                            "El rato con la app cerrada no cuenta.",
                        tipo = TipoAvisoPremium.EXITO
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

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
                            },
                            guardandoSerie = estado.guardandoSerie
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
                guardando = estado.guardandoSerie,
                onGuardar = { peso, repeticiones, tipo, rpe ->
                    // El diálogo solo se cierra si la serie se guardó: si
                    // falla, lo escrito no se pierde y el error se ve.
                    viewModel.registrarSerie(
                        dialogo.ejercicioId, peso, repeticiones, tipo, rpe
                    ) { guardada ->
                        if (guardada) dialogoSerie = null
                    }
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
                guardando = estado.guardandoSerie,
                onGuardar = { peso, repeticiones, tipo, rpe ->
                    viewModel.editarSerie(
                        dialogo.serie.id, peso, repeticiones, tipo, rpe,
                        limpiarRpe = rpe == null
                    ) { guardada ->
                        if (guardada) dialogoSerie = null
                    }
                },
                onCancelar = { dialogoSerie = null },
                onEliminar = {
                    viewModel.eliminarSerie(dialogo.serie.id) { eliminada ->
                        if (eliminada) dialogoSerie = null
                    }
                }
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

    // Confirmación al salir con series registradas sin finalizar.
    if (mostrarConfirmacionSalir) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacionSalir = false },
            title = { Text("¿Salir sin finalizar?") },
            text = {
                Text(
                    text = "Llevas ${estado.series.size} serie(s) registrada(s). " +
                        "El entreno queda guardado en el móvil: podrás " +
                        "continuarlo desde Inicio donde lo dejaste, o " +
                        "finalizarlo ahora para guardarlo con su resumen."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarConfirmacionSalir = false
                        alVolver()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text(
                        "Salir y seguir luego",
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacionSalir = false }) {
                    Text(
                        "Seguir entrenando",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        )
    }
}
