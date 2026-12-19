/**
 * @file ComponentesResumenNutricionGYM.kt
 * @brief Componentes de resumen semanal, comida libre y agua.
 * Muestra el plan de comidas del día (tomas y sus ingredientes), el resumen
 * nutricional planificado frente a consumido con barras de progreso de macros y
 * el botón de rebalanceo intra-día que expone los ajustes propuestos por el
 * motor Naturvitia.
 */
package com.gym.app.presentation.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.data.parser.BorradorDietaImportada
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.AjusteToma
import com.gym.app.domain.model.ComidaLibreSemanal
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.EstadoComidaLibreSemanal
import com.gym.app.domain.model.TIPOS_TOMA_FIJOS_ADHERENCIA
import com.gym.app.domain.model.IngredienteToma
import com.gym.app.domain.model.PlanComida
import com.gym.app.domain.model.ResumenNutricional
import com.gym.app.domain.model.ResumenSemanalAdherencia
import com.gym.app.domain.model.Toma
import com.gym.app.presentation.viewmodel.NutricionViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

/**
 * @brief Tarjeta con el resumen de adherencia de la semana (lunes a domingo).
 *
 * Muestra los conteos Cumple / Libre / No cumple y el porcentaje de
 * cumplimiento, calculado como cumple / (cumple + no cumple): la comida libre
 * se muestra aparte y no penaliza. Incluye el indicador de comida libre
 * semanal (disponible, usada o excedida). Si aún no hay marcas que cuenten
 * para el porcentaje, se muestra un estado vacío claro en lugar de un
 * porcentaje.
 *
 * @param resumen Conteos y porcentaje ya calculados por el ViewModel.
 */
