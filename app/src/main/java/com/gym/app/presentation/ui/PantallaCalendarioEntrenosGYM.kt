/**
 * @file PantallaCalendarioEntrenosGYM.kt
 * @brief Calendario personal interactivo de entrenamientos en Jetpack Compose.
 * Muestra una rejilla mensual, marca los días con sesión programada, permite
 * navegar entre meses y detalla los entrenamientos del día seleccionado.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.presentation.viewmodel.CalendarioEntrenosViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Días de la semana comenzando en lunes (convención europea/castellana). */
private val DIAS_SEMANA = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY
)

/**
 * @brief Pantalla del calendario personal de entrenamientos.
 * Crea el ViewModel a partir del contenedor de dependencias, muestra la rejilla
 * mensual con los días marcados y detalla las sesiones del día seleccionado.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
fun PantallaCalendarioEntrenosGYM(
    contenedor: ContenedorDependencias,
    alNavegar: (String) -> Unit = {}
) {
    val viewModel: CalendarioEntrenosViewModel = viewModel { CalendarioEntrenosViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.mesVisible) {
        viewModel.cargarMes(estado.mesVisible)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            EncabezadoPantallaPremium(
                titulo = "Calendario",
                subtitulo = "Planifica y consulta tus sesiones día a día"
            )
            Spacer(modifier = Modifier.height(20.dp))

            estado.error?.let { error ->
                AvisoPremium(texto = error, tipo = TipoAvisoPremium.ERROR)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.cargarMes(estado.mesVisible) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reintentar")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Resumen real del mes visible y regreso a hoy de un toque.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChipPremium(
                    texto = "${estado.sesionesHechasMes} hechas este mes",
                    colorFondo = MaterialTheme.colorScheme.primaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onPrimaryContainer,
                    icono = Icons.Filled.FitnessCenter
                )
                ChipPremium(
                    texto = "${estado.rutinas.count { it.diasSemana.isNotEmpty() }} rutinas previstas",
                    colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onTertiaryContainer,
                    icono = Icons.Filled.CheckCircle
                )
                Spacer(modifier = Modifier.weight(1f))
                ChipPremium(
                    texto = "Hoy",
                    colorFondo = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = viewModel::irAHoy
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
                Column {
                    CabeceraMes(
                        mes = estado.mesVisible,
                        onMesAnterior = { viewModel.cambiarMes(-1) },
                        onMesSiguiente = { viewModel.cambiarMes(1) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FilaDiasSemana()
                    Spacer(modifier = Modifier.height(4.dp))
                    RejillaDias(
                        mes = estado.mesVisible,
                        diaSeleccionado = estado.diaSeleccionado,
                        fechasConEntreno = estado.fechasConActividad(),
                        onDiaSeleccionado = viewModel::seleccionarDia
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChipPremium(
                            texto = "Verde: hecho o previsto",
                            colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                            colorTexto = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        ChipPremium(
                            texto = "Chocolate: hoy",
                            colorFondo = MaterialTheme.colorScheme.secondaryContainer,
                            colorTexto = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (estado.cargando) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Cargando entrenos del mes…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            TituloSeccionPremium(
                texto = estado.diaSeleccionado?.let { dia ->
                    "Sesiones del " + dia.dayOfMonth + " de " +
                        dia.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                } ?: "Sesiones del día"
            )
            Spacer(modifier = Modifier.height(8.dp))

            val dia = estado.diaSeleccionado
            val agendaDia = dia?.let { viewModel.diaAgenda(it) }
            if (dia == null || agendaDia == null) {
                EstadoVacioGYM(
                    icono = Icons.Filled.FitnessCenter,
                    titulo = "Elige un día",
                    mensaje = "Toca cualquier día del calendario para ver " +
                        "sus entrenamientos."
                )
            } else if (!agendaDia.tieneActividad) {
                val puedeRegistrar = !dia.isAfter(LocalDate.now())
                EstadoVacioGYM(
                    icono = Icons.Filled.FitnessCenter,
                    titulo = "Día de descanso",
                    mensaje = "No hay sesión hecha ni rutina prevista para " +
                        "este día. Los días con entreno llevan un punto " +
                        "verde en el calendario." +
                        if (puedeRegistrar) {
                            " Si entrenaste y se te olvidó anotarlo, " +
                                "regístralo en este día."
                        } else {
                            ""
                        },
                    textoAccion = if (puedeRegistrar) {
                        "Registrar entreno de este día"
                    } else {
                        null
                    },
                    alPulsarAccion = if (puedeRegistrar) {
                        {
                            alNavegar(
                                "${RutasSegundoNivelGYM.SESIONES}?fecha=$dia"
                            )
                        }
                    } else {
                        null
                    }
                )
            } else {
                // Primero lo hecho de verdad, después lo previsto sin
                // registrar y por último lo importado que no duplique.
                agendaDia.sesionesHechas.forEach { sesion ->
                    TarjetaEntrenoDelDia(
                        nombre = sesion.nombreRutina,
                        grupoMuscular = listOf(
                            "${sesion.serieRealizadas} series",
                            "${sesion.duracionMinutos} min"
                        ).joinToString(" · "),
                        completo = sesion.completo,
                        progreso = if (sesion.completo) 100 else 0,
                        etiqueta = if (sesion.completo) {
                            "Hecha · registrada en la app"
                        } else {
                            "Registrada a medias"
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                agendaDia.previstasSinRegistrar.forEach { rutina ->
                    val esPasado = dia.isBefore(LocalDate.now())
                    TarjetaEntrenoDelDia(
                        nombre = rutina.nombre,
                        grupoMuscular = rutina.descripcion.orEmpty(),
                        completo = false,
                        progreso = 0,
                        etiqueta = when {
                            dia == LocalDate.now() -> "Previsto hoy"
                            esPasado -> "Previsto · sin registrar"
                            else -> "Previsto"
                        },
                        alEntrenar = if (dia == LocalDate.now()) {
                            {
                                alNavegar(
                                    "${RutasSegundoNivelGYM.SESION_ACTIVA}/${rutina.id}"
                                )
                            }
                        } else {
                            null
                        },
                        alRegistrarPasado = if (esPasado) {
                            {
                                alNavegar(
                                    "${RutasSegundoNivelGYM.SESIONES}?fecha=$dia" +
                                        "&nombre=${Uri.encode(rutina.nombre)}"
                                )
                            }
                        } else {
                            null
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                agendaDia.entrenosImportados.forEach { entrenamiento ->
                    TarjetaEntrenoDelDia(
                        nombre = entrenamiento.nombre,
                        grupoMuscular = entrenamiento.grupoMuscular.joinToString(" · "),
                        completo = entrenamiento.completo,
                        progreso = entrenamiento.progresoPorcentaje
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

/**
 * @brief Cabecera con el mes y año y los botones de navegación.
 * @param mes Mes calendario visible.
 * @param onMesAnterior Acción al pulsar la flecha izquierda.
 * @param onMesSiguiente Acción al pulsar la flecha derecha.
 */
