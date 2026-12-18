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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
    onFinalizar: () -> Unit,
    finalizando: Boolean = false
) {
    Column {
        CabeceraMarcaMMG()
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = alVolver) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Entrenamiento en vivo",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Black,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ChipPremium(
                texto = "EN CURSO",
                colorFondo = MaterialTheme.colorScheme.errorContainer,
                colorTexto = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = nombreRutina.ifBlank { "Sesión de entrenamiento" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            ChipPremium(
                texto = formatearCronometro(segundos),
                colorFondo = MaterialTheme.colorScheme.primaryContainer,
                colorTexto = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Button(
                onClick = onFinalizar,
                enabled = !finalizando,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    if (finalizando) "Finalizando…" else "Finalizar",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        val progreso = if (seriesTotales > 0) {
            seriesCompletadas.toFloat() / seriesTotales
        } else {
            0f
        }
        BarraProgresoPremium(
            progreso = progreso,
            color = MaterialTheme.colorScheme.tertiary
        )
        Spacer(modifier = Modifier.height(6.dp))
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
@Composable
internal fun TarjetaEjercicioEnVivo(
    ejercicio: EjercicioConMaquina,
    seriesDelEjercicio: List<SerieRealizada>,
    onRegistrar: () -> Unit,
    onEditarSerie: (SerieRealizada) -> Unit,
    onMaquinaOcupada: () -> Unit,
    onRepetirUltima: () -> Unit = {},
    onVerGuia: () -> Unit = {},
    guardandoSerie: Boolean = false
) {
    val seriesPrescritas = ejercicio.bloque.serie
    val efectivas = seriesDelEjercicio.count { !it.esCalentamiento }
    val completado = efectivas >= seriesPrescritas

    TarjetaPremium(
        modifier = Modifier.fillMaxWidth(),
        relleno = PaddingValues(0.dp)
    ) {
        Column {
            // Héroe del ejercicio: sin foto real de la máquina no se inventa
            // ninguna; degradado de la paleta, grupo muscular y guía encima.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 132.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = RadioTarjetaPremium,
                            topEnd = RadioTarjetaPremium
                        )
                    )
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                        .copy(alpha = 0.18f),
                    modifier = Modifier
                        .size(150.dp)
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChipPremium(
                        texto = ejercicio.ejercicio.grupoMuscularPrincipal
                            .lowercase()
                            .replaceFirstChar { it.uppercase() },
                        colorFondo = MaterialTheme.colorScheme.surface
                            .copy(alpha = 0.85f),
                        colorTexto = MaterialTheme.colorScheme.onSurface
                    )
                    if (completado) {
                        ChipPremium(
                            texto = "Completado",
                            colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                            colorTexto = MaterialTheme.colorScheme.onTertiaryContainer,
                            icono = Icons.Filled.CheckCircle
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                ) {
                    ChipPremium(
                        texto = "Guía",
                        colorFondo = MaterialTheme.colorScheme.surface
                            .copy(alpha = 0.85f),
                        colorTexto = MaterialTheme.colorScheme.onSurface,
                        icono = Icons.Filled.MenuBook,
                        onClick = onVerGuia
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 52.dp,
                            bottom = 12.dp
                        )
                ) {
                    // Dos líneas: «Press inclinado con mancuernas» y nombres
                    // así no deben salir cortados con puntos suspensivos.
                    Text(
                        text = ejercicio.ejercicio.nombre,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = descripcionMaquina(ejercicio.maquina),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                            .copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    ejercicio.nombreOriginal?.let { original ->
                        Text(
                            text = "Sustituido desde $original",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Series",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$efectivas/$seriesPrescritas series",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (seriesDelEjercicio.isEmpty()) {
                    Text(
                        text = buildString {
                            append(
                                "Objetivo: $seriesPrescritas series × " +
                                    "${ejercicio.bloque.repeticiones} repeticiones"
                            )
                            ejercicio.bloque.pesoKg?.let {
                                append(" · ${formatearKgEnVivo(it)} kg")
                            }
                            append(
                                " · descanso ${ejercicio.bloque.descansoSegundos} s"
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Tabla de series como en la maqueta: serie, peso,
                    // repeticiones, RPE y marca de hecha. Tocar edita.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "SERIE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(52.dp)
                        )
                        Text(
                            "PESO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "REPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(52.dp)
                        )
                        Text(
                            "RPE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(44.dp)
                        )
                        Spacer(modifier = Modifier.width(28.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    seriesDelEjercicio.forEach { serie ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (serie.esCalentamiento) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                            .copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                            .copy(alpha = 0.45f)
                                    }
                                )
                                .clickable { onEditarSerie(serie) }
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (serie.esCalentamiento) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    )
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (serie.esCalentamiento) {
                                        "C${serie.numeroSerie}"
                                    } else {
                                        "${serie.numeroSerie}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme
                                        .onSecondaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${formatearKgEnVivo(serie.pesoKg)} kg",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${serie.repeticiones}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(52.dp)
                            )
                            Text(
                                text = serie.rpe?.let { formatearKgEnVivo(it) }
                                    ?: "—",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(44.dp)
                            )
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Serie registrada",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!completado) {
                        Button(
                            onClick = onMaquinaOcupada,
                            enabled = !guardandoSerie,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme
                                    .secondaryContainer,
                                contentColor = MaterialTheme.colorScheme
                                    .onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Máquina ocupada",
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Button(
                        onClick = onRegistrar,
                        enabled = !guardandoSerie,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            if (guardandoSerie) "Guardando…" else "Registrar serie",
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(onClick = onVerGuia) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Guía",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    if (efectivas > 0) {
                        TextButton(
                            onClick = onRepetirUltima,
                            enabled = !guardandoSerie
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Repetir última",
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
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
            // Con muchas alternativas la lista debe poder desplazarse: sin
            // scroll, las últimas opciones quedaban fuera de la pantalla.
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
        shadowElevation = 8.dp,
        modifier = Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (descansoTerminado) {
                Text(
                    text = "¡Siguiente serie!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnilloProgresoPremium(
                    progreso = if (descansoTotal > 0) {
                        descansoRestante.toFloat() / descansoTotal
                    } else {
                        0f
                    },
                    modifier = Modifier.size(104.dp),
                    grosor = 10.dp,
                    color = if (descansoTerminado) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "DESCANSO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatearCronometro(descansoRestante.toLong()),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nombreEjercicio ?: "Siguiente ejercicio",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Terminado el descanso, restar no tiene sentido: el
                        // chip se apaga en vez de parecer que no responde.
                        ChipPremium(
                            texto = "−15 s",
                            colorTexto = if (descansoTerminado) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                                    .copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            onClick = if (descansoTerminado) {
                                null
                            } else {
                                ({ onAjustar(-SEGUNDOS_AJUSTE) })
                            }
                        )
                        ChipPremium(
                            texto = "+15 s",
                            onClick = { onAjustar(SEGUNDOS_AJUSTE) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = onSaltar) {
                        Text(
                            if (descansoTerminado) {
                                "A por la siguiente"
                            } else {
                                "Saltar"
                            },
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                if (descansoTerminado) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            // Terminado el descanso, el botón grande cierra el
                            // aviso; antes era un «Reanudar» que no hacía nada.
                            .clickable(
                                onClick = if (descansoTerminado) {
                                    onSaltar
                                } else {
                                    onPausarReanudar
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                descansoTerminado -> Icons.Filled.CheckCircle
                                descansoActivo -> Icons.Filled.Pause
                                else -> Icons.Filled.PlayArrow
                            },
                            contentDescription = when {
                                descansoTerminado -> "A por la siguiente serie"
                                descansoActivo -> "Pausar"
                                else -> "Reanudar"
                            },
                            tint = if (descansoTerminado) {
                                MaterialTheme.colorScheme.onTertiary
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            descansoTerminado -> "Vale"
                            descansoActivo -> "Pausar"
                            else -> "Reanudar"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onSaltar) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Saltar descanso",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
    guardando: Boolean = false,
    onGuardar: (pesoKg: Double, repeticiones: Int, tipo: TipoSerie, rpe: Double?) -> Unit,
    onCancelar: () -> Unit,
    onEliminar: (() -> Unit)? = null
) {
    var peso by remember { mutableStateOf(pesoInicial) }
    var repeticiones by remember { mutableStateOf(repeticionesInicial) }
    var tipo by remember { mutableStateOf(tipoInicial) }
    var rpe by remember { mutableStateOf(rpeInicial) }
    var confirmarEliminar by remember { mutableStateOf(false) }

    val pesoValor = parsearPesoSerie(peso)
    val pesoValido = pesoValor != null
    val repeticionesValor = repeticiones.toIntOrNull()
    val repeticionesValidas = repeticionesValor?.let { it in 1..999 } == true

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            Column {
                OutlinedTextField(
                    value = peso,
                    // Coma o punto decimal y un solo separador: sin la coma,
                    // «62,5» escrito con el teclado español se guardaba como
                    // 625 kg. Es el fallo más caro de cometer en el gimnasio.
                    onValueChange = { texto ->
                        peso = filtrarTextoPesoSerie(texto)
                    },
                    label = { Text("Peso (kg)") },
                    singleLine = true,
                    isError = peso.isNotBlank() && !pesoValido,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = {
                        Text(
                            when {
                                peso.isNotBlank() && !pesoValido ->
                                    "Escribe un peso mayor que 0, p. ej. 62,5"
                                textoAyuda != null -> textoAyuda
                                else -> "Puedes usar coma decimal: 62,5"
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = repeticiones,
                    onValueChange = {
                        repeticiones = it.filter { caracter -> caracter.isDigit() }
                            .take(3)
                    },
                    label = { Text("Repeticiones") },
                    singleLine = true,
                    isError = repeticiones.isNotBlank() && !repeticionesValidas,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = if (repeticiones.isNotBlank() &&
                        !repeticionesValidas
                    ) {
                        { Text("Escribe al menos 1 repetición") }
                    } else {
                        null
                    },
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
                if (onEliminar != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    if (!confirmarEliminar) {
                        // Una serie registrada por error se podía editar,
                        // pero no borrar desde la app: ahora sí, con
                        // confirmación en el mismo diálogo.
                        TextButton(
                            onClick = { confirmarEliminar = true },
                            enabled = !guardando
                        ) {
                            Text(
                                "Eliminar esta serie",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = "¿Seguro? La serie se borra y las demás " +
                                "se renumeran.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { confirmarEliminar = false },
                                enabled = !guardando
                            ) {
                                Text(
                                    "No, conservarla",
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            TextButton(
                                onClick = onEliminar,
                                enabled = !guardando
                            ) {
                                Text(
                                    if (guardando) "Borrando…" else "Sí, eliminar",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGuardar(
                        pesoValor ?: 0.0,
                        repeticionesValor ?: 0,
                        tipo,
                        rpe
                    )
                },
                enabled = pesoValido && repeticionesValidas && !guardando,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    if (guardando) "Guardando…" else "Guardar",
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !guardando) {
                Text("Cancelar", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

/**
 * @brief Filtra el texto del campo de peso dejando dígitos y un único
 * separador decimal, coma o punto, tal como se escribe en España.
 * @param texto Texto tal como llega del teclado.
 * @return Texto limpio listo para [parsearPesoSerie].
 */
internal fun filtrarTextoPesoSerie(texto: String): String {
    val limpio = StringBuilder()
    var separadorVisto = false
    for (caracter in texto) {
        when {
            caracter.isDigit() -> limpio.append(caracter)
            (caracter == ',' || caracter == '.') && !separadorVisto -> {
                limpio.append(caracter)
                separadorVisto = true
            }
        }
    }
    return limpio.toString()
}

/**
 * @brief Interpreta el peso escrito en el diálogo de serie.
 *
 * Acepta coma o punto decimal («62,5» y «62.5» son lo mismo) y exige un
 * valor mayor que 0 y plausible en un gimnasio (hasta 1.000 kg), para que
 * un dedo de más no guarde 6.250 kg en el historial.
 * @param texto Texto del campo de peso.
 * @return Peso en kilogramos, o null si no es válido.
 */
internal fun parsearPesoSerie(texto: String): Double? =
    texto.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it > 0.0 && it <= 1000.0 }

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
 * decimal y coma en caso contrario (p. ej. "80" o "62,5"), como se escribe
 * en España y como lo acepta de vuelta [parsearPesoSerie].
 * @param valor Peso en kilogramos.
 * @return Cadena formateada del peso.
 */
internal fun formatearKgEnVivo(valor: Double): String {
    val redondeado = (valor * 10.0).roundToInt() / 10.0
    return if (redondeado % 1.0 == 0.0) {
        redondeado.roundToInt().toString()
    } else {
        redondeado.toString().replace('.', ',')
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
