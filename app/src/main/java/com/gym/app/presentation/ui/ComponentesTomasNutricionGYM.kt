/**
 * @file ComponentesTomasNutricionGYM.kt
 * @brief Componentes de tomas y adherencia de nutrición.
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.Restaurant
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
 * @brief Tarjeta individual de una toma del plan con sus ingredientes.
 * Incluye los botones de adherencia (cumple / libre / no cumple); pulsar el
 * estado ya marcado lo desmarca.
 * @param toma Toma a representar.
 * @param consumida Indica si ya existe una ingesta registrada de este tipo.
 * @param adherencia Estado de adherencia marcado hoy, o null si aún no hay marca.
 * @param onMarcarAdherencia Acción al pulsar un estado de adherencia.
 */
@Composable
internal fun TarjetaToma(
    toma: Toma,
    consumida: Boolean,
    adherencia: EstadoAdherencia?,
    onMarcarAdherencia: (EstadoAdherencia) -> Unit,
    onRegistrarComoComida: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            MaterialTheme.colorScheme.secondaryContainer,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconoToma(toma.tipoIngesta),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tipoIngestaLegible(toma.tipoIngesta),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = buildString {
                            toma.horaSugerida?.let { append("$it · ") }
                            append("${redondear1(toma.kcal)} kcal")
                            if (toma.proteinasG > 0) {
                                append(" · ${redondear1(toma.proteinasG)} g P")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (consumida) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Ingesta consumida",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "Consumida",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            toma.ingredientes.forEach { ingrediente ->
                FilaIngrediente(ingrediente = ingrediente)
            }
            if (!consumida && onRegistrarComoComida != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRegistrarComoComida,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("He comido esto: registrar como comida")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "¿Cómo ha ido?",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FilaBotonesAdherencia(
                adherencia = adherencia,
                onMarcarAdherencia = onMarcarAdherencia
            )
        }
    }
}

/**
 * @brief Tarjeta de una toma fija (sin plan importado) con sus botones de
 * adherencia. El almuerzo se muestra con ese nombre aunque su tipo interno es
 * MEDIA_MAÑANA, para que las marcas coincidan con las del plan.
 * @param tipoIngesta Tipo de toma fija.
 * @param adherencia Estado marcado hoy para esta toma, o null si no hay marca.
 * @param onMarcarAdherencia Acción al pulsar Cumple, Libre o No cumple.
 */
@Composable
internal fun TarjetaTomaFija(
    tipoIngesta: String,
    adherencia: EstadoAdherencia?,
    onMarcarAdherencia: (EstadoAdherencia) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            MaterialTheme.colorScheme.secondaryContainer,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconoToma(tipoIngesta),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                text = if (tipoIngesta == Toma.TIPO_MEDIA_MAÑANA) {
                    "Almuerzo"
                } else {
                    tipoIngestaLegible(tipoIngesta)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "¿Cómo ha ido?",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FilaBotonesAdherencia(
                adherencia = adherencia,
                onMarcarAdherencia = onMarcarAdherencia
            )
        }
    }
}

/**
 * @brief Fila con los tres botones de adherencia: Cumple, Libre y No cumple.
 * @param adherencia Estado marcado para la toma, o null si no hay marca.
 * @param onMarcarAdherencia Acción al pulsar un estado.
 */
@Composable
internal fun FilaBotonesAdherencia(
    adherencia: EstadoAdherencia?,
    onMarcarAdherencia: (EstadoAdherencia) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BotonAdherencia(
            etiqueta = "Cumple",
            seleccionado = adherencia == EstadoAdherencia.CUMPLE,
            colorSeleccionado = MaterialTheme.colorScheme.tertiaryContainer,
            colorTextoSeleccionado = MaterialTheme.colorScheme.onTertiaryContainer,
            colorBorde = MaterialTheme.colorScheme.tertiary,
            icono = Icons.Filled.Check,
            modifier = Modifier.weight(1f),
            onClick = { onMarcarAdherencia(EstadoAdherencia.CUMPLE) }
        )
        BotonAdherencia(
            etiqueta = "Libre",
            seleccionado = adherencia == EstadoAdherencia.LIBRE,
            colorSeleccionado = MaterialTheme.colorScheme.secondaryContainer,
            colorTextoSeleccionado = MaterialTheme.colorScheme.onSecondaryContainer,
            colorBorde = MaterialTheme.colorScheme.secondary,
            icono = null,
            modifier = Modifier.weight(1f),
            onClick = { onMarcarAdherencia(EstadoAdherencia.LIBRE) }
        )
        BotonAdherencia(
            etiqueta = "No cumple",
            seleccionado = adherencia == EstadoAdherencia.NO_CUMPLE,
            colorSeleccionado = MaterialTheme.colorScheme.errorContainer,
            colorTextoSeleccionado = MaterialTheme.colorScheme.onErrorContainer,
            colorBorde = MaterialTheme.colorScheme.error,
            icono = Icons.Filled.Close,
            modifier = Modifier.weight(1f),
            onClick = { onMarcarAdherencia(EstadoAdherencia.NO_CUMPLE) }
        )
    }
}

