/**
 * @file ComponentesFechaNutricionGYM.kt
 * @brief Selector del día que se mira y se corrige en Nutrición.
 *
 * Hoy por defecto; con las flechas se va a un día pasado para anotar el
 * agua, la adherencia o la comida que se olvidó, y todo lo que se guarde
 * cae en ese día. Nunca se puede pasar de hoy.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.etiquetaFechaNutricion
import java.time.LocalDate

/**
 * @brief Tarjeta con el día mirado y las flechas para moverlo.
 * @param fecha Día mirado ahora mismo.
 * @param onMover Mueve el día (negativo hacia atrás).
 * @param onHoy Vuelve al día de hoy.
 */
@Composable
internal fun SelectorFechaNutricion(
    fecha: LocalDate,
    onMover: (Long) -> Unit,
    onHoy: () -> Unit
) {
    val hoy = LocalDate.now()
    val esHoy = fecha == hoy
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "Día que estás mirando",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (esHoy) {
                    etiquetaFechaNutricion(fecha, hoy) +
                        ". Con las flechas puedes corregir el agua, las " +
                        "comidas o la adherencia de un día pasado."
                } else {
                    etiquetaFechaNutricion(fecha, hoy) +
                        ". El agua, las comidas y la adherencia que " +
                        "anotes irán a ese día, no a hoy."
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
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("-7 días") }
                OutlinedButton(
                    onClick = { onMover(-1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Día anterior") }
                OutlinedButton(
                    onClick = { onMover(1) },
                    enabled = !esHoy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Día siguiente") }
                Button(
                    onClick = onHoy,
                    enabled = !esHoy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Hoy") }
            }
        }
    }
}
