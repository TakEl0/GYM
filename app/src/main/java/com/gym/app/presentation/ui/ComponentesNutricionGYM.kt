/**
 * @file ComponentesNutricionGYM.kt
 * @brief Componentes de nutrición: tomas, adherencia, macros, agua y revisión de dieta.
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
 * @brief Revisión editable de la dieta detectada en el PDF antes de guardar.
 * Cada alimento se puede corregir (nombre y gramos) o quitar. Al confirmar
 * se reemplaza el plan de las fechas afectadas; al descartar no se guarda nada.
 */
@Composable
internal fun RevisionDietaImportada(
    borradores: List<BorradorDietaImportada>,
    guardando: Boolean,
    onEditarAlimento: (Int, Int, Int, String, String) -> Unit,
    onEliminarAlimento: (Int, Int, Int) -> Unit,
    onConfirmar: () -> Unit,
    onDescartar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Revisa la dieta detectada",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Corrige lo que haga falta. Al guardar se reemplaza el plan " +
                    "de los días detectados. Sin gramaje en el PDF, no se inventa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            borradores.forEachIndexed { indiceDia, dia ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = dia.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                dia.tomas.forEachIndexed { indiceToma, toma ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tipoIngestaLegible(toma.tipoIngesta) +
                            (toma.horaSugerida?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.labelLarge
                    )
                    toma.alimentos.forEachIndexed { indiceAlimento, alimento ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = alimento.nombre,
                                onValueChange = { nuevo ->
                                    onEditarAlimento(
                                        indiceDia, indiceToma, indiceAlimento, nuevo,
                                        alimento.cantidadGramos?.let { formatearGramos(it) } ?: ""
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                label = { Text("Alimento") }
                            )
                            OutlinedTextField(
                                value = alimento.cantidadGramos?.let { formatearGramos(it) } ?: "",
                                onValueChange = { nuevo ->
                                    onEditarAlimento(
                                        indiceDia, indiceToma, indiceAlimento,
                                        alimento.nombre, nuevo
                                    )
                                },
                                modifier = Modifier.size(width = 92.dp, height = 64.dp),
                                singleLine = true,
                                label = { Text("g") },
                                placeholder = {
                                    Text(alimento.cantidadTexto ?: "—")
                                }
                            )
                            TextButton(
                                onClick = {
                                    onEliminarAlimento(indiceDia, indiceToma, indiceAlimento)
                                }
                            ) {
                                Text("Quitar")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onConfirmar, enabled = !guardando) {
                    Text(if (guardando) "Guardando…" else "Guardar pauta")
                }
                OutlinedButton(onClick = onDescartar, enabled = !guardando) {
                    Text("Descartar")
                }
            }
        }
    }
}

/** Gramaje sin decimales innecesarios para el campo editable. */
internal fun formatearGramos(gramos: Double): String =
    if (gramos % 1.0 == 0.0) gramos.toInt().toString() else gramos.toString()

/**
 * @brief Cabecera de la pantalla de Nutrición con la fecha actual.
 */
@Composable
internal fun CabeceraNutricion() {
    Column {
        CabeceraMarcaMMG()
        Spacer(modifier = Modifier.height(16.dp))
        TituloPantallaPremium(
            titulo = "Nutrición",
            subtitulo = "Hoy, " + formatearFechaNutricion(LocalDate.now()) +
                " · tu plan y progreso"
        )
    }
}

/**
 * @brief Estado vacío mostrado cuando no existe plan de comidas para hoy.
 * @param onImportarDieta Acción del botón "Importar dieta".
 */
@Composable
internal fun EstadoVacioPlan(esHoy: Boolean = true, onImportarDieta: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (esHoy) {
                    "No hay plan de comidas para hoy"
                } else {
                    "No hay plan de comidas para ese día"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (esHoy) {
                    "Importa tu dieta (PDF) para comenzar el seguimiento " +
                        "del plan del día."
                } else {
                    "Ese día no tenía plan importado; aun así puedes " +
                        "anotar el agua, las comidas y la adherencia."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onImportarDieta,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Importar dieta",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * @brief Cabecera con los objetivos del día (planificados) y los consumidos.
 * @param plan Plan de comidas de hoy (fuente de los objetivos planificados).
 * @param resumen Resumen nutricional calculado (puede ser null en carga).
 */
@Composable
internal fun CabeceraObjetivosDia(plan: PlanComida, resumen: ResumenNutricional?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = plan.nombre,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Objetivos del día",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatoObjetivo(
                    etiqueta = "Planificadas",
                    valor = redondear1(plan.kcalTotales).toString(),
                    unidad = "kcal",
                    modificador = Modifier.weight(1f)
                )
                DatoObjetivo(
                    etiqueta = "Consumidas",
                    valor = redondear1(resumen?.kcalConsumidas ?: 0.0).toString(),
                    unidad = "kcal",
                    modificador = Modifier.weight(1f)
                )
                DatoObjetivo(
                    etiqueta = "Restantes",
                    valor = redondear1(resumen?.kcalRestantes ?: plan.kcalTotales).toString(),
                    unidad = "kcal",
                    modificador = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * @brief Dato numérico individual dentro de la cabecera de objetivos.
 * @param etiqueta Descripción del dato.
 * @param valor Valor numérico formateado.
 * @param unidad Unidad de medida del valor.
 * @param modificador Modificador del contenedor.
 */
@Composable
internal fun DatoObjetivo(
    etiqueta: String,
    valor: String,
    unidad: String,
    modificador: Modifier = Modifier
) {
    Column(
        modifier = modificador
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = unidad,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}
