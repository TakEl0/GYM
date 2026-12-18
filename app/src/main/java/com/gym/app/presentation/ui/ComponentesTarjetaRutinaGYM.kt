/**
 * @file ComponentesTarjetaRutinaGYM.kt
 * @brief Componentes de rutinas: tarjeta de rutina y diálogo de construcción.
 *
 * Tarjeta con días, bloques de ejercicios y acciones de cada rutina, y
 * diálogo para construir automáticamente una rutina PPL. Piezas de la
 * pantalla de Rutinas troceadas por sección, sin cambiar textos ni
 * comportamiento: solo se ha movido código desde PantallaRutinasGYM.kt.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.CatalogoGuiasMaquinaria
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.GuiaMaquina
import com.gym.app.domain.model.Rutina

/** Días de la semana para la construcción de rutinas (1 = lunes ... 7 = domingo). */
private val DIAS_CONSTRUCCION: List<Pair<Int, String>> = listOf(
    1 to "Lunes",
    2 to "Martes",
    3 to "Miércoles",
    4 to "Jueves",
    5 to "Viernes",
    6 to "Sábado"
)

/**
 * @brief Tarjeta con una rutina, sus bloques de series y los días de la semana.
 * @param rutina Rutina a representar.
 * @param ejercicios Catálogo de ejercicios para resolver los nombres de los bloques.
 * @param onEntrenar Acción al pulsar "Entrenar" con el id de la rutina.
 * @param onEditar Acción al pulsar el botón de editar la rutina.
 * @param onDuplicar Acción al pulsar el botón de duplicar la rutina.
 * @param onEliminar Acción al pulsar el botón de eliminar la rutina.
 * @param accionesHabilitadas Falso mientras otra operación (guardar, duplicar,
 * eliminar o construir) está en curso, para no lanzar dos a la vez.
 */
@Composable
internal fun TarjetaRutina(
    rutina: Rutina,
    ejercicios: List<Ejercicio>,
    onEntrenar: (String) -> Unit,
    onEditar: () -> Unit,
    onDuplicar: () -> Unit,
    onEliminar: () -> Unit,
    accionesHabilitadas: Boolean = true
) {
    var guiaVisible by remember { mutableStateOf<GuiaMaquina?>(null) }
    guiaVisible?.let { guia ->
        DialogoGuiaMaquina(guia = guia, onCerrar = { guiaVisible = null })
    }
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rutina.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    rutina.descripcion?.takeIf { it.isNotBlank() }?.let { descripcion ->
                        Text(
                            text = descripcion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.size(8.dp))
                ChipPremium(
                    texto = if (rutina.bloques.size == 1) {
                        "1 bloque"
                    } else {
                        "${rutina.bloques.size} bloques"
                    },
                    colorFondo = MaterialTheme.colorScheme.secondaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FilaDiasRutina(diasSemana = rutina.diasSemana)
            Spacer(modifier = Modifier.height(10.dp))
            // Los bloques se agrupan por ejercicio para mostrar series y repeticiones.
            val bloquesPorEjercicio = rutina.bloques.groupBy { it.ejercicioId }
            bloquesPorEjercicio.forEach { (ejercicioId, bloques) ->
                val nombreEjercicio = ejercicios.firstOrNull { it.id == ejercicioId }?.nombre
                    ?: "Ejercicio del catálogo"
                FilaBloqueEjercicio(
                    nombreEjercicio = nombreEjercicio,
                    bloques = bloques,
                    onVerGuia = {
                        guiaVisible =
                            CatalogoGuiasMaquinaria.paraNombreEjercicio(nombreEjercicio)
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (rutina.bloques.isEmpty()) {
                AvisoPremium(
                    texto = "Esta rutina no tiene ejercicios todavía: edítala " +
                        "para añadirlos antes de entrenar.",
                    tipo = TipoAvisoPremium.INFO
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onEntrenar(rutina.id) },
                    enabled = rutina.bloques.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Entrenar",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onEditar, enabled = accionesHabilitadas) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Editar rutina",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onDuplicar, enabled = accionesHabilitadas) {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = "Duplicar rutina",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onEliminar, enabled = accionesHabilitadas) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Eliminar rutina",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/**
 * @brief Fila de los días de la semana en los que se ejecuta una rutina.
 * @param diasSemana Días de la semana (1 = lunes ... 7 = domingo).
 */
@Composable
private fun FilaDiasRutina(diasSemana: List<Int>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val letras = listOf("L", "M", "X", "J", "V", "S", "D")
        letras.forEachIndexed { indice, letra ->
            val dia = indice + 1
            val activo = diasSemana.contains(dia)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        color = if (activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letra,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (activo) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

/**
 * @brief Fila con el nombre de un ejercicio y el resumen de sus series.
 * @param nombreEjercicio Nombre del ejercicio (resuelto desde el catálogo).
 * @param bloques Bloques de series del ejercicio.
 */
@Composable
private fun FilaBloqueEjercicio(
    nombreEjercicio: String,
    bloques: List<BloqueRutina>,
    onVerGuia: () -> Unit = {}
) {
    val primerBloque = bloques.firstOrNull()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(MaterialTheme.colorScheme.tertiary, CircleShape)
        )
        Spacer(modifier = Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = nombreEjercicio,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (primerBloque != null) {
                Text(
                    text = resumenBloque(bloques = bloques, bloque = primerBloque),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TextButton(onClick = onVerGuia) {
            Text("Guía", color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

/**
 * @brief Compone el resumen legible de los bloques de un ejercicio.
 * @param bloques Bloques de series del ejercicio.
 * @param bloque Primer bloque de referencia para repeticiones y descanso.
 * @return Cadena con series × repeticiones, peso y descanso.
 */
private fun resumenBloque(bloques: List<BloqueRutina>, bloque: BloqueRutina): String {
    val series = bloques.sumOf { it.serie }
    val textoSeries = "$series series × ${bloque.repeticiones} reps"
    val textoPeso = bloque.pesoKg?.let { " · ${it} kg" } ?: ""
    val textoDescanso = " · ${bloque.descansoSegundos}s descanso"
    return textoSeries + textoPeso + textoDescanso
}

/**
 * @brief Diálogo de construcción automática de una rutina PPL por día.
 * @param onConfirmar Acción de confirmación con el día seleccionado.
 * @param onCancelar Acción de cancelación del diálogo.
 */
@Composable
internal fun DialogoConstruirRutina(
    onConfirmar: (diaSemana: Int) -> Unit,
    onCancelar: () -> Unit
) {
    var diaSeleccionado by remember { mutableStateOf(1) }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Construir rutina PPL") },
        text = {
            Column {
                Text(
                    text = "Elige el día para el que quieres construir la rutina " +
                        "PPL con tu maquinaria. El domingo no aparece: queda " +
                        "como descanso.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                DIAS_CONSTRUCCION.forEach { (dia, nombre) ->
                    FilterChip(
                        selected = diaSeleccionado == dia,
                        onClick = { diaSeleccionado = dia },
                        label = { Text(nombre) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(diaSeleccionado) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Construir", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar", color = MaterialTheme.colorScheme.secondary) }
        }
    )
}
