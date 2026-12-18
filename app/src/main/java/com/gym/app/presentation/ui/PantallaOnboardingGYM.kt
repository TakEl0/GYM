/**
 * @file PantallaOnboardingGYM.kt
 * @brief Onboarding corto de primera vez: objetivo, nivel y equipamiento.
 *
 * Tres preguntas de un toque y a entrenar, con el acabado premium del
 * resto de la app: cabecera de marca, barra de progreso de respuestas,
 * tarjetas por pregunta y opciones grandes con la elegida marcada en
 * claro. Se puede saltar en cualquier momento y nunca se muestra a quien
 * ya tiene datos (eso lo decide
 * [com.gym.app.domain.model.PreferenciasGYM.debeMostrarOnboarding]).
 * Lo elegido se guarda en local y sirve para orientar la app; no crea
 * rutinas ni datos de ejemplo.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.EquipamientoOnboarding
import com.gym.app.domain.model.NivelOnboarding
import com.gym.app.domain.model.ObjetivoOnboarding

/**
 * @brief Cuántas de las tres preguntas están respondidas.
 * @param objetivo Objetivo elegido, si lo hay.
 * @param nivel Nivel elegido, si lo hay.
 * @param equipamiento Equipamiento elegido, si lo hay.
 * @return Número de respuestas entre 0 y 3.
 */
internal fun respondidasOnboarding(
    objetivo: ObjetivoOnboarding?,
    nivel: NivelOnboarding?,
    equipamiento: EquipamientoOnboarding?
): Int = listOf(objetivo, nivel, equipamiento).count { it != null }

/**
 * @brief Fracción de progreso del onboarding para la barra premium.
 * @param respondidas Preguntas respondidas.
 * @return Fracción entre 0 y 1, acotada aunque llegue un valor raro.
 */
internal fun progresoOnboarding(respondidas: Int): Float =
    (respondidas / 3f).coerceIn(0f, 1f)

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
    ) -> Unit,
    guardando: Boolean = false,
    error: String? = null
) {
    var objetivo by remember { mutableStateOf<ObjetivoOnboarding?>(null) }
    var nivel by remember { mutableStateOf<NivelOnboarding?>(null) }
    var equipamiento by remember { mutableStateOf<EquipamientoOnboarding?>(null) }
    val respondidas = respondidasOnboarding(objetivo, nivel, equipamiento)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        CabeceraMarcaMMG()
        TituloPantallaPremium(
            titulo = "Vamos a dejarlo a tu manera",
            subtitulo = "Tres preguntas rápidas y a entrenar. " +
                "Todo se guarda en tu móvil."
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BarraProgresoPremium(progreso = progresoOnboarding(respondidas))
            Text(
                text = if (respondidas == 3) {
                    "Las 3 respondidas. Pulsa Empezar y a entrenar."
                } else {
                    "$respondidas de 3 respondidas"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }

        PreguntaOnboarding(titulo = "¿Qué buscas?") {
            ObjetivoOnboarding.entries.forEach { opcion ->
                OpcionOnboarding(
                    texto = opcion.nombreVisible,
                    seleccionada = objetivo == opcion,
                    onClick = { objetivo = opcion }
                )
            }
        }

        PreguntaOnboarding(titulo = "¿Cómo de rodado estás?") {
            NivelOnboarding.entries.forEach { opcion ->
                OpcionOnboarding(
                    texto = opcion.nombreVisible,
                    seleccionada = nivel == opcion,
                    onClick = { nivel = opcion }
                )
            }
        }

        PreguntaOnboarding(titulo = "¿Dónde entrenas?") {
            EquipamientoOnboarding.entries.forEach { opcion ->
                OpcionOnboarding(
                    texto = opcion.nombreVisible,
                    seleccionada = equipamiento == opcion,
                    onClick = { equipamiento = opcion }
                )
            }
        }

        if (respondidas == 3) {
            AvisoPremium(
                texto = "Listo: ${objetivo?.nombreVisible}, " +
                    "${nivel?.nombreVisible?.lowercase()} y " +
                    "${equipamiento?.nombreVisible?.lowercase()}.",
                tipo = TipoAvisoPremium.EXITO
            )
        }

        if (!error.isNullOrBlank()) {
            AvisoPremium(texto = error, tipo = TipoAvisoPremium.ERROR)
        }
        Button(
            onClick = { alTerminar(objetivo, nivel, equipamiento) },
            enabled = !guardando,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = if (guardando) "Guardando…" else "Empezar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        TextButton(
            onClick = { alTerminar(null, null, null) },
            enabled = !guardando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Saltar por ahora", color = MaterialTheme.colorScheme.secondary)
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/** Tarjeta premium de una pregunta con sus opciones en columna. */
@Composable
private fun PreguntaOnboarding(
    titulo: String,
    opciones: @Composable () -> Unit
) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TituloSeccionPremium(texto = titulo)
            opciones()
        }
    }
}

/**
 * Opción grande y tocable del onboarding: la elegida se marca con fondo
 * de la paleta, icono de confirmación y texto en negrita, para que la
 * respuesta al toque se vea sin dudar.
 */
@Composable
private fun OpcionOnboarding(
    texto: String,
    seleccionada: Boolean,
    onClick: () -> Unit
) {
    val fondo = if (seleccionada) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val tinta = if (seleccionada) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (seleccionada) {
                Icons.Filled.CheckCircle
            } else {
                Icons.Filled.RadioButtonUnchecked
            },
            contentDescription = if (seleccionada) "Elegida" else null,
            tint = tinta,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyLarge,
            color = tinta,
            fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium
        )
    }
}
