/**
 * @file PantallaSesionesGYM.kt
 * @brief Pantalla de Sesiones (historial semanal) de la aplicación GYM en Jetpack Compose.
 * Muestra el historial de sesiones de entrenamiento de la semana actual con un
 * contador semanal y permite registrar una sesión manual mediante un diálogo.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.DURACION_MAXIMA_SESION_MANUAL_MINUTOS
import com.gym.app.domain.model.SERIES_MAXIMAS_SESION_MANUAL
import com.gym.app.domain.model.SesionEntrenamiento
import com.gym.app.domain.model.etiquetaFechaSesionManual
import com.gym.app.domain.model.moverFechaSesionManual
import com.gym.app.domain.usecase.entrenamiento.DetalleSesion
import com.gym.app.presentation.viewmodel.SesionesViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * @brief Pantalla de Sesiones (historial semanal) de la aplicación GYM.
 *
 * Crea el [SesionesViewModel] a partir del [ContenedorDependencias] y muestra el
 * historial de sesiones de entrenamiento de la semana actual (fecha, rutina,
 * series, duración y estado completo/incompleto) junto con un contador semanal.
 * El botón flotante abre el diálogo de registro manual de una sesión.
 *
 * @param contenedor Contenedor de dependencias de la aplicación.
 * @param fechaInicial Día preseleccionado al llegar desde la Agenda para
 * registrar un entreno olvidado (abre el diálogo directamente), o null.
 * @param nombreInicial Nombre preseleccionado de la rutina, o vacío.
 */
@Composable
fun PantallaSesionesGYM(
    contenedor: ContenedorDependencias,
    fechaInicial: LocalDate? = null,
    nombreInicial: String = ""
) {
    val viewModel: SesionesViewModel = viewModel { SesionesViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    var mostrarDialogoRegistro by remember { mutableStateOf(fechaInicial != null) }
    var sesionAEliminar by remember { mutableStateOf<SesionEntrenamiento?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (!estado.registrando) mostrarDialogoRegistro = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                if (estado.registrando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(Icons.Filled.Add, contentDescription = "Registrar sesión")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(modifier = Modifier.height(8.dp))
                CabeceraSesiones()
                Spacer(modifier = Modifier.height(16.dp))
                ContadorSemanal(
                    totalSesiones = estado.sesiones.size,
                    completadas = estado.sesionesCompletadas,
                    inicioSemana = estado.inicioSemana,
                    finSemana = estado.finSemana,
                    esSemanaActual = estado.esSemanaActual,
                    alSemanaAnterior = viewModel::irSemanaAnterior,
                    alSemanaSiguiente = viewModel::irSemanaSiguiente,
                    alSemanaActual = viewModel::irSemanaActual
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Avisos siempre visibles: antes el error iba tras la lista a
            // pantalla completa y quedaba fuera de la vista.
            estado.mensajeGuardado?.takeIf { it.isNotBlank() }?.let { mensaje ->
                AvisoPremium(
                    texto = mensaje,
                    tipo = TipoAvisoPremium.EXITO,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = viewModel::limpiarError) { Text("Entendido") }
                }
            }
            estado.error?.takeIf { it.isNotBlank() }?.let { error ->
                AvisoPremium(
                    texto = error,
                    tipo = TipoAvisoPremium.ERROR,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = viewModel::limpiarError) { Text("Entendido") }
                }
            }

            if (estado.cargando && estado.sesiones.isEmpty()) {
                TarjetaPremium(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = "Cargando tus sesiones de la semana…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (estado.sesiones.isEmpty()) {
                EstadoVacioSesiones(
                    esSemanaActual = estado.esSemanaActual,
                    alRegistrar = { mostrarDialogoRegistro = true }
                )
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    ListaSesiones(
                        sesiones = estado.sesiones,
                        sesionExpandidaId = estado.sesionExpandidaId,
                        cargandoDetalle = estado.cargandoDetalle,
                        detalle = estado.detalle,
                        errorDetalle = estado.errorDetalle,
                        eliminandoId = estado.eliminandoId,
                        alAlternarDetalle = viewModel::alternarDetalle,
                        alEliminar = { sesionAEliminar = it }
                    )
                }
            }
        }
    }

    sesionAEliminar?.let { sesion ->
        AlertDialog(
            onDismissRequest = { sesionAEliminar = null },
            shape = RoundedCornerShape(RadioTarjetaPremium),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Eliminar esta sesión",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Se borrará «${sesion.nombreRutina}» del historial " +
                        "junto con sus series. Dejará de contar para récords y " +
                        "evolución. No se puede deshacer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarSesion(sesion)
                        sesionAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { sesionAEliminar = null }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.secondary)
                }
            }
        )
    }

    if (mostrarDialogoRegistro) {
        DialogoRegistrarSesion(
            fechaInicial = fechaInicial
                ?: if (estado.esSemanaActual) LocalDate.now() else estado.finSemana,
            nombreInicial = nombreInicial,
            onConfirmar = { nombre, series, duracion, completo, fecha ->
                viewModel.registrarSesion(nombre, series, duracion, completo, fecha)
                mostrarDialogoRegistro = false
            },
            onCancelar = { mostrarDialogoRegistro = false }
        )
    }
}

