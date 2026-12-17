/**
 * @file ComponentesHistorialTestsTiempoGYM.kt
 * @brief Historial y gráfica de tests de tiempo.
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
 * Tarjeta de historial de un test de tiempo: mejor marca con su
 * fecha, último resultado y su cambio frente al anterior y frente a
 * la mejor marca, gráfica de evolución y resultados con opción de
 * eliminar. Sin comparativa inventada: con un solo resultado no hay
 * cambio que enseñar.
 */
@Composable
internal fun TarjetaResumenTestTiempo(
    resumen: ResumenTestTiempo,
    alEliminar: (ResultadoTestTiempo) -> Unit
) {
    var verTodo by remember(resumen.clave) { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(resumen.nombreVisible, fontWeight = FontWeight.SemiBold)
            Text(
                text = buildString {
                    append(
                        "Mejor marca ${formatearTiempo(resumen.mejor.segundos)}" +
                            " (${resumen.mejor.fecha.format(formatoFechaEvolucion)}"
                    )
                    resumen.mejor.pesoKg?.let {
                        append(", con ${formatearNumero(it)} kg")
                    }
                    append(")")
                    append(
                        " · último ${formatearTiempo(resumen.ultimo.segundos)}" +
                            " (${resumen.ultimo.fecha.format(formatoFechaEvolucion)}"
                    )
                    resumen.ultimo.pesoKg?.let {
                        append(", con ${formatearNumero(it)} kg")
                    }
                    append(")")
                },
                style = MaterialTheme.typography.bodyMedium
            )
            val cambio = resumen.cambioUltimoSegundos
            Text(
                text = when {
                    cambio == null ->
                        "Un solo resultado registrado: el próximo " +
                            "traerá la comparativa."
                    resumen.ultimoEsMejorMarca ->
                        "El último es tu mejor marca " +
                            "(${formatearCambioTiempo(cambio)} frente " +
                            "al anterior)."
                    resumen.diferenciaConMejorSegundos == 0.0 ->
                        "El último iguala tu mejor marca " +
                            "(${formatearCambioTiempo(cambio)} frente " +
                            "al anterior)."
                    else ->
                        "Último frente al anterior: " +
                            "${formatearCambioTiempo(cambio)} · " +
                            "a ${formatearTiempo(-resumen.diferenciaConMejorSegundos)} " +
                            "de tu mejor marca."
                },
                style = MaterialTheme.typography.bodySmall
            )
            if (resumen.tipo.admitePeso) {
                Text(
                    text = "Compara tiempos con pesos parecidos: más " +
                        "peso y mismo tiempo también es progreso.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (resumen.historial.size >= 2) {
                GraficaTestTiempo(resumen)
                Text(
                    text = "Evolución del tiempo por resultado " +
                        "(${resumen.totalResultados} registrados)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            val visibles = if (verTodo) {
                resumen.historial.reversed()
            } else {
                resumen.historial.reversed().take(5)
            }
            visibles.forEach { resultado ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                append(
                                    resultado.fecha
                                        .format(formatoFechaEvolucion)
                                )
                                append(
                                    " · ${formatearTiempo(resultado.segundos)}"
                                )
                                resultado.pesoKg?.let {
                                    append(" · ${formatearNumero(it)} kg")
                                }
                                if (resultado.id == resumen.mejor.id) {
                                    append(" · mejor marca")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        resultado.notas?.let { nota ->
                            Text(
                                text = nota,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    OutlinedButton(onClick = { alEliminar(resultado) }) {
                        Text("Eliminar")
                    }
                }
            }
            if (resumen.historial.size > 5) {
                OutlinedButton(
                    onClick = { verTodo = !verTodo },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (verTodo) {
                            "Ver solo los últimos 5"
                        } else {
                            "Ver todo el historial " +
                                "(${resumen.totalResultados})"
                        }
                    )
                }
            }
        }
    }
}

/** Gráfica de línea de los segundos por resultado de un test. */
@Composable
internal fun GraficaTestTiempo(resumen: ResumenTestTiempo) {
    val colorLinea = MaterialTheme.colorScheme.primary
    val puntos = resumen.historial
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(8.dp)
            )
            .padding(8.dp)
    ) {
        val min = puntos.minOf { it.segundos }
        val max = puntos.maxOf { it.segundos }
        val rango = (max - min).takeIf { it > 0.0 } ?: 1.0
        fun punto(indice: Int): Offset {
            val x = if (puntos.size == 1) size.width / 2f
            else size.width * indice / (puntos.size - 1)
            val y = size.height -
                ((puntos[indice].segundos - min) / rango).toFloat() *
                size.height
            return Offset(x, y)
        }
        for (i in 0 until puntos.size - 1) {
            drawLine(
                color = colorLinea,
                start = punto(i),
                end = punto(i + 1),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
        puntos.indices.forEach { i ->
            drawCircle(color = colorLinea, radius = 5f, center = punto(i))
        }
    }
}
