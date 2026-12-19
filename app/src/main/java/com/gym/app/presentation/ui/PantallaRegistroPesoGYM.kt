/**
 * @file PantallaRegistroPesoGYM.kt
 * @brief Pantalla de registro de peso corporal de la aplicación GYM.
 * Permite al usuario introducir su peso (y opcionalmente el porcentaje de
 * grasa corporal), guardarlo y consultar el historial de mediciones.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.DireccionTendenciaPeso
import com.gym.app.domain.model.RegistroMedidas
import com.gym.app.domain.model.RegistroPeso
import com.gym.app.domain.model.cambiosMedidas
import com.gym.app.domain.model.TendenciaPeso
import com.gym.app.presentation.viewmodel.RegistroPesoViewModel
import java.time.LocalDate

/**
 * @brief Pantalla de registro de peso de GYM.
 * Crea el ViewModel (inyectando el repositorio real desde el contenedor de
 * dependencias) y muestra el formulario de alta junto con el historial
 * de mediciones del usuario, delegando la lógica en la capa de dominio.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
fun PantallaRegistroPesoGYM(contenedor: ContenedorDependencias) {
    val viewModel: RegistroPesoViewModel = viewModel { RegistroPesoViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.cargarHistorial()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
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
                titulo = "Peso",
                subtitulo = "Monitoriza tu recomposición corporal"
            )
            Spacer(modifier = Modifier.height(20.dp))
            TarjetaPesoActual(estado.ultimoRegistro)
            Spacer(modifier = Modifier.height(20.dp))
            TarjetaTendenciaPeso(tendencia = estado.tendencia)
            Spacer(modifier = Modifier.height(20.dp))
            SelectorFechaControl(
                fecha = estado.fechaSeleccionada,
                formatearFecha = viewModel::formatearFecha,
                onMover = viewModel::moverFecha,
                onHoy = viewModel::fechaHoy
            )
            Spacer(modifier = Modifier.height(20.dp))
            TarjetaNuevoRegistro(
                pesoActual = estado.pesoActual,
                grasaActual = estado.grasaActual,
                fechaTexto = viewModel.formatearFecha(estado.fechaSeleccionada),
                yaHayEseDia = viewModel.hayPesoEnFechaSeleccionada(),
                guardando = estado.guardando,
                onPesoChanged = viewModel::actualizarPeso,
                onGrasaChanged = viewModel::actualizarGrasa,
                onGuardar = viewModel::guardarRegistro
            )
            estado.mensajeGuardado?.let { mensaje ->
                Spacer(modifier = Modifier.height(12.dp))
                AvisoPremium(texto = mensaje, tipo = TipoAvisoPremium.EXITO)
            }
            estado.error?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                AvisoPremium(texto = error, tipo = TipoAvisoPremium.ERROR)
            }
            Spacer(modifier = Modifier.height(20.dp))
            TarjetaMedidas(
                historial = estado.historialMedidas,
                fechaTexto = viewModel.formatearFecha(estado.fechaSeleccionada),
                yaHayEseDia = viewModel.hayMedidasEnFechaSeleccionada(),
                guardando = estado.guardando,
                formatearFecha = viewModel::formatearFecha,
                onEliminar = viewModel::eliminarMedidas,
                cintura = estado.cinturaActual,
                pecho = estado.pechoActual,
                brazo = estado.brazoActual,
                muslo = estado.musloActual,
                cadera = estado.caderaActual,
                onMedidaChanged = viewModel::actualizarMedida,
                onGuardar = viewModel::guardarMedidas
            )
            Spacer(modifier = Modifier.height(20.dp))
            TituloSeccionPremium(texto = "Historial")
            Spacer(modifier = Modifier.height(12.dp))
            ListaHistorial(
                historial = estado.historial,
                formatearFecha = viewModel::formatearFecha,
                onEliminar = viewModel::eliminarRegistroPeso
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * @brief Tarjeta con el último peso registrado.
 * @param ultimoRegistro Último registro de peso (puede ser null).
 */
