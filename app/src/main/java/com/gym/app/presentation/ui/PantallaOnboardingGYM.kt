/**
 * @file PantallaOnboardingGYM.kt
 * @brief Onboarding corto de primera vez: objetivo, nivel y equipamiento.
 *
 * Tres preguntas de un toque y a entrenar. Se puede saltar en cualquier
 * momento y nunca se muestra a quien ya tiene datos (eso lo decide
 * [com.gym.app.domain.model.PreferenciasGYM.debeMostrarOnboarding]).
 * Lo elegido se guarda en local y sirve para orientar la app; no crea
 * rutinas ni datos de ejemplo.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.EquipamientoOnboarding
import com.gym.app.domain.model.NivelOnboarding
import com.gym.app.domain.model.ObjetivoOnboarding

/**
 * @brief Pantalla de onboarding de primera vez.
 * @param alTerminar Recibe lo elegido (puede ser todo null si se salta).
 */
@Composable
fun PantallaOnboardingGYM(
    alTerminar: (
        objetivo: ObjetivoOnboarding?,
        nivel: NivelOnboarding?,
        equipamiento: EquipamientoOnboarding?
    ) -> Unit
) {
    var objetivo by remember { mutableStateOf<ObjetivoOnboarding?>(null) }
    var nivel by remember { mutableStateOf<NivelOnboarding?>(null) }
    var equipamiento by remember { mutableStateOf<EquipamientoOnboarding?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Vamos a dejarlo a tu manera",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Tres preguntas rápidas y a entrenar. " +
                "Todo se guarda en tu móvil.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PreguntaOnboarding(titulo = "¿Qué buscas?") {
            ObjetivoOnboarding.entries.forEach { opcion ->
                FilterChip(
                    selected = objetivo == opcion,
                    onClick = { objetivo = opcion },
                    label = { Text(opcion.nombreVisible) }
                )
            }
        }

        PreguntaOnboarding(titulo = "¿Cómo de rodado estás?") {
            NivelOnboarding.entries.forEach { opcion ->
                FilterChip(
                    selected = nivel == opcion,
                    onClick = { nivel = opcion },
                    label = { Text(opcion.nombreVisible) }
                )
            }
        }

        PreguntaOnboarding(titulo = "¿Dónde entrenas?") {
            EquipamientoOnboarding.entries.forEach { opcion ->
                FilterChip(
                    selected = equipamiento == opcion,
                    onClick = { equipamiento = opcion },
                    label = { Text(opcion.nombreVisible) }
                )
            }
        }

        Button(
            onClick = { alTerminar(objetivo, nivel, equipamiento) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Empezar")
        }
        TextButton(
            onClick = { alTerminar(null, null, null) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Saltar por ahora", color = MaterialTheme.colorScheme.secondary)
        }
    }
}

/** Bloque de una pregunta del onboarding con sus opciones en columna. */
@Composable
private fun PreguntaOnboarding(
    titulo: String,
    opciones: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        opciones()
    }
}
