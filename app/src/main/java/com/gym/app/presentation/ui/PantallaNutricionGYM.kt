/**
 * @file PantallaNutricionGYM.kt
 * @brief Pantalla de Nutrición de la aplicación GYM en Jetpack Compose.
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
 * @brief Pantalla de Nutrición de la aplicación GYM.
 *
 * Crea el [NutricionViewModel] a partir del [ContenedorDependencias] y muestra de
 * forma reactiva el plan de comidas de hoy, las ingestas consumidas y el resumen
 * nutricional. Si no existe plan para hoy se muestra un estado vacío con un botón
 * "Importar dieta" (que navega al perfil como marcador temporal). El botón
 * "Rebalancear" invoca el motor de rebalanceo y muestra los ajustes propuestos.
 *
 * @param contenedor Contenedor de dependencias de la aplicación.
 * @param alNavegar Acción de navegación por ruta (p. ej. para el botón
 * "Importar dieta"); por defecto no hace nada.
 */
@Composable
fun PantallaNutricionGYM(
    contenedor: ContenedorDependencias,
    alNavegar: (String) -> Unit = {}
) {
    val viewModel: NutricionViewModel = viewModel { NutricionViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    // Selector de PDF de dieta: al elegir se parsea y se revisa antes de guardar.
    val selectorPdfDieta = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importarPdfDieta(contexto, uri)
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            CabeceraNutricion()
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = { selectorPdfDieta.launch(arrayOf("application/pdf")) },
                enabled = !estado.importandoDieta,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (estado.importandoDieta) {
                        "Leyendo PDF…"
                    } else {
                        "Importar PDF de dieta (cualquier profesional)"
                    }
                )
            }
            estado.mensajeDieta?.let { mensaje ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = mensaje,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (estado.borradoresDietaImportada.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                RevisionDietaImportada(
                    borradores = estado.borradoresDietaImportada,
                    guardando = estado.importandoDieta,
                    onEditarAlimento = viewModel::editarAlimentoImportado,
                    onEliminarAlimento = viewModel::eliminarAlimentoImportado,
                    onConfirmar = viewModel::confirmarDietaImportada,
                    onDescartar = viewModel::descartarDietaImportada
                )
            }
            Spacer(modifier = Modifier.height(20.dp))

            TarjetaAgua(
                aguaHoyMl = estado.aguaHoyMl,
                objetivoMl = estado.objetivoAguaMl,
                onAnadir = viewModel::registrarAgua
            )
            Spacer(modifier = Modifier.height(16.dp))

            TarjetaResumenSemanalAdherencia(resumen = estado.resumenSemanalAdherencia)
            Spacer(modifier = Modifier.height(16.dp))

            val plan = estado.planHoy
            if (plan == null) {
                if (!estado.cargando) {
                    EstadoVacioPlan(onImportarDieta = { alNavegar(RutasSegundoNivelGYM.IMPORTAR) })
                    Spacer(modifier = Modifier.height(16.dp))
                    // Sin dieta importada también se puede marcar cómo ha ido
                    // cada toma fija del día; se guarda igual que con plan.
                    Text(
                        text = "Tomas del día",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Marca cómo ha ido cada comida, aunque no tengas dieta importada.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TIPOS_TOMA_FIJOS_ADHERENCIA.forEach { tipoIngesta ->
                        TarjetaTomaFija(
                            tipoIngesta = tipoIngesta,
                            adherencia = estado.adherenciaHoy[tipoIngesta],
                            onMarcarAdherencia = { estadoAdherencia ->
                                viewModel.marcarAdherencia(tipoIngesta, estadoAdherencia)
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            } else {
                CabeceraObjetivosDia(plan = plan, resumen = estado.resumen)
                Spacer(modifier = Modifier.height(16.dp))

                estado.resumen?.let { resumen ->
                    SeccionProgresoMacros(resumen = resumen)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Text(
                    text = "Tomas del día",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Las tomas se ordenan según su orden ordinal del plan (1 = desayuno ...).
                plan.tomas.sortedBy { it.orden }.forEach { toma ->
                    TarjetaToma(
                        toma = toma,
                        consumida = estado.ingestasHoy.any { it.tipoIngesta == toma.tipoIngesta },
                        adherencia = estado.adherenciaHoy[toma.tipoIngesta],
                        onMarcarAdherencia = { estadoAdherencia ->
                            viewModel.marcarAdherencia(toma.tipoIngesta, estadoAdherencia)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))
                BotonRebalanceo(
                    rebalanceando = estado.rebalanceando,
                    onClick = viewModel::rebalancear
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            estado.ajustesRebalanceo.takeIf { it.isNotEmpty() }?.let { ajustes ->
                ResultadosRebalanceo(
                    ajustes = ajustes,
                    onCerrar = viewModel::descartarAjustes
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (!estado.error.isNullOrBlank()) {
                MensajeError(texto = estado.error!!)
                Spacer(modifier = Modifier.height(16.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}


/**
 * @brief Revisión editable de la dieta detectada en el PDF antes de guardar.
 * Cada alimento se puede corregir (nombre y gramos) o quitar. Al confirmar
 * se reemplaza el plan de las fechas afectadas; al descartar no se guarda nada.
 */
@Composable
private fun RevisionDietaImportada(
    borradores: List<BorradorDietaImportada>,
    guardando: Boolean,
    onEditarAlimento: (Int, Int, Int, String, String) -> Unit,
    onEliminarAlimento: (Int, Int, Int) -> Unit,
    onConfirmar: () -> Unit,
    onDescartar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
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
private fun formatearGramos(gramos: Double): String =
    if (gramos % 1.0 == 0.0) gramos.toInt().toString() else gramos.toString()

/**
 * @brief Cabecera de la pantalla de Nutrición con la fecha actual.
 */
@Composable
private fun CabeceraNutricion() {
    Column {
        Text(
            text = "Nutrición",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Tu plan y progreso de hoy",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatearFechaNutricion(LocalDate.now()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

/**
 * @brief Estado vacío mostrado cuando no existe plan de comidas para hoy.
 * @param onImportarDieta Acción del botón "Importar dieta".
 */
@Composable
private fun EstadoVacioPlan(onImportarDieta: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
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
                text = "No hay plan de comidas para hoy",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Importa tu dieta (PDF) para comenzar el seguimiento del plan del día.",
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
private fun CabeceraObjetivosDia(plan: PlanComida, resumen: ResumenNutricional?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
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
private fun DatoObjetivo(
    etiqueta: String,
    valor: String,
    unidad: String,
    modificador: Modifier = Modifier
) {
    Column(
        modifier = modificador
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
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
private fun TarjetaToma(
    toma: Toma,
    consumida: Boolean,
    adherencia: EstadoAdherencia?,
    onMarcarAdherencia: (EstadoAdherencia) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tipoIngestaLegible(toma.tipoIngesta),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = toma.horaSugerida?.let { "Hora sugerida: $it" }
                            ?: "${redondear1(toma.kcal)} kcal",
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
private fun TarjetaTomaFija(
    tipoIngesta: String,
    adherencia: EstadoAdherencia?,
    onMarcarAdherencia: (EstadoAdherencia) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (tipoIngesta == Toma.TIPO_MEDIA_MAÑANA) {
                    "Almuerzo"
                } else {
                    tipoIngestaLegible(tipoIngesta)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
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
private fun FilaBotonesAdherencia(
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
            modifier = Modifier.weight(1f),
            onClick = { onMarcarAdherencia(EstadoAdherencia.CUMPLE) }
        )
        BotonAdherencia(
            etiqueta = "Libre",
            seleccionado = adherencia == EstadoAdherencia.LIBRE,
            modifier = Modifier.weight(1f),
            onClick = { onMarcarAdherencia(EstadoAdherencia.LIBRE) }
        )
        BotonAdherencia(
            etiqueta = "No cumple",
            seleccionado = adherencia == EstadoAdherencia.NO_CUMPLE,
            modifier = Modifier.weight(1f),
            onClick = { onMarcarAdherencia(EstadoAdherencia.NO_CUMPLE) }
        )
    }
}

/**
 * @brief Botón de un estado de adherencia: relleno si está marcado, con borde si no.
 * @param etiqueta Texto visible (Cumple, Libre o No cumple).
 * @param seleccionado Si este estado es el marcado para la toma.
 * @param modifier Modificador de layout (peso dentro de la fila).
 * @param onClick Acción al pulsarlo.
 */
@Composable
private fun BotonAdherencia(
    etiqueta: String,
    seleccionado: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (seleccionado) {
        Button(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp)) {
            Text(text = etiqueta, maxLines = 1)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp)) {
            Text(text = etiqueta, maxLines = 1)
        }
    }
}

/**
 * @brief Fila con un ingrediente de la toma (nombre, gramaje y pesaje).
 * @param ingrediente Ingrediente a representar.
 */
@Composable
private fun FilaIngrediente(ingrediente: IngredienteToma) {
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
private fun SeccionProgresoMacros(resumen: ResumenNutricional) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Progreso de macros",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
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
private fun BarraMacro(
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
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = progreso(consumido = consumido, objetivo = objetivo),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = colorBarra,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

/**
 * @brief Botón de rebalanceo intra-día con indicador de progreso.
 * @param rebalanceando Indica si el rebalanceo está en curso.
 * @param onClick Acción de rebalanceo.
 */
@Composable
private fun BotonRebalanceo(rebalanceando: Boolean, onClick: () -> Unit) {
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
private fun ResultadosRebalanceo(ajustes: List<AjusteToma>, onCerrar: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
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
private fun MensajeError(texto: String) {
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
private fun tipoIngestaLegible(tipo: String): String = when (tipo) {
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
private fun pesajeLegible(pesaje: String): String = when (pesaje) {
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
private fun progreso(consumido: Double, objetivo: Double): Float {
    if (objetivo <= 0.0) return 0f
    return (consumido / objetivo).toFloat().coerceIn(0f, 1f)
}

/**
 * @brief Redondea un valor numérico a 1 decimal.
 * @param valor Valor a redondear.
 * @return Valor redondeado a 1 decimal.
 */
private fun redondear1(valor: Double): Double = round(valor * 10.0) / 10.0

/**
 * @brief Formatea la fecha en castellano (p. ej. "lunes, 16 de agosto").
 * @param fecha Fecha a formatear.
 * @return Fecha formateada con la primera letra en mayúscula.
 */
private fun formatearFechaNutricion(fecha: LocalDate): String {
    val formateador = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es", "ES"))
    val texto = fecha.format(formateador)
    return texto.replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }
}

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
private fun TarjetaResumenSemanalAdherencia(resumen: ResumenSemanalAdherencia) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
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
                text = "De lunes a domingo · la comida libre no penaliza",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            val porcentaje = resumen.porcentajeCumplimiento
            if (porcentaje == null) {
                Text(
                    text = if (resumen.totalMarcas == 0) {
                        "Aún no has marcado ninguna comida esta semana."
                    } else {
                        "Solo hay comidas libres marcadas esta semana; " +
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
                LinearProgressIndicator(
                    progress = { (porcentaje / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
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
private fun IndicadorComidaLibreSemanal(comidaLibre: ComidaLibreSemanal) {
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
private fun diaSemanaLegible(fechaDia: String): String =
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
private fun ConteoAdherencia(etiqueta: String, cantidad: Int, modifier: Modifier = Modifier) {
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
private fun TarjetaAgua(aguaHoyMl: Int, objetivoMl: Int, onAnadir: (Int) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Agua de hoy",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$aguaHoyMl / $objetivoMl ml",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (aguaHoyMl.toFloat() / objetivoMl).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAnadir(250) }) { Text("+250 ml") }
                Button(onClick = { onAnadir(500) }) { Text("+500 ml") }
            }
        }
    }
}
