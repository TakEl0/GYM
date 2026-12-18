/**
 * @file PantallaComunidadGYM.kt
 * @brief Pantalla de comunidad de MMG Performance en Jetpack Compose.
 *
 * Muestra los próximos eventos grupales y el muro de actividad con el
 * sistema visual premium (marca, tarjetas con borde fino y acentos
 * chocolate/verde militar). La comunidad vive en el servidor: necesita
 * sesión iniciada y conexión, y la propia pantalla lo dice en claro para
 * que un muro vacío o un fallo al publicar nunca parezca un botón muerto.
 * El entreno, el peso y el perfil se guardan en el móvil y no dependen
 * de esta pantalla.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EventoCalendario
import com.gym.app.domain.model.Publicacion
import com.gym.app.presentation.viewmodel.ComunidadViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * @brief Pantalla de comunidad: eventos grupales y muro de actividad.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
fun PantallaComunidadGYM(contenedor: ContenedorDependencias) {
    val context = LocalContext.current
    val viewModel: ComunidadViewModel = viewModel {
        ComunidadViewModel(context, contenedor)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    var textoPublicacion by remember { mutableStateOf("") }
    var urlImagen by remember { mutableStateOf("") }
    var errorDialogo by remember { mutableStateOf<String?>(null) }
    var mostrarDialogoCrear by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    errorDialogo = null
                    mostrarDialogoCrear = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Publicar")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            EncabezadoPantallaPremium(
                titulo = "Comunidad",
                subtitulo = "Comparte tus entrenamientos y motiva a otros"
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Honestidad en pantalla: esto depende de cuenta y servidor.
            AvisoPremium(
                texto = "La comunidad vive en el servidor: para publicar y " +
                    "reaccionar necesitas sesión iniciada y conexión. Tu " +
                    "entreno, tu peso y tu perfil se guardan en el móvil " +
                    "aunque esto falle.",
                tipo = TipoAvisoPremium.INFO
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Resultado de publicar/reaccionar/cargar, dentro de la pantalla.
            estado.mensajeExito?.let { mensaje ->
                AvisoPremium(texto = mensaje, tipo = TipoAvisoPremium.EXITO)
                Spacer(modifier = Modifier.height(16.dp))
            }
            estado.error?.let { error ->
                AvisoPremium(texto = error, tipo = TipoAvisoPremium.ERROR)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = viewModel::cargarDatos,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reintentar cargar la comunidad")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            TituloSeccionPremium(texto = "Próximos eventos")
            Spacer(modifier = Modifier.height(12.dp))
            if (estado.eventos.isEmpty()) {
                EstadoVacioGYM(
                    icono = Icons.Filled.CalendarMonth,
                    titulo = "Sin eventos próximos",
                    mensaje = "Cuando haya un entreno grupal o una clase " +
                        "programada, aparecerá aquí con su fecha."
                )
            } else {
                estado.eventos.forEach { evento ->
                    TarjetaEvento(evento = evento)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            TituloSeccionPremium(texto = "Muro de actividad")
            Spacer(modifier = Modifier.height(12.dp))

            when {
                estado.cargando -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Cargando publicaciones…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                estado.publicaciones.isEmpty() -> {
                    EstadoVacioGYM(
                        icono = Icons.Filled.Forum,
                        titulo = "Aún no hay publicaciones",
                        mensaje = "Sé el primero en compartir tu " +
                            "entrenamiento con el botón Publicar. Si acabas " +
                            "de entrar y esto sigue vacío, puede ser que " +
                            "no haya conexión con el servidor.",
                        textoAccion = "Publicar mi entreno",
                        alPulsarAccion = {
                            errorDialogo = null
                            mostrarDialogoCrear = true
                        }
                    )
                }
                else -> {
                    estado.publicaciones.forEach { publicacion ->
                        TarjetaPublicacion(
                            publicacion = publicacion,
                            onReaccionar = { tipo ->
                                viewModel.reaccionar(publicacion.id, tipo)
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
            // Aire para que el botón Publicar no tape la última tarjeta.
            Spacer(modifier = Modifier.height(88.dp))
        }
    }

    if (mostrarDialogoCrear) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoCrear = false },
            title = { Text("Compartir entrenamiento") },
            text = {
                Column {
                    OutlinedTextField(
                        value = textoPublicacion,
                        onValueChange = {
                            textoPublicacion = it
                            errorDialogo = null
                        },
                        label = { Text("¿Cómo ha ido tu sesión de hoy?") },
                        isError = errorDialogo != null,
                        supportingText = {
                            errorDialogo?.let { Text(it) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = urlImagen,
                        onValueChange = { urlImagen = it },
                        label = { Text("URL de imagen (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Se publicará con tu alias de Perfil si lo " +
                            "tienes guardado; si no, con tu nombre.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (textoPublicacion.isBlank()) {
                        // Antes pulsar Publicar sin texto no hacía nada visible.
                        errorDialogo = "Escribe algo antes de publicar."
                    } else {
                        viewModel.crearPublicacion(
                            contenido = textoPublicacion,
                            urlImagen = urlImagen.ifBlank { null }
                        )
                        textoPublicacion = ""
                        urlImagen = ""
                        mostrarDialogoCrear = false
                    }
                }) {
                    Text("Publicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoCrear = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/**
 * @brief Tarjeta premium de un evento grupal con su fecha de inicio.
 * @param evento Evento del calendario de comunidad.
 */
@Composable
private fun TarjetaEvento(evento: EventoCalendario) {
    val formatoFecha = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.getDefault())
    val fechaStr = Instant.ofEpochMilli(evento.fechaInicio)
        .atZone(ZoneId.systemDefault())
        .format(formatoFecha)
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = evento.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = fechaStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                evento.descripcion?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * @brief Tarjeta premium de una publicación del muro con sus reacciones.
 * @param publicacion Publicación a mostrar.
 * @param onReaccionar Callback al pulsar una reacción (LIKE, FIRE o MUSCLE).
 */
@Composable
private fun TarjetaPublicacion(
    publicacion: Publicacion,
    onReaccionar: (String) -> Unit
) {
    val formatoFecha = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.getDefault())
    val fechaStr = Instant.ofEpochMilli(publicacion.fecha)
        .atZone(ZoneId.systemDefault())
        .format(formatoFecha)

    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.secondaryContainer,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = publicacion.autorNombre.take(1).uppercase()
                            .ifBlank { "M" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = publicacion.autorNombre.ifBlank { "Usuario MMG Performance" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = fechaStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ChipPremium(
                    texto = publicacion.tipo.lowercase()
                        .replaceFirstChar { it.titlecase() },
                    colorFondo = MaterialTheme.colorScheme.primaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = publicacion.contenido,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { onReaccionar("LIKE") },
                    label = {
                        Text("Me gusta · ${publicacion.reacciones.count { it.tipoReaccion == "LIKE" }}")
                    }
                )
                AssistChip(
                    onClick = { onReaccionar("FIRE") },
                    label = {
                        Text("Fuego · ${publicacion.reacciones.count { it.tipoReaccion == "FIRE" }}")
                    }
                )
                AssistChip(
                    onClick = { onReaccionar("MUSCLE") },
                    label = {
                        Text("Fuerza · ${publicacion.reacciones.count { it.tipoReaccion == "MUSCLE" }}")
                    }
                )
            }
        }
    }
}