/**
 * @brief Cabecera de la pantalla de Sesiones.
 */
@Composable
private fun CabeceraSesiones() {
    EncabezadoPantallaPremium(
        titulo = "Sesiones",
        subtitulo = "Tu historial de entrenos, semana a semana"
    )
}

/**
 * @brief Contador semanal de sesiones con las fechas de la semana observada.
 * @param totalSesiones Sesiones registradas en la semana.
 * @param completadas Sesiones completadas en la semana.
 * @param inicioSemana Fecha de inicio (lunes) de la semana.
 * @param finSemana Fecha de fin (domingo) de la semana.
 */
@Composable
private fun ContadorSemanal(
    totalSesiones: Int,
    completadas: Int,
    inicioSemana: java.time.LocalDate,
    finSemana: java.time.LocalDate,
    esSemanaActual: Boolean,
    alSemanaAnterior: () -> Unit,
    alSemanaSiguiente: () -> Unit,
    alSemanaActual: () -> Unit
) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = (if (esSemanaActual) "Semana actual · " else "Semana del ") +
                        "${formatearFechaCorta(inicioSemana)} al " +
                        formatearFechaCorta(finSemana),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (totalSesiones == 0) {
                        if (esSemanaActual) "Sin sesiones esta semana" else "Sin sesiones esa semana"
                    } else {
                        "$totalSesiones sesiones · $completadas completadas"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            AnilloProgresoPremium(
                progreso = if (totalSesiones == 0) {
                    0f
                } else {
                    completadas.toFloat() / totalSesiones.toFloat()
                },
                modifier = Modifier.size(64.dp),
                grosor = 7.dp,
                color = MaterialTheme.colorScheme.tertiary
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = completadas.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "hechas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Objetivos táctiles grandes (48 dp): en el gimnasio, con las
            // manos sudadas, un botón pequeño es un botón que falla.
            IconButton(
                onClick = alSemanaAnterior,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Semana anterior" }
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (esSemanaActual) {
                Text(
                    text = "Esta semana",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                TextButton(onClick = alSemanaActual) {
                    Text("Volver a esta semana", fontWeight = FontWeight.SemiBold)
                }
            }
            IconButton(
                onClick = alSemanaSiguiente,
                enabled = !esSemanaActual,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Semana siguiente" }
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (esSemanaActual) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        }
    }
}

/**
 * @brief Estado vacío mostrado cuando no hay sesiones en la semana observada.
 * Registrar también en una semana pasada: el diálogo abre en el domingo
 * de esa semana y el entreno olvidado cae en su día, no en hoy.
 */
@Composable
private fun EstadoVacioSesiones(
    esSemanaActual: Boolean,
    alRegistrar: () -> Unit
) {
    EstadoVacioGYM(
        icono = Icons.Filled.FitnessCenter,
        titulo = if (esSemanaActual) {
            "No hay sesiones esta semana"
        } else {
            "No hay sesiones esa semana"
        },
        mensaje = if (esSemanaActual) {
            "Cuando termines un entreno aparecerá aquí, y tocándolo verás " +
                "sus series ejercicio a ejercicio. También puedes registrar " +
                "una sesión a mano con el botón +, hoy o en un día pasado."
        } else {
            "Esa semana no quedó ningún entreno registrado. Si entrenaste " +
                "y se te olvidó anotarlo, regístralo en su día sin falsear hoy."
        },
        textoAccion = if (esSemanaActual) {
            "Registrar sesión"
        } else {
            "Registrar entreno de esa semana"
        },
        alPulsarAccion = alRegistrar,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

/**
 * @brief Lista de sesiones de la semana observada, de la más reciente a la
 * más antigua, con el detalle desplegable de la sesión tocada.
 */
@Composable
private fun ListaSesiones(
    sesiones: List<SesionEntrenamiento>,
    sesionExpandidaId: String?,
    cargandoDetalle: Boolean,
    detalle: DetalleSesion?,
    errorDetalle: String?,
    eliminandoId: String?,
    alAlternarDetalle: (String) -> Unit,
    alEliminar: (SesionEntrenamiento) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        items(sesiones, key = { it.id }) { sesion ->
            FilaSesion(
                sesion = sesion,
                expandida = sesionExpandidaId == sesion.id,
                cargandoDetalle = cargandoDetalle && sesionExpandidaId == sesion.id,
                detalle = if (sesionExpandidaId == sesion.id) detalle else null,
                errorDetalle = if (sesionExpandidaId == sesion.id) errorDetalle else null,
                eliminando = eliminandoId == sesion.id,
                alAlternarDetalle = { alAlternarDetalle(sesion.id) },
                alEliminar = { alEliminar(sesion) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * @brief Fila de una sesión del historial, tocable para ver su detalle.
 *
 * Al desplegarse enseña las series reales agrupadas por ejercicio (peso,
 * repeticiones, calentamiento, RPE y mejor serie), el volumen total y la
 * acción de eliminar la sesión. Si la sesión se registró a mano y no tiene
 * series, se explica en vez de enseñar un hueco vacío.
 *
 * @param sesion Sesión a representar.
 * @param expandida True si su detalle está desplegado.
 * @param cargandoDetalle True mientras se leen sus series.
 * @param detalle Detalle cargado, o null si aún no llegó.
 * @param errorDetalle Error de lectura del detalle, si lo hubo.
 * @param eliminando True mientras esta sesión se está eliminando.
 * @param alAlternarDetalle Acción al tocar la fila.
 * @param alEliminar Acción de eliminar (pide confirmación fuera).
 */
@Composable
private fun FilaSesion(
    sesion: SesionEntrenamiento,
    expandida: Boolean,
    cargandoDetalle: Boolean,
    detalle: DetalleSesion?,
    errorDetalle: String?,
    eliminando: Boolean,
    alAlternarDetalle: () -> Unit,
    alEliminar: () -> Unit
) {
    TarjetaPremium(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .semantics {
                contentDescription = if (expandida) {
                    "Ocultar detalle de ${sesion.nombreRutina}"
                } else {
                    "Ver series de ${sesion.nombreRutina}"
                }
            },
        onClick = alAlternarDetalle
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (sesion.completo) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.FitnessCenter
                        },
                        contentDescription = null,
                        tint = if (sesion.completo) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sesion.nombreRutina,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatearFechaSesion(sesion.fecha),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "${sesion.serieRealizadas} series",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "${sesion.duracionMinutos} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ChipPremium(
                    texto = if (sesion.completo) "Completa" else "Incompleta",
                    colorFondo = if (sesion.completo) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    colorTexto = if (sesion.completo) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    icono = if (sesion.completo) Icons.Filled.CheckCircle else null
                )
                Spacer(modifier = Modifier.size(4.dp))
                Icon(
                    imageVector = if (expandida) {
                        Icons.Filled.ExpandLess
                    } else {
                        Icons.Filled.ExpandMore
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
            }

            if (expandida) {
                Spacer(modifier = Modifier.height(12.dp))
                when {
                    cargandoDetalle -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = "Cargando las series…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    errorDetalle != null -> Text(
                        text = errorDetalle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )

                    detalle == null || detalle.sinSeries -> Text(
                        text = "Esta sesión no tiene series guardadas " +
                            "(se registró a mano). El resumen de arriba es " +
                            "todo lo que quedó anotado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    else -> DetalleSesionHistorial(detalle)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (eliminando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.error,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Eliminando…",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        TextButton(onClick = alEliminar) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "Eliminar sesión",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * @brief Detalle desplegado de una sesión: totales y series por ejercicio.
 * @param detalle Detalle calculado de la sesión.
 */
@Composable
private fun DetalleSesionHistorial(detalle: DetalleSesion) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val totales = buildString {
            append("Volumen ${formatearKgHistorial(detalle.volumenTotalKg)} kg")
            append(" · ${detalle.repeticionesTotales} reps")
            if (detalle.seriesCalentamiento > 0) {
                append(" · ${detalle.seriesCalentamiento} de calentamiento")
            }
            detalle.rpeMedio?.let { append(" · RPE medio ${formatearKgHistorial(it)}") }
        }
        Text(
            text = totales,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        detalle.ejercicios.forEach { ejercicio ->
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ejercicio.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${formatearKgHistorial(ejercicio.volumenKg)} kg",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ejercicio.series.forEach { serie ->
                FilaSerieHistorial(
                    serie = serie,
                    esMejor = serie.id == ejercicio.mejorSerieId
                )
            }
        }
    }
}

/**
 * @brief Una serie dentro del detalle: número, peso × reps y marcas.
 * @param serie Serie realizada.
 * @param esMejor True si es la mejor serie efectiva del ejercicio.
 */
@Composable
private fun FilaSerieHistorial(serie: SerieRealizada, esMejor: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (serie.esCalentamiento) "Cal." else "${serie.numeroSerie}ª",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(width = 44.dp, height = 20.dp)
        )
        Text(
            text = "${formatearKgHistorial(serie.pesoKg)} kg × ${serie.repeticiones}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (serie.esCalentamiento) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            fontWeight = if (esMejor) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        serie.rpe?.let { rpe ->
            Text(
                text = "RPE ${formatearKgHistorial(rpe)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.size(8.dp))
        }
        if (esMejor) {
            ChipPremium(
                texto = "Mejor",
                colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                colorTexto = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

/**
 * @brief Formatea kilos/RPE con coma decimal y sin ceros innecesarios.
 * @param valor Valor a formatear (p. ej. 62.5 → "62,5", 60.0 → "60").
 * @return Texto listo para enseñar.
 */
private fun formatearKgHistorial(valor: Double): String {
    val redondeado = kotlin.math.round(valor * 10) / 10
    return if (redondeado == kotlin.math.floor(redondeado)) {
        redondeado.toLong().toString()
    } else {
        redondeado.toString().replace('.', ',')
    }
}

/**
 * @brief Diálogo de registro manual de una sesión, con fecha de verdad.
 *
 * El día se elige con botones grandes de día y semana y nunca pasa de
 * hoy: un entreno olvidado se anota en su día, no falseando hoy. Series
 * y duración imposibles se explican en el campo y apagan Guardar, en vez
 * de guardarse como un cero de más.
 *
 * @param fechaInicial Día preseleccionado (hoy, el domingo de la semana
 * mirada o el día traído desde la Agenda).
 * @param nombreInicial Nombre preseleccionado de la rutina.
 * @param onConfirmar Acción de confirmación con los datos y la fecha.
 * @param onCancelar Acción de cancelación del diálogo.
 */
@Composable
private fun DialogoRegistrarSesion(
    fechaInicial: LocalDate,
    nombreInicial: String,
    onConfirmar: (
        nombre: String,
        series: Int,
        duracion: Int,
        completo: Boolean,
        fecha: LocalDate
    ) -> Unit,
    onCancelar: () -> Unit
) {
    val hoy = LocalDate.now()
    var nombre by remember { mutableStateOf(nombreInicial) }
    var series by remember { mutableStateOf("") }
    var duracion by remember { mutableStateOf("") }
    var completo by remember { mutableStateOf(true) }
    var fecha by remember {
        mutableStateOf(if (fechaInicial.isAfter(hoy)) hoy else fechaInicial)
    }
    val seriesNumero = series.toIntOrNull() ?: 0
    val duracionNumero = duracion.toIntOrNull() ?: 0
    val seriesInvalidas = seriesNumero > SERIES_MAXIMAS_SESION_MANUAL
    val duracionInvalida = duracionNumero > DURACION_MAXIMA_SESION_MANUAL_MINUTOS
    val puedeGuardar = nombre.isNotBlank() && !seriesInvalidas && !duracionInvalida

    AlertDialog(
        onDismissRequest = onCancelar,
        shape = RoundedCornerShape(RadioTarjetaPremium),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Registrar sesión",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                Text(
                    text = "Día del entreno",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = etiquetaFechaSesionManual(fecha, hoy),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (fecha == hoy) {
                        "Caerá hoy, con la hora de ahora."
                    } else {
                        "Caerá en ese día y en su semana, sin falsear hoy."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { fecha = moverFechaSesionManual(fecha, -7, hoy) },
                        modifier = Modifier.height(48.dp)
                    ) { Text("−7 días") }
                    TextButton(
                        onClick = { fecha = moverFechaSesionManual(fecha, -1, hoy) },
                        modifier = Modifier.height(48.dp)
                    ) { Text("−1 día") }
                    TextButton(
                        onClick = { fecha = moverFechaSesionManual(fecha, 1, hoy) },
                        enabled = fecha.isBefore(hoy),
                        modifier = Modifier.height(48.dp)
                    ) { Text("+1 día") }
                    TextButton(
                        onClick = { fecha = moverFechaSesionManual(fecha, 7, hoy) },
                        enabled = fecha.isBefore(hoy),
                        modifier = Modifier.height(48.dp)
                    ) { Text("+7 días") }
                }
                if (fecha.isBefore(hoy)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { fecha = hoy }) { Text("Hoy") }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre de la rutina") },
                    placeholder = { Text("Ej.: Pierna completa") },
                    supportingText = {
                        if (nombre.isBlank()) {
                            Text("Escribe el nombre para poder guardar la sesión.")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = series,
                    onValueChange = {
                        series = it.filter { caracter -> caracter.isDigit() }.take(4)
                    },
                    label = { Text("Series realizadas") },
                    isError = seriesInvalidas,
                    supportingText = {
                        when {
                            seriesInvalidas -> Text(
                                "Máximo $SERIES_MAXIMAS_SESION_MANUAL series. " +
                                    "Revisa si se te ha colado un cero de más."
                            )
                            series.isBlank() ->
                                Text("Si lo dejas vacío se guarda como 0 series.")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = duracion,
                    onValueChange = {
                        duracion = it.filter { caracter -> caracter.isDigit() }.take(4)
                    },
                    label = { Text("Duración (minutos)") },
                    isError = duracionInvalida,
                    supportingText = {
                        when {
                            duracionInvalida -> Text(
                                "Máximo $DURACION_MAXIMA_SESION_MANUAL_MINUTOS " +
                                    "minutos (12 horas)."
                            )
                            duracion.isBlank() ->
                                Text("Si lo dejas vacío se guarda como 0 minutos.")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = completo,
                        onCheckedChange = { completo = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.tertiary,
                            uncheckedColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                    Text(
                        text = "Sesión completada",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmar(nombre, seriesNumero, duracionNumero, completo, fecha)
                },
                enabled = puedeGuardar,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Guardar", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar", color = MaterialTheme.colorScheme.secondary) }
        }
    )
}

/**
 * @brief Formatea la fecha de una sesión (epoch millis) en castellano.
 * @param epochMillis Fecha de la sesión en milisegundos desde la época.
 * @return Fecha formateada (p. ej. "lunes, 16 de agosto").
 */
private fun formatearFechaSesion(epochMillis: Long): String {
    val fecha = Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    val formateador = DateTimeFormatter.ofPattern(
        "EEEE, d 'de' MMMM · HH:mm", Locale("es", "ES")
    )
    val texto = fecha.format(formateador)
    return texto.replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }
}

/**
 * @brief Formatea una fecha en formato corto (p. ej. "16/08").
 * @param fecha Fecha a formatear.
 * @return Fecha en formato "dd/MM".
 */
private fun formatearFechaCorta(fecha: java.time.LocalDate): String {
    val formateador = DateTimeFormatter.ofPattern("dd/MM", Locale("es", "ES"))
    return fecha.format(formateador)
}