@Composable
internal fun TarjetaResumenSemanalAdherencia(
    resumen: ResumenSemanalAdherencia,
    esSemanaActual: Boolean = true
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Adherencia de la semana",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (esSemanaActual) {
                    "De lunes a domingo · la comida libre no penaliza"
                } else {
                    "Semana del día que estás mirando · de lunes a domingo"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            val porcentaje = resumen.porcentajeCumplimiento
            if (porcentaje == null) {
                Text(
                    text = if (resumen.totalMarcas == 0) {
                        if (esSemanaActual) {
                            "Aún no has marcado ninguna comida esta semana."
                        } else {
                            "Aún no hay ninguna comida marcada esa semana."
                        }
                    } else {
                        (if (esSemanaActual) {
                            "Solo hay comidas libres marcadas esta semana; "
                        } else {
                            "Solo hay comidas libres marcadas esa semana; "
                        }) +
                            "todavía no hay porcentaje de cumplimiento."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "$porcentaje % de cumplimiento",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                BarraProgresoPremium(
                    progreso = (porcentaje / 100f).coerceIn(0f, 1f),
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConteoAdherencia(
                    etiqueta = "Cumple",
                    cantidad = resumen.cumple,
                    modifier = Modifier.weight(1f)
                )
                ConteoAdherencia(
                    etiqueta = "Libre",
                    cantidad = resumen.libre,
                    modifier = Modifier.weight(1f)
                )
                ConteoAdherencia(
                    etiqueta = "No cumple",
                    cantidad = resumen.noCumple,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            IndicadorComidaLibreSemanal(comidaLibre = resumen.comidaLibre)
        }
    }
}

/**
 * @brief Indicador de la comida libre prevista de la semana dentro del resumen.
 *
 * Muestra cuántas comidas libres se han marcado frente a las previstas
 * (p. ej. 0/1 disponible, 1/1 usada indicando día y toma, o 2/1 con aviso de
 * una extra). La libre sigue sin penalizar el porcentaje de cumplimiento: el
 * exceso solo se avisa, no se castiga en el cálculo.
 *
 * @param comidaLibre Situación ya calculada por el dominio desde las marcas.
 */
@Composable
internal fun IndicadorComidaLibreSemanal(comidaLibre: ComidaLibreSemanal) {
    val titulo = "Comida libre de la semana: " +
        "${comidaLibre.usadas}/${comidaLibre.previstas}"
    val detalle = when (comidaLibre.estado) {
        EstadoComidaLibreSemanal.DISPONIBLE -> if (comidaLibre.usadas == 0) {
            "Disponible: aún no has marcado ninguna comida libre esta semana."
        } else {
            "Disponible: te quedan ${comidaLibre.previstas - comidaLibre.usadas} " +
                "comidas libres esta semana."
        }
        EstadoComidaLibreSemanal.USADA -> {
            val marca = comidaLibre.primeraMarca
            if (marca == null) {
                "Usada: ya has marcado la comida libre prevista de esta semana."
            } else {
                "Usada el ${diaSemanaLegible(marca.fechaDia)} · " +
                    "${tipoIngestaLegible(marca.tipoIngesta)}."
            }
        }
        EstadoComidaLibreSemanal.EXCEDIDA ->
            "Has marcado ${comidaLibre.usadas} comidas libres esta semana: " +
                "${comidaLibre.extras} extra sobre la prevista. " +
                "No penaliza el porcentaje, pero queda registrada."
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleSmall,
            color = if (comidaLibre.estado == EstadoComidaLibreSemanal.EXCEDIDA) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = detalle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * @brief Día de la semana en castellano a partir de una fecha ISO.
 * @param fechaDia Día en formato ISO `yyyy-MM-dd`.
 * @return Nombre del día (p. ej. "sábado"), o la fecha tal cual si no se
 * puede interpretar.
 */
internal fun diaSemanaLegible(fechaDia: String): String =
    runCatching {
        LocalDate.parse(fechaDia)
            .format(DateTimeFormatter.ofPattern("EEEE", Locale("es", "ES")))
    }.getOrDefault(fechaDia)

/**
 * @brief Conteo de un estado de adherencia dentro del resumen semanal.
 * @param etiqueta Nombre visible del estado (Cumple, Libre o No cumple).
 * @param cantidad Número de tomas marcadas con ese estado en la semana.
 * @param modifier Modificador de disposición (peso dentro de la fila).
 */
@Composable
internal fun ConteoAdherencia(etiqueta: String, cantidad: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = cantidad.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun TarjetaAgua(
    esHoy: Boolean = true,
    aguaHoyMl: Int,
    objetivoMl: Int,
    onAnadir: (Int) -> Unit,
    onDeshacer: () -> Unit = {}
) {
    val progreso = if (objetivoMl > 0) {
        (aguaHoyMl.toFloat() / objetivoMl).coerceIn(0f, 1f)
    } else {
        0f
    }
    val porcentaje = (progreso * 100).toInt()
    val restantes = (objetivoMl - aguaHoyMl).coerceAtLeast(0)
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.size(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (esHoy) "Agua de hoy" else "Agua de ese día",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatearMiles(aguaHoyMl),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "de ${formatearMiles(objetivoMl)} ml",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
                AnilloProgresoPremium(
                    progreso = progreso,
                    modifier = Modifier.size(76.dp),
                    grosor = 8.dp
                ) {
                    Text(
                        text = "$porcentaje%",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            BarraProgresoPremium(progreso = progreso)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (restantes > 0) {
                    "${formatearMiles(restantes)} ml restantes · " +
                        "$porcentaje% de tu objetivo"
                } else {
                    "Objetivo de agua cumplido"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onAnadir(250) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("+250 ml", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onAnadir(500) },
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.ButtonDefaults
                        .buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("+500 ml", fontWeight = FontWeight.Bold)
                }
            }
            // Corregir el toque accidental: sin esto, un +500 ml de más
            // falseaba el total de agua todo el día.
            TextButton(
                onClick = onDeshacer,
                enabled = aguaHoyMl > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Deshacer último vaso",
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