@Composable
private fun TarjetaPesoActual(ultimoRegistro: RegistroPeso?) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MonitorWeight,
                    contentDescription = "Peso actual",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.size(16.dp))
            Column {
                Text(
                    text = "Peso actual",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (ultimoRegistro != null) {
                        formatearKg(ultimoRegistro.pesoKg)
                    } else {
                        "Sin registros"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (ultimoRegistro != null) {
                        "Último registro guardado en este móvil"
                    } else {
                        "Apunta tu primer peso abajo para empezar"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * @brief Tarjeta con el formulario para registrar un nuevo peso.
 * @param pesoActual Texto actual del campo de peso.
 * @param grasaActual Texto actual del campo de grasa corporal.
 * @param onPesoChanged Callback al editar el campo de peso.
 * @param onGrasaChanged Callback al editar el campo de grasa.
 * @param onGuardar Callback al pulsar el botón de guardar.
 */
@Composable
private fun TarjetaNuevoRegistro(
    pesoActual: String,
    grasaActual: String,
    fechaTexto: String,
    yaHayEseDia: Boolean,
    guardando: Boolean,
    onPesoChanged: (String) -> Unit,
    onGrasaChanged: (String) -> Unit,
    onGuardar: () -> Unit
) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Peso del $fechaTexto",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            if (yaHayEseDia) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ya hay un peso ese día: guardar lo corrige, " +
                        "no crea otro registro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = pesoActual,
                onValueChange = onPesoChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Peso (kg)") },
                placeholder = { Text("Ej. 81,5") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                colors = coloresCampoTexto()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = grasaActual,
                onValueChange = onGrasaChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Grasa corporal (%) — opcional") },
                placeholder = { Text("Ej. 17,8") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                colors = coloresCampoTexto()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onGuardar,
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (yaHayEseDia) {
                        "Corregir peso del $fechaTexto"
                    } else {
                        "Guardar peso del $fechaTexto"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * @brief Devuelve los colores personalizados de los campos de texto.
 * Ajusta el tema oscuro azulado a los campos de entrada del formulario.
 * @return Objeto TextFieldColors con los colores del tema.
 */
@Composable
private fun coloresCampoTexto(): androidx.compose.material3.TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedLabelColor = MaterialTheme.colorScheme.secondary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary
    )

/**
 * @brief Lista del historial de registros de peso.
 * @param historial Registros ordenados del más reciente al más antiguo.
 * @param formatearFecha Función que formatea una fecha para la UI.
 */
@Composable
private fun ListaHistorial(
    historial: List<RegistroPeso>,
    formatearFecha: (java.time.LocalDate) -> String,
    onEliminar: (RegistroPeso) -> Unit
) {
    if (historial.isEmpty()) {
        EstadoVacioGYM(
            icono = Icons.Filled.MonitorWeight,
            titulo = "Aún no hay registros de peso",
            mensaje = "Apunta tu peso de hoy arriba y aquí verás tu evolución " +
                "con gráfica y tendencia."
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        historial.forEach { registro ->
            FilaHistorial(registro = registro, formatearFecha = formatearFecha, onEliminar = onEliminar)
        }
    }
}

/**
 * @brief Fila individual del historial de peso.
 * @param registro Registro de peso a mostrar.
 * @param formatearFecha Función que formatea la fecha del registro.
 */
@Composable
private fun FilaHistorial(
    registro: RegistroPeso,
    formatearFecha: (java.time.LocalDate) -> String,
    onEliminar: (RegistroPeso) -> Unit
) {
    var confirmarBorrado by remember(registro.fecha) { mutableStateOf(false) }
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = formatearKg(registro.pesoKg),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatearFecha(registro.fecha),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            registro.grasaCorporalPorcentaje?.let { grasa ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.TrendingUp,
                        contentDescription = "Grasa corporal",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = formatearGrasa(grasa),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    if (confirmarBorrado) {
                        onEliminar(registro)
                    } else {
                        confirmarBorrado = true
                    }
                }
            ) {
                Text(if (confirmarBorrado) "¿Seguro? Eliminar" else "Eliminar")
            }
        }
    }
}

/** @brief Formatea la grasa corporal con un decimal y coma. */
private fun formatearGrasa(grasa: Double): String =
    String.format(java.util.Locale("es", "ES"), "%.1f%% grasa", grasa)

/**
 * @brief Selector de fecha del control: hoy por defecto, flechas para
 * anotar un día pasado que se te olvidó y botón para volver a hoy.
 * Nunca deja pasar de hoy.
 */
@Composable
private fun SelectorFechaControl(
    fecha: LocalDate,
    formatearFecha: (LocalDate) -> String,
    onMover: (Long) -> Unit,
    onHoy: () -> Unit
) {
    val esHoy = fecha == LocalDate.now()
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Fecha del control",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (esHoy) {
                    "Hoy, ${formatearFecha(fecha)}. Con las flechas puedes " +
                        "anotar el peso o las medidas de un día pasado."
                } else {
                    formatearFecha(fecha) + ". El peso y las medidas que " +
                        "guardes irán a ese día."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onMover(-7) },
                    modifier = Modifier.weight(1f)
                ) { Text("-7 días") }
                OutlinedButton(
                    onClick = { onMover(-1) },
                    modifier = Modifier.weight(1f)
                ) { Text("Día anterior") }
                OutlinedButton(
                    onClick = { onMover(1) },
                    enabled = !esHoy,
                    modifier = Modifier.weight(1f)
                ) { Text("Día siguiente") }
                Button(
                    onClick = onHoy,
                    enabled = !esHoy,
                    modifier = Modifier.weight(1f)
                ) { Text("Hoy") }
            }
        }
    }
}
/**
 * @brief Tarjeta con la gráfica y la tendencia del peso corporal.
 *
 * Dibuja la evolución completa guardada en local (línea con un punto por
 * registro, eje horizontal proporcional a las fechas) y resume el cambio
 * total, el de los últimos 30 días y la media de los últimos 7 días, que
 * suaviza las variaciones diarias de agua y comida. Con menos de dos
 * registros muestra un estado vacío claro en lugar de una gráfica falsa.
 *
 * @param tendencia Resumen ya calculado por el ViewModel desde el historial.
 */
