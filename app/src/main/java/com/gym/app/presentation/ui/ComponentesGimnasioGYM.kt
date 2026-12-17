/**
 * @file ComponentesGimnasioGYM.kt
 * @brief Componentes de gimnasio: cabecera, formulario, info y lista de máquinas.
 *
 * Piezas de la pantalla de Gimnasio troceadas por sección, sin cambiar
 * textos ni comportamiento: solo se ha movido código desde
 * PantallaGimnasioGYM.kt.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.Maquina

/**
 * @brief Cabecera de la pantalla de Gimnasio.
 */
@Composable
internal fun CabeceraGimnasio() {
    Column {
        Text(
            text = "Gimnasio",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Configura tu centro y su maquinaria",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * @brief Formulario de guardado del gimnasio cuando aún no está configurado.
 * @param onGuardar Acción de guardado con el nombre y la dirección introducidos.
 */
@Composable
internal fun FormularioGuardarGimnasio(onGuardar: (String, String?) -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var direccion by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Configura tu gimnasio",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Indica el nombre de tu centro para comenzar a gestionar " +
                    "su maquinaria.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre del gimnasio") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = direccion,
                onValueChange = { direccion = it },
                label = { Text("Dirección (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onGuardar(nombre, direccion.ifBlank { null }) },
                enabled = nombre.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Guardar gimnasio",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * @brief Tarjeta con la información básica del gimnasio configurado.
 * @param gimnasio Gimnasio configurado.
 */
@Composable
internal fun TarjetaInfoGimnasio(gimnasio: Gimnasio) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = gimnasio.nombre,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            gimnasio.direccion?.takeIf { it.isNotBlank() }?.let { direccion ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = direccion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${gimnasio.maquinas.size} máquinas registradas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

/**
 * @brief Lista de máquinas del gimnasio con su grupo muscular y disponibilidad.
 * @param gimnasio Gimnasio que contiene las máquinas.
 * @param onConsultarAlternativas Acción al pulsar "Alternativas" en una máquina.
 */
@Composable
private fun ListaMaquinas(
    gimnasio: Gimnasio,
    onConsultarAlternativas: (String) -> Unit,
    onVerGuia: (Maquina) -> Unit
) {
    if (gimnasio.maquinas.isEmpty()) {
        EstadoVacioGYM(
            icono = Icons.Filled.FitnessCenter,
            titulo = "Aún no has registrado máquinas",
            mensaje = "Pulsa el botón + para añadir las máquinas de tu gimnasio. " +
                "Así la app te presenta cada rutina con tu maquinaria y te " +
                "ofrece alternativas si una está ocupada.",
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        items(gimnasio.maquinas, key = { it.id }) { maquina ->
            FilaMaquina(
                maquina = maquina,
                onConsultarAlternativas = onConsultarAlternativas,
                onVerGuia = onVerGuia
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * @brief Fila con una máquina del gimnasio y su estado de disponibilidad.
 * @param maquina Máquina a representar.
 * @param onConsultarAlternativas Acción para consultar ejercicios alternativos.
 */
@Composable
private fun FilaMaquina(
    maquina: Maquina,
    onConsultarAlternativas: (String) -> Unit,
    onVerGuia: (Maquina) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = if (maquina.disponible) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = maquina.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = maquina.grupoMuscular.joinToString(" · ")
                            .ifEmpty { "Grupo muscular sin especificar" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IndicadorDisponibilidad(disponible = maquina.disponible)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.align(Alignment.End)) {
                TextButton(onClick = { onVerGuia(maquina) }) {
                    Text("Guía", color = MaterialTheme.colorScheme.tertiary)
                }
                TextButton(onClick = { onConsultarAlternativas(maquina.id) }) {
                Icon(
                    imageVector = Icons.Filled.Yard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
                    Text("Ver alternativas", color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

/**
 * @brief Indicador visual de disponibilidad de una máquina.
 * @param disponible Indica si la máquina está operativa y libre.
 */
@Composable
private fun IndicadorDisponibilidad(disponible: Boolean) {
    val color = if (disponible) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (disponible) "Disponible" else "No disponible",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
