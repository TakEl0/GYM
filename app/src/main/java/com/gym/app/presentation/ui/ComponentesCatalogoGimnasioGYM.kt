/**
 * @file ComponentesCatalogoGimnasioGYM.kt
 * @brief Componentes de gimnasio: importar catálogo y ejercicios alternativos.
 *
 * Diálogo de importación de maquinaria desde el catálogo y diálogo de
 * alternativas cuando una máquina no está disponible. Piezas de la
 * pantalla de Gimnasio troceadas por sección, sin cambiar textos ni
 * comportamiento: solo se ha movido código desde PantallaGimnasioGYM.kt.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.gym.app.domain.model.CatalogoMaquinaria

/**
 * @brief Diálogo de importación de maquinaria desde el [CatalogoMaquinaria].
 *
 * Muestra las máquinas del catálogo agrupadas por familia muscular, con un campo
 * de búsqueda y casillas de verificación. Las máquinas ya importadas se muestran
 * marcadas y deshabilitadas para evitar duplicados.
 *
 * @param maquinasExistentes Identificadores de máquinas ya registradas en el gimnasio.
 * @param onConfirmar Acción de confirmación con los identificadores seleccionados.
 * @param onCancelar Acción de cancelación del diálogo.
 */
@Composable
internal fun DialogoImportarCatalogo(
    maquinasExistentes: List<String>,
    onConfirmar: (idsSeleccionados: List<String>) -> Unit,
    onCancelar: () -> Unit
) {
    var busqueda by remember { mutableStateOf("") }
    val seleccionadas = remember { mutableStateOf(setOf<String>()) }
    val familias = remember { CatalogoMaquinaria.agruparPorFamilia() }

    val filtradas = remember(busqueda) {
        if (busqueda.isBlank()) {
            familias
        } else {
            val termino = busqueda.trim().lowercase()
            familias.mapValues { (_, lista) ->
                lista.filter { entrada ->
                    entrada.nombre.lowercase().contains(termino) ||
                        entrada.grupoMuscular.any { it.lowercase().contains(termino) } ||
                        entrada.marca?.lowercase()?.contains(termino) == true ||
                        entrada.modelo?.lowercase()?.contains(termino) == true
                }
            }.filterValues { it.isNotEmpty() }
        }
    }

    AlertDialog(
        onDismissRequest = onCancelar,
        shape = RoundedCornerShape(RadioTarjetaPremium),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Importar maquinaria",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                Text(
                    text = "Selecciona las máquinas de tu gimnasio desde el catálogo real de " +
                        "Fitness Park (Technogym, Hammer Strength, gym80, Eleiko). Las ya " +
                        "importadas aparecen marcadas y no pueden duplicarse.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    label = { Text("Buscar máquina o grupo muscular") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (filtradas.isEmpty()) {
                    AvisoPremium(
                        texto = "Ninguna máquina coincide con «${busqueda.trim()}». " +
                            "Prueba con otra palabra o borra la búsqueda.",
                        tipo = TipoAvisoPremium.INFO
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    filtradas.forEach { (familia, maquinasFamilia) ->
                        item(key = "cabecera-$familia") {
                            Text(
                                text = familia,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        items(maquinasFamilia, key = { "maquina-${it.id}" }) { entrada ->
                            FilaCatalogo(
                                entrada = entrada,
                                yaImportada = entrada.id in maquinasExistentes,
                                seleccionada = entrada.id in seleccionadas.value,
                                onSeleccion = { seleccion ->
                                    seleccionadas.value = if (seleccion) {
                                        seleccionadas.value + entrada.id
                                    } else {
                                        seleccionadas.value - entrada.id
                                    }
                                }
                            )
                        }
                        item(key = "divisor-$familia") {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(seleccionadas.value.toList()) },
                enabled = seleccionadas.value.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Importar (${seleccionadas.value.size})",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (seleccionadas.value.isEmpty()) {
                    Text(
                        text = "Marca al menos una máquina para importar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onCancelar) { Text("Cancelar", color = MaterialTheme.colorScheme.secondary) }
            }
        }
    )
}

/**
 * @brief Fila del catálogo con la casilla de verificación de selección.
 * @param entrada Máquina del catálogo representada.
 * @param yaImportada Indica si la máquina ya está registrada (no seleccionable).
 * @param seleccionada Indica si la casilla está marcada en la selección actual.
 * @param onSeleccion Callback de cambio de selección (con el nuevo estado).
 */
@Composable
private fun FilaCatalogo(
    entrada: CatalogoMaquinaria.EntradaCatalogo,
    yaImportada: Boolean,
    seleccionada: Boolean,
    onSeleccion: (Boolean) -> Unit
) {
    val colorFila = if (yaImportada) MaterialTheme.colorScheme.onSurfaceVariant
    else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !yaImportada) { onSeleccion(!seleccionada) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = seleccionada || yaImportada,
            onCheckedChange = { if (!yaImportada) onSeleccion(it) },
            enabled = !yaImportada,
            colors = androidx.compose.material3.CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary
            )
        )
        Spacer(modifier = Modifier.size(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entrada.nombre,
                style = MaterialTheme.typography.bodyMedium,
                color = colorFila,
                fontWeight = if (yaImportada) FontWeight.Normal else FontWeight.Medium
            )
            // Línea secundaria con la marca y el modelo de la máquina cuando existen.
            val marcaModelo = listOfNotNull(entrada.marca, entrada.modelo)
                .joinToString(" · ")
                .takeIf { it.isNotBlank() }
            if (marcaModelo != null) {
                Text(
                    text = marcaModelo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = entrada.grupoMuscular.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (yaImportada) {
            ChipPremium(
                texto = "Importada",
                colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                colorTexto = MaterialTheme.colorScheme.onTertiaryContainer,
                icono = Icons.Filled.Check
            )
        }
    }
}

/**
 * @brief Diálogo con los ejercicios alternativos sugeridos para una máquina.
 * @param alternativas Ejercicios alternativos encontrados.
 * @param consultando Indica si la consulta está en curso.
 * @param onCerrar Acción de cierre del diálogo.
 */
@Composable
internal fun DialogoAlternativas(
    alternativas: List<com.gym.app.domain.model.Ejercicio>,
    consultando: Boolean,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        shape = RoundedCornerShape(RadioTarjetaPremium),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Ejercicios alternativos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            if (consultando) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text("Consultando alternativas...")
                }
            } else if (alternativas.isEmpty()) {
                AvisoPremium(
                    texto = "No se encontraron ejercicios alternativos para esta máquina " +
                        "con el material de tu parque. Marca más máquinas o material " +
                        "en Gimnasio y vuelve a intentarlo.",
                    tipo = TipoAvisoPremium.INFO
                )
            } else {
                Column {
                    alternativas.forEach { ejercicio ->
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ejercicio.nombre,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = ejercicio.grupoMuscularPrincipal,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Cerrar", color = MaterialTheme.colorScheme.secondary) }
        }
    )
}

/**
 * @brief Diálogo «Ver alternativas» de una máquina del catálogo.
 *
 * Enseña solo alternativas reales con el parque marcado como «la tenemos»:
 * primero la misma máquina de otra marca libre en su gimnasio y después
 * ejercicios similares del mismo músculo ejecutables con sus máquinas o su
 * material. Si no hay ninguna, lo dice en claro y explica cómo conseguirlas
 * (marcar máquinas y material), sin inventar marcas ni máquinas.
 *
 * @param nombreMaquina Nombre de la máquina del catálogo consultada.
 * @param opciones Opciones calculadas por el caso de uso del catálogo.
 * @param onCerrar Acción de cierre del diálogo.
 */
@Composable
internal fun DialogoAlternativasCatalogo(
    nombreMaquina: String,
    opciones: List<com.gym.app.domain.model.OpcionSustitucion>,
    onCerrar: () -> Unit
) {
    val mismas = opciones.filterIsInstance<
        com.gym.app.domain.model.OpcionSustitucion.MismaMaquinaOtraMarca>()
    val similares = opciones.filterIsInstance<
        com.gym.app.domain.model.OpcionSustitucion.EjercicioSimilar>()
    AlertDialog(
        onDismissRequest = onCerrar,
        shape = RoundedCornerShape(RadioTarjetaPremium),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = "Alternativas reales",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "En vez de: $nombreMaquina",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            if (opciones.isEmpty()) {
                AvisoPremium(
                    texto = "Sin alternativas con tu parque actual. Marca las máquinas " +
                        "y el material que tengáis de verdad («la tenemos») y vuelve " +
                        "a mirar: solo te ofreceré lo que puedas hacer ya en tu gimnasio.",
                    tipo = TipoAvisoPremium.INFO
                )
            } else {
                LazyColumn {
                    if (mismas.isNotEmpty()) {
                        item {
                            TituloSeccionPremium(texto = "Misma máquina, otra marca")
                        }
                        items(mismas, key = { it.maquina.id }) { opcion ->
                            FilaAlternativaCatalogo(
                                titulo = listOfNotNull(
                                    opcion.maquina.nombre, opcion.maquina.marca
                                ).distinct().joinToString(" · "),
                                motivo = opcion.motivo
                            )
                        }
                    }
                    if (similares.isNotEmpty()) {
                        item {
                            TituloSeccionPremium(texto = "Ejercicios similares")
                        }
                        items(similares, key = { it.ejercicio.id }) { opcion ->
                            FilaAlternativaCatalogo(
                                titulo = opcion.ejercicio.nombre,
                                motivo = opcion.motivo
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) {
                Text("Cerrar", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

/** Fila de una alternativa del catálogo: título y motivo en lenguaje llano. */
@Composable
private fun FilaAlternativaCatalogo(titulo: String, motivo: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.FitnessCenter,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.size(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = motivo,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
