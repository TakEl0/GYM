/**
 * @file ComponentesRutinasGYM.kt
 * @brief Componentes de rutinas: cabecera, calculadora de 1RM y estado vacío.
 *
 * Piezas de la pantalla de Rutinas troceadas por sección, sin cambiar
 * textos ni comportamiento: solo se ha movido código desde
 * PantallaRutinasGYM.kt.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * @brief Calculadora de 1RM con campos de peso y repeticiones.
 * @param onCalcular Acción de cálculo con el peso y las repeticiones.
 * @param resultado Estimación del 1RM calculada (null si aún no hay resultado).
 */
@Composable
internal fun CalculadoraUnRM(
    onCalcular: (pesoKg: Double, repeticiones: Int) -> Unit,
    resultado: Double?
) {
    var peso by remember { mutableStateOf("") }
    var repeticiones by remember { mutableStateOf("") }
    // Entradas con las que se calculó: si cambian, el resultado anterior
    // deja de mostrarse para no enseñar un 1RM que ya no corresponde.
    var entradasCalculadas by remember { mutableStateOf<Pair<String, String>?>(null) }
    val pesoValor = peso.replace(',', '.').toDoubleOrNull()
    val repeticionesValor = repeticiones.toIntOrNull()
    val puedeCalcular = pesoValor != null && pesoValor > 0.0 &&
        repeticionesValor != null && repeticionesValor in 1..35

    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Calculadora de 1RM",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Promedio de las fórmulas de Epley y Brzycki",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = peso,
                    // Coma o punto decimal: sin la coma, «80,5» se convertía en 805.
                    onValueChange = {
                        peso = it.filter { caracter ->
                            caracter.isDigit() || caracter == '.' || caracter == ','
                        }
                    },
                    label = { Text("Peso (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repeticiones,
                    onValueChange = { repeticiones = it.filter { caracter -> caracter.isDigit() } },
                    label = { Text("Repeticiones") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (!puedeCalcular) {
                Text(
                    text = "Escribe un peso mayor que 0 y entre 1 y 35 repeticiones " +
                        "para poder calcular.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    entradasCalculadas = peso to repeticiones
                    onCalcular(pesoValor ?: 0.0, repeticionesValor ?: 0)
                },
                enabled = puedeCalcular,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Calcular 1RM",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            resultado?.takeIf { entradasCalculadas == (peso to repeticiones) }?.let { valor ->
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tu 1RM estimado",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(valor * 10).roundToInt() / 10.0} kg",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

/**
 * @brief Estado vacío mostrado cuando no hay rutinas configuradas.
 */
@Composable
internal fun EstadoVacioRutinas() {
    TarjetaPremium(
        modifier = Modifier.fillMaxWidth(),
        relleno = PaddingValues(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Todavía no tienes rutinas",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pulsa el botón + (o «Nueva», arriba) para crear tu primera " +
                        "rutina a mano, importar el PDF de tu entrenador o " +
                        "construir la PPL automática del día.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
