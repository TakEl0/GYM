/**
 * @file PantallaEntrenadorGYM.kt
 * @brief Pantalla del entrenador IA: recomendaciones con su dato.
 *
 * Reglas explicables sobre lo registrado, en lenguaje llano. Cada tarjeta
 * enseña el dato real que respalda el consejo. Sin datos suficientes, la
 * pantalla lo dice y pide registrar, sin inventar consejos.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.PrioridadRecomendacion
import com.gym.app.domain.model.RecomendacionEntrenador
import com.gym.app.domain.model.TipoRecomendacionEntrenador
import com.gym.app.presentation.viewmodel.EntrenadorViewModel

/**
 * @brief Pantalla del entrenador IA.
 * @param contenedor Contenedor de dependencias.
 * @param alVolver Acción para volver atrás.
 */
@Composable
fun PantallaEntrenadorGYM(
    contenedor: ContenedorDependencias,
    alVolver: () -> Unit = {}
) {
    val viewModel: EntrenadorViewModel = viewModel { EntrenadorViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Entrenador",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = "Entrenador",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Consejos calculados desde lo que registras: sesiones, " +
                "series, RPE, comidas, agua, peso, técnica y sueño si " +
                "conectaste Health Connect. Cada consejo enseña el dato " +
                "que lo respalda. Sin datos, no invento nada.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (estado.cargando) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
        }

        estado.recomendaciones.forEach { recomendacion ->
            TarjetaRecomendacion(recomendacion)
            Spacer(modifier = Modifier.height(12.dp))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Muse conectado",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (estado.registroExternoDisponible) {
                        "Muse puede registrar tus comidas y entrenos y la " +
                            "app los ve al sincronizar, igual que si los " +
                            "registraras aquí."
                    } else {
                        "Todavía no: cuando exista tu cuenta y la " +
                            "sincronización, Muse podrá registrar tus " +
                            "comidas y entrenos por esa vía y aparecerán " +
                            "aquí igual que si los registraras tú. De " +
                            "momento, todo se registra en la app y se " +
                            "guarda en tu móvil."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = { viewModel.refrescar() }) {
            Text("Volver a analizar")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = alVolver) {
            Text("Volver")
        }
    }
}

/** Tarjeta de una recomendación, con su dato de respaldo bien visible. */
@Composable
private fun TarjetaRecomendacion(recomendacion: RecomendacionEntrenador) {
    val colorContenedor = when (recomendacion.prioridad) {
        PrioridadRecomendacion.ALTA -> MaterialTheme.colorScheme.primaryContainer
        PrioridadRecomendacion.MEDIA -> MaterialTheme.colorScheme.surface
        PrioridadRecomendacion.BAJA -> MaterialTheme.colorScheme.surface
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorContenedor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = etiquetaTipo(recomendacion.tipo),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = recomendacion.titulo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = recomendacion.explicacion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Dato: ${recomendacion.datoRespaldo}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/** Etiqueta corta del tipo de recomendación, en lenguaje llano. */
private fun etiquetaTipo(tipo: TipoRecomendacionEntrenador): String = when (tipo) {
    TipoRecomendacionEntrenador.SUBIR_CARGA -> "SUBIR CARGA"
    TipoRecomendacionEntrenador.ESTANCAMIENTO -> "ESTANCAMIENTO"
    TipoRecomendacionEntrenador.ADHERENCIA -> "DIETA"
    TipoRecomendacionEntrenador.DESCANSO -> "DESCANSO"
    TipoRecomendacionEntrenador.HIDRATACION -> "AGUA"
    TipoRecomendacionEntrenador.TECNICA -> "TÉCNICA"
    TipoRecomendacionEntrenador.EVOLUCION -> "EVOLUCIÓN"
    TipoRecomendacionEntrenador.PROXIMA_SESION -> "PRÓXIMA SESIÓN"
    TipoRecomendacionEntrenador.RECORD -> "RÉCORD"
    TipoRecomendacionEntrenador.SIN_DATOS -> "PARA EMPEZAR"
}