@Composable
private fun TarjetaTendenciaPeso(tendencia: TendenciaPeso) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Tendencia",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))

            if (!tendencia.hayGrafica) {
                Text(
                    text = "Registra tu peso al menos dos días para ver la gráfica " +
                        "y la tendencia.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            val textoDireccion = when (tendencia.direccion) {
                DireccionTendenciaPeso.SUBE -> "Subiendo"
                DireccionTendenciaPeso.BAJA -> "Bajando"
                DireccionTendenciaPeso.ESTABLE -> "Estable"
                DireccionTendenciaPeso.SIN_DATOS -> "Sin datos suficientes"
            }
            Text(
                text = "$textoDireccion · entre ${formatearKg(tendencia.pesoMinimoKg)} " +
                    "y ${formatearKg(tendencia.pesoMaximoKg)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            GraficaPeso(tendencia = tendencia)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatoTendencia(
                    etiqueta = "Cambio total",
                    valor = formatearCambioKg(tendencia.cambioTotalKg),
                    modifier = Modifier.weight(1f)
                )
                DatoTendencia(
                    etiqueta = "Últimos 30 días",
                    valor = formatearCambioKg(tendencia.cambioUltimos30DiasKg),
                    modifier = Modifier.weight(1f)
                )
                DatoTendencia(
                    etiqueta = "Media 7 días",
                    valor = formatearKg(tendencia.mediaUltimos7DiasKg),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * @brief Gráfica de línea del historial de peso dibujada con Canvas.
 *
 * El eje horizontal es proporcional a las fechas (no al número de
 * registros) y el vertical deja un margen sobre el mínimo y el máximo para
 * que la línea no toque los bordes. El último registro se marca con un
 * punto mayor.
 *
 * @param tendencia Tendencia con los registros ordenados por fecha.
 */
@Composable
private fun GraficaPeso(tendencia: TendenciaPeso) {
    val registros = tendencia.registros
    val colorLinea = MaterialTheme.colorScheme.tertiary
    val colorRejilla = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        val minimo = tendencia.pesoMinimoKg ?: return@Canvas
        val maximo = tendencia.pesoMaximoKg ?: return@Canvas
        val margen = maxOf((maximo - minimo) * 0.15, 0.5)
        val suelo = minimo - margen
        val techo = maximo + margen
        val rangoPeso = (techo - suelo).coerceAtLeast(0.1)

        val primeraFecha = registros.first().fecha
        val diasTotales = java.time.temporal.ChronoUnit.DAYS
            .between(primeraFecha, registros.last().fecha)
            .coerceAtLeast(1)

        fun punto(registro: RegistroPeso): Offset {
            val dias = java.time.temporal.ChronoUnit.DAYS
                .between(primeraFecha, registro.fecha)
            val x = size.width * (dias.toFloat() / diasTotales.toFloat())
            val fraccionY = ((registro.pesoKg - suelo) / rangoPeso).toFloat()
            val y = size.height * (1f - fraccionY)
            return Offset(x, y)
        }

        // Rejilla horizontal en el peso mínimo y máximo del historial.
        listOf(minimo, maximo).forEach { peso ->
            val fraccionY = ((peso - suelo) / rangoPeso).toFloat()
            val y = size.height * (1f - fraccionY)
            drawLine(
                color = colorRejilla,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
        }

        val puntos = registros.map { punto(it) }
        for (i in 0 until puntos.size - 1) {
            drawLine(
                color = colorLinea,
                start = puntos[i],
                end = puntos[i + 1],
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
        puntos.forEachIndexed { indice, centro ->
            drawCircle(
                color = colorLinea,
                radius = if (indice == puntos.lastIndex) 7f else 4f,
                center = centro
            )
        }
    }
}

/**
 * @brief Dato resumido de la tendencia (etiqueta y valor) en su cajita.
 * @param etiqueta Nombre visible del dato.
 * @param valor Valor ya formateado, o "—" si no se puede calcular.
 * @param modifier Modificador de disposición (peso dentro de la fila).
 */
@Composable
private fun DatoTendencia(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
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

/**
 * @brief Formatea un peso en kg con un decimal y coma decimal.
 * @param pesoKg Peso a formatear, o null si no hay dato.
 * @return Texto como "81,5 kg", o "—" si no hay dato.
 */
private fun formatearKg(pesoKg: Double?): String =
    if (pesoKg == null) {
        "—"
    } else {
        String.format(java.util.Locale("es", "ES"), "%.1f kg", pesoKg)
    }

/**
 * @brief Formatea un cambio de peso con signo y un decimal.
 * @param cambioKg Cambio en kg (positivo si sube), o null si no hay dato.
 * @return Texto como "-1,5 kg" o "+0,8 kg", o "—" si no hay dato.
 */
private fun formatearCambioKg(cambioKg: Double?): String =
    if (cambioKg == null) {
        "—"
    } else {
        String.format(java.util.Locale("es", "ES"), "%+.1f kg", cambioKg)
    }


/**
 * @brief Tarjeta premium de medidas corporales: campos en cm, guardado de
 * hoy y resumen del último control con su cambio de cintura.
 * @param historial Controles de medidas guardados, del más reciente al antiguo.
 * @param cintura Texto del campo cintura.
 * @param pecho Texto del campo pecho.
 * @param brazo Texto del campo brazo.
 * @param muslo Texto del campo muslo.
 * @param cadera Texto del campo cadera.
 * @param onMedidaChanged Callback al editar una medida (campo, valor).
 * @param onGuardar Callback al pulsar guardar medidas.
 */
@Composable
private fun TarjetaMedidas(
    historial: List<RegistroMedidas>,
    fechaTexto: String,
    yaHayEseDia: Boolean,
    guardando: Boolean,
    formatearFecha: (LocalDate) -> String,
    onEliminar: (LocalDate) -> Unit,
    cintura: String,
    pecho: String,
    brazo: String,
    muslo: String,
    cadera: String,
    onMedidaChanged: (String, String) -> Unit,
    onGuardar: () -> Unit
) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Medidas del $fechaTexto (cm)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            if (yaHayEseDia) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ya hay medidas ese día: guardar las corrige, " +
                        "no crea otro control.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoMedida("Cintura", cintura, Modifier.weight(1f)) {
                    onMedidaChanged("cintura", it)
                }
                CampoMedida("Pecho", pecho, Modifier.weight(1f)) {
                    onMedidaChanged("pecho", it)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoMedida("Brazo", brazo, Modifier.weight(1f)) {
                    onMedidaChanged("brazo", it)
                }
                CampoMedida("Muslo", muslo, Modifier.weight(1f)) {
                    onMedidaChanged("muslo", it)
                }
                CampoMedida("Cadera", cadera, Modifier.weight(1f)) {
                    onMedidaChanged("cadera", it)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onGuardar,
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (yaHayEseDia) {
                        "Corregir medidas del $fechaTexto"
                    } else {
                        "Guardar medidas del $fechaTexto"
                    }
                )
            }
            if (historial.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                val ultimo = historial.first()
                Text(
                    text = "Último control (${formatearFecha(ultimo.fecha)}): " +
                        textoMedidas(ultimo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                cambiosMedidas(historial).forEach { cambio ->
                    Text(
                        text = "Cambio de ${cambio.nombre.lowercase()}: " +
                            formatearCambioCm(cambio.cambioCm),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Controles guardados (${historial.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                historial.forEach { control ->
                    FilaControlMedidas(
                        control = control,
                        formatearFecha = formatearFecha,
                        onEliminar = onEliminar
                    )
                }
            }
        }
    }
}

/** @brief Texto con las medidas informadas de un control, en cm. */
private fun textoMedidas(control: RegistroMedidas): String =
    listOfNotNull(
        control.cinturaCm?.let { "cintura ${formatearCm(it)}" },
        control.pechoCm?.let { "pecho ${formatearCm(it)}" },
        control.brazoCm?.let { "brazo ${formatearCm(it)}" },
        control.musloCm?.let { "muslo ${formatearCm(it)}" },
        control.caderaCm?.let { "cadera ${formatearCm(it)}" }
    ).joinToString(" · ")

/**
 * @brief Fila de un control de medidas con su fecha y borrado en dos
 * toques, para que un control mal anotado no cuente en los cambios.
 */
@Composable
private fun FilaControlMedidas(
    control: RegistroMedidas,
    formatearFecha: (LocalDate) -> String,
    onEliminar: (LocalDate) -> Unit
) {
    var confirmarBorrado by remember(control.fecha) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatearFecha(control.fecha),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = textoMedidas(control),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        OutlinedButton(
            onClick = {
                if (confirmarBorrado) {
                    onEliminar(control.fecha)
                } else {
                    confirmarBorrado = true
                }
            }
        ) {
            Text(if (confirmarBorrado) "¿Seguro? Eliminar" else "Eliminar")
        }
    }
}

/**
 * @brief Campo numérico de una medida corporal en centímetros.
 * @param etiqueta Nombre visible de la medida.
 * @param valor Texto actual del campo.
 * @param modifier Modificador de disposición (peso dentro de la fila).
 * @param onChanged Callback al editar el campo.
 */
@Composable
private fun CampoMedida(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
    onChanged: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onChanged,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

/** @brief Formatea una medida en cm con un decimal. */
private fun formatearCm(valor: Double): String =
    String.format(java.util.Locale.getDefault(), "%.1f cm", valor)

/** @brief Formatea un cambio de medida en cm con signo y un decimal. */
private fun formatearCambioCm(cambio: Double): String =
    String.format(java.util.Locale.getDefault(), "%+.1f cm", cambio)
