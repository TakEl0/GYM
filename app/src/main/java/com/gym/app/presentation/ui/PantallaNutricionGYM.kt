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
            SelectorFechaNutricion(
                fecha = estado.fechaSeleccionada,
                onMover = viewModel::cambiarFecha,
                onHoy = viewModel::irAHoy
            )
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
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvisoPremium(
                        texto = mensaje,
                        tipo = TipoAvisoPremium.EXITO,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::limpiarMensajeDieta) {
                        Text("Vale", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            // El error va arriba, junto a los botones que lo provocan
            // (agua, adherencia): al fondo de la pantalla no se veía.
            estado.error?.takeIf { it.isNotBlank() }?.let { mensajeError ->
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvisoPremium(
                        texto = mensajeError,
                        tipo = TipoAvisoPremium.ERROR,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::limpiarError) {
                        Text("Vale", color = MaterialTheme.colorScheme.secondary)
                    }
                }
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
                esHoy = estado.esHoy,
                aguaHoyMl = estado.aguaHoyMl,
                objetivoMl = estado.objetivoAguaMl,
                onAnadir = viewModel::registrarAgua,
                onDeshacer = viewModel::deshacerUltimoAgua
            )
            Spacer(modifier = Modifier.height(16.dp))

            SeccionComidaReal(
                esHoy = estado.esHoy,
                ingestasHoy = estado.ingestasHoy,
                totales = estado.totalesComidaReal,
                guardando = estado.guardandoComida,
                mensaje = estado.mensajeComida,
                onRegistrar = viewModel::registrarComidaReal,
                onEliminar = viewModel::eliminarComidaReal,
                onLimpiarMensaje = viewModel::limpiarMensajeComida
            )
            Spacer(modifier = Modifier.height(16.dp))

            TarjetaResumenSemanalAdherencia(
                resumen = estado.resumenSemanalAdherencia,
                esSemanaActual = estado.esSemanaActual
            )
            Spacer(modifier = Modifier.height(16.dp))

            val plan = estado.planHoy
            if (plan == null) {
                if (!estado.cargando) {
                    EstadoVacioPlan(
                        esHoy = estado.esHoy,
                        onImportarDieta = { alNavegar(RutasSegundoNivelGYM.IMPORTAR) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    // Sin dieta importada también se puede marcar cómo ha ido
                    // cada toma fija del día; se guarda igual que con plan.
                    TituloSeccionPremium(texto = "Tomas del día")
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

                TituloSeccionPremium(texto = "Tomas del día")
                Spacer(modifier = Modifier.height(8.dp))
                // Las tomas se ordenan según su orden ordinal del plan (1 = desayuno ...).
                plan.tomas.sortedBy { it.orden }.forEach { toma ->
                    TarjetaToma(
                        toma = toma,
                        consumida = estado.ingestasHoy.any { it.tipoIngesta == toma.tipoIngesta },
                        adherencia = estado.adherenciaHoy[toma.tipoIngesta],
                        onMarcarAdherencia = { estadoAdherencia ->
                            viewModel.marcarAdherencia(toma.tipoIngesta, estadoAdherencia)
                        },
                        onRegistrarComoComida = {
                            viewModel.registrarTomaPlanComoComida(toma.tipoIngesta)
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

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
