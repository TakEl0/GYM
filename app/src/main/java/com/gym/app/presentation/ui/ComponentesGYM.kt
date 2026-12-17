/**
 * @file ComponentesGYM.kt
 * @brief Componentes visuales compartidos de la aplicación GYM.
 *
 * De momento, el estado vacío cuidado que usan las pantallas principales
 * cuando aún no hay datos: icono, título en lenguaje llano, explicación de
 * qué hacer y, si aplica, botón de acción. Sin datos de ejemplo.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * @brief Estado vacío de una pantalla sin datos todavía.
 * @param icono Icono representativo de la sección.
 * @param titulo Título corto, en lenguaje llano.
 * @param mensaje Qué puede hacer el usuario para empezar.
 * @param textoAccion Texto del botón, o null si no hay acción directa.
 * @param alPulsarAccion Acción del botón.
 * @param modifier Modificador de la tarjeta.
 */
@Composable
fun EstadoVacioGYM(
    icono: ImageVector,
    titulo: String,
    mensaje: String,
    textoAccion: String? = null,
    alPulsarAccion: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (textoAccion != null && alPulsarAccion != null) {
                Button(onClick = alPulsarAccion) {
                    Text(textoAccion)
                }
            }
        }
    }
}
