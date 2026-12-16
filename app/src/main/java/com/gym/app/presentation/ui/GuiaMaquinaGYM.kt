/**
 * @file GuiaMaquinaGYM.kt
 * @brief Diálogo con la guía propia de una máquina, consultable sin conexión.
 *
 * Se usa desde la pantalla de Gimnasio, desde la rutina y desde el entreno
 * en vivo: un toque en «Guía» y se ven ajustes, técnica, músculos que
 * trabaja y errores típicos, en lenguaje llano. El contenido vive en
 * [CatalogoGuiasMaquinaria], así que funciona sin conexión.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.GuiaMaquina

/**
 * @brief Diálogo con la guía completa de una máquina.
 * @param guia Guía a mostrar.
 * @param onCerrar Acción de cierre del diálogo.
 */
@Composable
fun DialogoGuiaMaquina(guia: GuiaMaquina, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Column {
                Text(
                    text = guia.titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Guía sin conexión · ${guia.musculos.joinToString(" · ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SeccionGuia(titulo = "Ajustes antes de empezar", puntos = guia.ajustes)
                SeccionGuia(titulo = "Técnica", puntos = guia.tecnica)
                SeccionGuia(titulo = "Errores típicos", puntos = guia.errores)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Seguridad",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = guia.seguridad,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) {
                Text("Cerrar", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

/**
 * @brief Sección de la guía con su título y sus puntos en viñetas.
 * @param titulo Título de la sección.
 * @param puntos Puntos de la sección, uno por viñeta.
 */
@Composable
private fun SeccionGuia(titulo: String, puntos: List<String>) {
    if (puntos.isEmpty()) return
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = titulo,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.Bold
    )
    puntos.forEach { punto ->
        Text(
            text = "•  $punto",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
