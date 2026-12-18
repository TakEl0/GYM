/**
 * @file PantallaResumenSesionGYM.kt
 * @brief Pantalla de resumen de la sesión de entrenamiento en vivo de la aplicación GYM.
 * Muestra el resultado final de la sesión: icono de éxito, duración, volumen total
 * levantado (Σ kg × reps), número de series realizadas y la estimación de 1RM por
 * ejercicio (promedio Epley/Brzycki), junto con el botón de volver a las rutinas.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.usecase.entrenamiento.EjercicioUnRM
import com.gym.app.domain.usecase.entrenamiento.ResumenSesion
import kotlin.math.roundToInt

/**
 * @brief Pantalla de resumen de la sesión de entrenamiento en vivo.
 *
 * Muestra el [ResumenSesion] calculado al finalizar la sesión: el volumen total
 * levantado (Σ pesoKg × repeticiones), las series realizadas y la estimación de 1RM
 * por ejercicio, además de la duración de la sesión. El botón "Volver a rutinas"
 * ejecuta [alVolver].
 *
 * @param resumen Resumen estadístico de la sesión finalizada.
 * @param duracionMinutos Duración de la sesión en minutos.
 * @param alVolver Acción de navegación de vuelta a las rutinas.
 */
@Composable
fun PantallaResumenSesionGYM(
    resumen: ResumenSesion,
    duracionMinutos: Int,
    alVolver: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
        EncabezadoPantallaPremium(
            titulo = "Resumen",
            subtitulo = "Tu sesión, en números"
        )
        Spacer(modifier = Modifier.height(20.dp))
        TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Sesión completada",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "¡Sesión completada!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                ChipPremium(
                    texto = "Duración: ${formatearDuracion(duracionMinutos)}",
                    colorFondo = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Volumen total levantado en la sesión.
        TarjetaEstadisticaResumen(
            etiqueta = "Volumen total",
            valor = "${formatearKg(resumen.volumenTotalKg)} kg",
            descripcion = "Σ peso × repeticiones de todas las series"
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Series realizadas en la sesión.
        TarjetaEstadisticaResumen(
            etiqueta = "Series realizadas",
            valor = resumen.seriesTotales.toString(),
            descripcion = if (resumen.seriesCalentamiento > 0) {
                "Series efectivas (+${resumen.seriesCalentamiento} de calentamiento aparte)"
            } else {
                "Series efectivas registradas durante la sesión"
            }
        )
        resumen.rpeMedio?.let { rpe ->
            Spacer(modifier = Modifier.height(12.dp))
            TarjetaEstadisticaResumen(
                etiqueta = "RPE medio",
                valor = formatearKg(rpe),
                descripcion = "Esfuerzo percibido medio de las series que lo anotaron"
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        TituloSeccionPremium(texto = "1RM estimado por ejercicio")
        Spacer(modifier = Modifier.height(12.dp))
        if (resumen.ejerciciosConUnRM.isEmpty()) {
            AvisoPremium(
                texto = "Sin estimación de 1RM en esta sesión: se calcula a partir " +
                    "de tus series con peso y repeticiones anotadas.",
                tipo = TipoAvisoPremium.INFO
            )
        } else {
            resumen.ejerciciosConUnRM.forEach { ejercicio ->
                FilaEjercicioUnRM(ejercicio = ejercicio)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = alVolver,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Volver a rutinas", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * @brief Tarjeta genérica de estadística del resumen con etiqueta, valor destacado
 * y descripción complementaria.
 * @param etiqueta Etiqueta de la estadística.
 * @param valor Valor principal de la estadística.
 * @param descripcion Descripción complementaria.
 */
@Composable
private fun TarjetaEstadisticaResumen(
    etiqueta: String,
    valor: String,
    descripcion: String
) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = descripcion,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * @brief Fila con el 1RM estimado de un ejercicio: nombre, mejor serie de la sesión
 * (peso × repeticiones) y la proyección de 1RM con la fórmula Epley/Brzycki.
 * @param ejercicio Estimación de 1RM del ejercicio.
 */
@Composable
private fun FilaEjercicioUnRM(ejercicio: EjercicioUnRM) {
    TarjetaPremium(
        modifier = Modifier.fillMaxWidth(),
        relleno = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // En columna: en fila, el texto largo del 1RM aplastaba el nombre
        // del ejercicio hasta dejarlo ilegible en móvil estrecho.
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = ejercicio.nombre,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "${formatearKg(ejercicio.mejorSeriePesoKg)} kg × " +
                        "${ejercicio.mejorSerieReps} → 1RM ≈ ${formatearKg(ejercicio.estimacionUnRM)} kg",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (ejercicio.esRecordPeso) {
                    Spacer(modifier = Modifier.height(4.dp))
                    ChipPremium(
                        texto = "Récord de peso" +
                            (ejercicio.pesoRecordAnterior?.let {
                                " (antes ${formatearKg(it)} kg)"
                            } ?: ""),
                        colorFondo = MaterialTheme.colorScheme.secondaryContainer,
                        colorTexto = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

/**
 * @brief Formatea la duración de la sesión en lenguaje llano.
 * @param duracionMinutos Duración en minutos.
 * @return Cadena formateada (p. ej. "45 min" o "1 h 15 min").
 */
private fun formatearDuracion(duracionMinutos: Int): String {
    val minutos = duracionMinutos.coerceAtLeast(0)
    return if (minutos < 60) {
        "$minutos min"
    } else {
        val resto = minutos % 60
        if (resto == 0) "${minutos / 60} h" else "${minutos / 60} h $resto min"
    }
}

/**
 * @brief Formatea un peso en kilogramos: entero si no tiene decimales, con un
 * decimal y coma en caso contrario (p. ej. "80" o "112,5").
 * @param valor Peso en kilogramos.
 * @return Cadena formateada del peso.
 */
private fun formatearKg(valor: Double): String {
    val redondeado = (valor * 10.0).roundToInt() / 10.0
    return if (redondeado % 1.0 == 0.0) {
        redondeado.roundToInt().toString()
    } else {
        redondeado.toString().replace('.', ',')
    }
}