@Composable
private fun CabeceraMes(mes: YearMonth, onMesAnterior: () -> Unit, onMesSiguiente: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMesAnterior) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Mes anterior",
                tint = MaterialTheme.colorScheme.secondary
            )
        }
        Text(
            text = mes.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                .replaceFirstChar { it.titlecase() } + " " + mes.year,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        IconButton(onClick = onMesSiguiente) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Mes siguiente",
                tint = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

/**
 * @brief Fila con las abreviaturas de los días de la semana (L, M, X...).
 */
@Composable
private fun FilaDiasSemana() {
    Row(modifier = Modifier.fillMaxWidth()) {
        DIAS_SEMANA.forEach { dia ->
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = dia.getDisplayName(TextStyle.NARROW, Locale.getDefault()).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * @brief Rejilla mensual de días con las sesiones marcadas y el día seleccionado.
 * Construye filas de 7 celdas (una por día de la semana) comenzando por lunes,
 * reservando celdas vacías hasta el primer día del mes.
 * @param mes Mes a dibujar.
 * @param diaSeleccionado Día seleccionado actualmente (o null).
 * @param fechasConEntreno Conjunto de días que contienen al menos un entrenamiento.
 * @param onDiaSeleccionado Callback al pulsar un día concreto.
 */
@Composable
private fun RejillaDias(
    mes: YearMonth,
    diaSeleccionado: LocalDate?,
    fechasConEntreno: Set<LocalDate>,
    onDiaSeleccionado: (LocalDate) -> Unit
) {
    val primerDia = mes.atDay(1)
    val celdasVacias = DIAS_SEMANA.indexOf(primerDia.dayOfWeek)
    val totalDias = mes.lengthOfMonth()

    // Construye la lista de celdas: huecos iniciales + un elemento por día.
    val celdas: List<Int?> = List(celdasVacias) { null } + (1..totalDias).map { it }

    // Agrupa las celdas en semanas de 7 elementos.
    celdas.chunked(7).forEach { semana ->
        Row(modifier = Modifier.fillMaxWidth()) {
            semana.forEach { dia ->
                if (dia == null) {
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    val fecha = mes.atDay(dia)
                    CeldaDia(
                        dia = dia,
                        tieneEntreno = fechasConEntreno.contains(fecha),
                        seleccionado = fecha == diaSeleccionado,
                        esHoy = fecha == LocalDate.now(),
                        onClick = { onDiaSeleccionado(fecha) }
                    )
                }
            }
            // Rellena la última semana incompleta para mantener 7 columnas.
            repeat(7 - semana.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * @brief Celda individual del calendario.
 * @param dia Número del día.
 * @param tieneEntreno Indica si hay sesión programada ese día.
 * @param seleccionado Indica si el día está seleccionado.
 * @param esHoy Indica si el día es la fecha actual.
 * @param onClick Acción al pulsar la celda.
 */
@Composable
private fun RowScope.CeldaDia(
    dia: Int,
    tieneEntreno: Boolean,
    seleccionado: Boolean,
    esHoy: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(2.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .background(
                    when {
                        seleccionado -> MaterialTheme.colorScheme.primary
                        esHoy -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        else -> Color.Transparent
                    },
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = dia.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (seleccionado) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (seleccionado || esHoy) FontWeight.Bold else FontWeight.Normal
                )
                if (tieneEntreno) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                if (seleccionado) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.tertiary,
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

/**
 * @brief Tarjeta con el detalle de un entrenamiento del día.
 * @param nombre Nombre de la sesión.
 * @param grupoMuscular Grupos musculares trabajados.
 * @param completo Indica si la sesión está completada.
 * @param progreso Porcentaje de progreso de la sesión.
 */
@Composable
private fun TarjetaEntrenoDelDia(
    nombre: String,
    grupoMuscular: String,
    completo: Boolean,
    progreso: Int,
    etiqueta: String? = null,
    alEntrenar: (() -> Unit)? = null,
    alRegistrarPasado: (() -> Unit)? = null
) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (completo) Icons.Filled.CheckCircle else Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = if (completo) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = grupoMuscular.ifBlank { "Sin grupo muscular indicado" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                BarraProgresoPremium(
                    progreso = (if (completo) 100 else progreso) / 100f,
                    color = if (completo) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = etiqueta ?: if (completo) "Completada · 100%" else "En progreso · $progreso%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (completo) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (alEntrenar != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = alEntrenar,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Entrenar ahora")
                    }
                }
                if (alRegistrarPasado != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = alRegistrarPasado,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Registrar entreno de ese día")
                    }
                }
            }
        }
    }
}