/**
 * @brief Botón de un estado de adherencia con su color: verde militar para
 * Cumple, chocolate para Libre y rojo para No cumple, como en la maqueta.
 * @param etiqueta Texto visible (Cumple, Libre o No cumple).
 * @param seleccionado Si este estado es el marcado para la toma.
 * @param colorSeleccionado Fondo cuando está marcado.
 * @param colorTextoSeleccionado Texto cuando está marcado.
 * @param colorBorde Borde y texto cuando no está marcado.
 * @param icono Icono opcional junto al texto.
 * @param modifier Modificador de layout (peso dentro de la fila).
 * @param onClick Acción al pulsarlo.
 */
@Composable
internal fun BotonAdherencia(
    etiqueta: String,
    seleccionado: Boolean,
    colorSeleccionado: Color,
    colorTextoSeleccionado: Color,
    colorBorde: Color,
    icono: androidx.compose.ui.graphics.vector.ImageVector?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (seleccionado) {
        Button(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = colorSeleccionado,
                contentColor = colorTextoSeleccionado
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 6.dp, vertical = 8.dp
            )
        ) {
            if (icono != null) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
            }
            Text(text = etiqueta, maxLines = 1, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, colorBorde.copy(alpha = 0.7f)
            ),
            colors = androidx.compose.material3.ButtonDefaults
                .outlinedButtonColors(contentColor = colorBorde),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 6.dp, vertical = 8.dp
            )
        ) {
            if (icono != null) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
            }
            Text(text = etiqueta, maxLines = 1, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Icono representativo de cada toma, como las miniaturas de la maqueta. */
internal fun iconoToma(tipoIngesta: String): androidx.compose.ui.graphics.vector.ImageVector =
    when (tipoIngesta) {
        Toma.TIPO_DESAYUNO -> Icons.Filled.FreeBreakfast
        Toma.TIPO_MEDIA_MAÑANA -> Icons.Filled.Restaurant
        Toma.TIPO_COMIDA -> Icons.Filled.LunchDining
        Toma.TIPO_MERIENDA -> Icons.Filled.RestaurantMenu
        Toma.TIPO_CENA -> Icons.Filled.Bedtime
        else -> Icons.Filled.DinnerDining
    }

/**
 * @brief Fila con un ingrediente de la toma (nombre, gramaje y pesaje).
 * @param ingrediente Ingrediente a representar.
 */
@Composable
internal fun FilaIngrediente(ingrediente: IngredienteToma) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(MaterialTheme.colorScheme.secondary, CircleShape)
        )
        Spacer(modifier = Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ingrediente.nombre,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = pesajeLegible(ingrediente.pesaje),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "${redondear1(ingrediente.cantidadGramos)} g",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * @brief Sección de progreso de macronutrientes con barras de avance.
 * @param resumen Resumen nutricional calculado del día.
 */
@Composable
internal fun SeccionProgresoMacros(resumen: ResumenNutricional) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Progreso de macros",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatoMacroGrande(
                    etiqueta = "Kcal",
                    valor = redondear1(resumen.kcalConsumidas).toString(),
                    objetivo = "/ ${redondear1(resumen.kcalObjetivo)}",
                    modifier = Modifier.weight(1f)
                )
                DatoMacroGrande(
                    etiqueta = "Proteína",
                    valor = "${redondear1(resumen.proteinasConsumidasG)} g",
                    objetivo = "/ ${redondear1(resumen.proteinasObjetivoG)} g",
                    modifier = Modifier.weight(1f)
                )
                DatoMacroGrande(
                    etiqueta = "Grasa",
                    valor = "${redondear1(resumen.grasasConsumidasG)} g",
                    objetivo = "/ ${redondear1(resumen.grasasObjetivoG)} g",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            BarraMacro(
                etiqueta = "Energía",
                consumido = resumen.kcalConsumidas,
                objetivo = resumen.kcalObjetivo,
                unidad = "kcal",
                colorBarra = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            BarraMacro(
                etiqueta = "Proteínas",
                consumido = resumen.proteinasConsumidasG,
                objetivo = resumen.proteinasObjetivoG,
                unidad = "g",
                colorBarra = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.height(10.dp))
            BarraMacro(
                etiqueta = "Carbohidratos",
                consumido = resumen.carbohidratosConsumidosG,
                objetivo = resumen.carbohidratosObjetivoG,
                unidad = "g",
                colorBarra = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            BarraMacro(
                etiqueta = "Grasas",
                consumido = resumen.grasasConsumidasG,
                objetivo = resumen.grasasObjetivoG,
                unidad = "g",
                colorBarra = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * @brief Barra de progreso individual de un macronutriente.
 * @param etiqueta Nombre del macronutriente.
 * @param consumido Cantidad consumida.
 * @param objetivo Cantidad objetivo.
 * @param unidad Unidad de medida (kcal o g).
 * @param colorBarra Color de la barra de progreso.
 */
@Composable
internal fun BarraMacro(
    etiqueta: String,
    consumido: Double,
    objetivo: Double,
    unidad: String,
    colorBarra: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${redondear1(consumido)} / ${redondear1(objetivo)} $unidad",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        BarraProgresoPremium(
            progreso = progreso(consumido = consumido, objetivo = objetivo),
            color = colorBarra
        )
    }
}

/**
 * @brief Botón de rebalanceo intra-día con indicador de progreso.
 * @param rebalanceando Indica si el rebalanceo está en curso.
 * @param onClick Acción de rebalanceo.
 */
@Composable
internal fun BotonRebalanceo(rebalanceando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !rebalanceando,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        if (rebalanceando) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = "Rebalancear comidas pendientes",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * @brief Panel con los ajustes propuestos por el motor de rebalanceo.
 * @param ajustes Lista de [AjusteToma] propuestos.
 * @param onCerrar Acción al cerrar el panel.
 */
@Composable
internal fun ResultadosRebalanceo(ajustes: List<AjusteToma>, onCerrar: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ajustes propuestos",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                androidx.compose.material3.TextButton(onClick = onCerrar) {
                    Text("Cerrar", color = MaterialTheme.colorScheme.secondary)
                }
            }
            ajustes.forEach { ajuste ->
                if (ajuste.cambios.isEmpty()) {
                    Text(
                        text = "Tu plan está dentro de la tolerancia. No se requieren cambios.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    ajuste.cambios.forEach { cambio ->
                        Row(modifier = Modifier.padding(vertical = 4.dp)) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = cambio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * @brief Mensaje de error genérico mostrado en la pantalla.
 * @param texto Texto del mensaje de error.
 */
@Composable
internal fun MensajeError(texto: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Text(
            text = texto,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

/**
 * @brief Traduce el tipo de ingesta a una etiqueta legible en castellano.
 * @param tipo Tipo de ingesta (constante de [Toma]).
 * @return Etiqueta legible (p. ej. "Desayuno", "Media mañana").
 */
internal fun tipoIngestaLegible(tipo: String): String = when (tipo) {
    Toma.TIPO_DESAYUNO -> "Desayuno"
    Toma.TIPO_MEDIA_MAÑANA -> "Media mañana"
    Toma.TIPO_COMIDA -> "Comida"
    Toma.TIPO_MERIENDA -> "Merienda"
    Toma.TIPO_CENA -> "Cena"
    Toma.TIPO_POST_ENTRENO -> "Post-entreno"
    else -> tipo.lowercase(Locale.getDefault())
        .replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }
}

/**
 * @brief Traduce el tipo de pesaje a una etiqueta legible en castellano.
 * @param pesaje Valor del pesaje (COCINADO o CRUDO).
 * @return Etiqueta legible (p. ej. "pesado en crudo").
 */
internal fun pesajeLegible(pesaje: String): String = when (pesaje) {
    IngredienteToma.PESAJE_COCINADO -> "pesado en cocinado"
    IngredienteToma.PESAJE_CRUDO -> "pesado en crudo"
    else -> pesaje.lowercase(Locale.getDefault())
}

/**
 * @brief Calcula el progreso como fracción 0..1 para las barras de avance.
 * @param consumido Cantidad consumida.
 * @param objetivo Cantidad objetivo.
 * @return Fracción de progreso limitada a 1 (100 %).
 */
internal fun progreso(consumido: Double, objetivo: Double): Float {
    if (objetivo <= 0.0) return 0f
    return (consumido / objetivo).toFloat().coerceIn(0f, 1f)
}

/**
 * @brief Redondea un valor numérico a 1 decimal.
 * @param valor Valor a redondear.
 * @return Valor redondeado a 1 decimal.
 */
internal fun redondear1(valor: Double): Double = round(valor * 10.0) / 10.0

/**
 * @brief Formatea la fecha en castellano (p. ej. "lunes, 16 de agosto").
 * @param fecha Fecha a formatear.
 * @return Fecha formateada con la primera letra en mayúscula.
 */
internal fun formatearFechaNutricion(fecha: LocalDate): String {
    val formateador = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es", "ES"))
    val texto = fecha.format(formateador)
    return texto.replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }
}

/**
 * @brief Cifra grande de macro (kcal, proteína, grasa) como en la maqueta.
 * @param etiqueta Nombre del macro.
 * @param valor Cantidad consumida formateada.
 * @param objetivo Objetivo formateado con su barra inicial.
 * @param modifier Modificador de layout.
 */
@Composable
internal fun DatoMacroGrande(
    etiqueta: String,
    valor: String,
    objetivo: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valor,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
        Text(
            text = objetivo,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
