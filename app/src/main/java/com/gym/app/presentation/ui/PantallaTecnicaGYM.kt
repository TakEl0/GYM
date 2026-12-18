/**
 * @file PantallaTecnicaGYM.kt
 * @brief Pantalla de análisis de técnica por vídeo grabado.
 *
 * Vale para cualquier ejercicio: se elige del catálogo o se escribe su
 * nombre, la app deduce el patrón de movimiento y juzga la serie con las
 * reglas de ese patrón. El vídeo se analiza en el móvil y no sale de él;
 * solo se guarda el resumen.
 */
package com.gym.app.presentation.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Videocam

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.ResumenTecnicaSerie
import com.gym.app.presentation.viewmodel.TecnicaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * @brief Pantalla de técnica por vídeo.
 * @param contenedor Contenedor de dependencias.
 * @param alVolver Acción para volver atrás.
 */
@Composable
fun PantallaTecnicaGYM(
    contenedor: ContenedorDependencias,
    alVolver: () -> Unit = {}
) {
    val viewModel: TecnicaViewModel = viewModel { TecnicaViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    var mostrarDirecto by remember { mutableStateOf(false) }

    val selectorVideo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.analizarVideo(uri.toString())
    }

    if (mostrarDirecto) {
        PantallaTecnicaDirectoGYM(
            nombreEjercicio = estado.nombreEjercicio.trim(),
            patron = estado.patron,
            alTerminarYGuardar = { resumen ->
                viewModel.guardarResumenDirecto(resumen)
                mostrarDirecto = false
            },
            alSalir = { mostrarDirecto = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EncabezadoPantallaPremium(
            titulo = "Técnica por vídeo",
            subtitulo = "Graba tu serie de lado, con todo el cuerpo en " +
                "cuadro. El análisis se hace en tu móvil: el vídeo no " +
                "sale de él y solo se guarda el resumen. Vale para " +
                "cualquier ejercicio."
        )

        if (!estado.detectorDisponible) {
            AvisoPremium(
                texto = "El modelo de detección no está en esta " +
                    "compilación, así que todavía no se puede analizar " +
                    "vídeo. El motor de reglas y el historial ya están " +
                    "preparados.",
                tipo = TipoAvisoPremium.INFO
            )
        }

        OutlinedTextField(
            value = estado.nombreEjercicio,
            onValueChange = viewModel::cambiarNombreEjercicio,
            label = { Text("Ejercicio") },
            placeholder = { Text("Sentadilla, press banca, remo…") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        ChipPremium(
            texto = "Patrón detectado: ${estado.patron.nombreVisible}",
            colorFondo = MaterialTheme.colorScheme.secondaryContainer,
            colorTexto = MaterialTheme.colorScheme.onSecondaryContainer
        )

        if (estado.ejercicios.isNotEmpty()) {
            TituloSeccionPremium(texto = "O elige uno de tu catálogo")
            estado.ejercicios.take(12).forEach { ejercicio ->
                val seleccionado =
                    estado.nombreEjercicio.trim() == ejercicio.nombre
                OutlinedButton(
                    onClick = { viewModel.seleccionarEjercicio(ejercicio) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = ejercicio.nombre,
                        modifier = Modifier.weight(1f),
                        fontWeight = if (seleccionado) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        }
                    )
                    if (seleccionado) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Ejercicio seleccionado",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        Button(
            onClick = { mostrarDirecto = true },
            enabled = !estado.analizando && estado.nombreEjercicio.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Analizar en directo con la cámara")
        }
        OutlinedButton(
            onClick = { selectorVideo.launch("video/*") },
            enabled = !estado.analizando && estado.nombreEjercicio.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Elegir vídeo grabado de la serie y analizar")
        }
        if (estado.nombreEjercicio.isBlank() && !estado.analizando) {
            AvisoPremium(
                texto = "Escribe el ejercicio arriba o elige uno de tu " +
                    "catálogo: los dos botones se activan en cuanto haya " +
                    "un ejercicio.",
                tipo = TipoAvisoPremium.INFO
            )
        }

        if (estado.analizando) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Analizando en tu móvil… no cierres la pantalla.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        estado.mensaje?.let { mensaje ->
            AvisoPremium(texto = mensaje, tipo = TipoAvisoPremium.ERROR)
        }

        estado.ultimoResumen?.let { resumen ->
            AvisoPremium(
                texto = "Análisis guardado en tu historial: " +
                    "${resumen.totalRepeticiones} repeticiones de " +
                    "${resumen.ejercicioNombre}. El vídeo no se ha guardado.",
                tipo = TipoAvisoPremium.EXITO
            )
            TarjetaResumenTecnica(resumen)
        }

        if (estado.historial.isEmpty() && estado.ultimoResumen == null) {
            EstadoVacioGYM(
                icono = Icons.Filled.Videocam,
                titulo = "Aún no has analizado ninguna serie",
                mensaje = "Haz tu serie frente a la cámara en directo, o " +
                    "graba una serie de lado y elige el vídeo: la app cuenta " +
                    "tus repeticiones y te avisa de la técnica. Vale para " +
                    "cualquier ejercicio."
            )
        }

        if (estado.historial.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            TituloSeccionPremium(texto = "Historial de análisis")
            estado.historial.forEach { resumen ->
                TarjetaResumenTecnica(
                    resumen = resumen,
                    alEliminar = { viewModel.eliminarAnalisis(resumen.id) }
                )
            }
        }

        OutlinedButton(
            onClick = alVolver,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Volver")
        }
    }
}

/** Tarjeta con el resumen de una serie: repeticiones, nota y avisos. */
@Composable
private fun TarjetaResumenTecnica(
    resumen: ResumenTecnicaSerie,
    alEliminar: (() -> Unit)? = null
) {
    val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "ES"))
        .format(Date(resumen.fechaHoraEpochMs))
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${resumen.ejercicioNombre} · ${resumen.patron.nombreVisible}",
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$fecha · ${resumen.totalRepeticiones} repeticiones · " +
                    "${resumen.totalAvisos} aviso(s)",
                style = MaterialTheme.typography.bodySmall
            )
            Text(text = resumen.notaGeneral, style = MaterialTheme.typography.bodyMedium)
            resumen.repeticiones.forEach { repeticion ->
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
            if (alEliminar != null) {
                OutlinedButton(
                    onClick = alEliminar,
                    modifier = Modifier.height(48.dp)
                ) { Text("Eliminar análisis") }
            }
        }
    }
}
