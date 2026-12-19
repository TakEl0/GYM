/**
 * @file ComponentesComidaRealGYM.kt
 * @brief Sección «Lo que has comido hoy» de Nutrición.
 *
 * Registrar la comida real era el hueco que faltaba: solo se podía
 * marcar la adherencia y el resumen consumido salía siempre a cero.
 * Aquí se registra a mano (nombre, toma, kcal y macros opcionales,
 * con coma decimal), se ven los totales del día también sin dieta
 * importada y cada comida se puede borrar si fue un error. La toma
 * del plan se registra con un toque desde su tarjeta.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.IngestaRegistrada
import com.gym.app.domain.model.TIPOS_TOMA_COMIDA_REAL
import com.gym.app.domain.model.TotalesComidaReal
import com.gym.app.domain.model.nombreTomaComidaReal

/**
 * @brief Sección completa de comida real de hoy: totales, lista con
 * borrado y formulario desplegable de registro manual.
 * @param ingestasHoy Comidas registradas hoy.
 * @param totales Totales del día ya calculados.
 * @param guardando Guardado o borrado en curso (deshabilita acciones).
 * @param mensaje Confirmación visible de la última acción, o null.
 * @param onRegistrar Guarda la comida del formulario; devuelve true si
 * validó y el formulario puede limpiarse.
 * @param onEliminar Borra una comida por su id.
 * @param onLimpiarMensaje Descarta la confirmación visible.
 */
@Composable
internal fun SeccionComidaReal(
    esHoy: Boolean = true,
    ingestasHoy: List<IngestaRegistrada>,
    totales: TotalesComidaReal,
    guardando: Boolean,
    mensaje: String?,
    onRegistrar: (
        nombre: String,
        tipoIngesta: String,
        kcalTexto: String,
        proteinasTexto: String,
        carbohidratosTexto: String,
        grasasTexto: String
    ) -> Boolean,
    onEliminar: (String) -> Unit,
    onLimpiarMensaje: () -> Unit
) {
    var formularioAbierto by remember { mutableStateOf(false) }

    TituloSeccionPremium(
        texto = if (esHoy) "Lo que has comido hoy" else "Lo que comiste ese día"
    )
    Spacer(modifier = Modifier.height(8.dp))
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            if (totales.numeroComidas == 0) {
                Text(
                    text = if (esHoy) {
                        "Todavía no has registrado ninguna comida hoy. " +
                            "Registra lo que comas y el resumen del día " +
                            "dejará de salir a cero."
                    } else {
                        "Ese día no hay ninguna comida registrada. " +
                            "Puedes anotarla ahora y caerá en ese día."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "${formatearMiles(redondear1(totales.kcal).toInt())} kcal" +
                        " · ${redondear1(totales.proteinasG)} g proteína" +
                        " · ${redondear1(totales.carbohidratosG)} g CH" +
                        " · ${redondear1(totales.grasasG)} g grasa",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (totales.numeroComidas == 1) {
                        "1 comida registrada"
                    } else {
                        "${totales.numeroComidas} comidas registradas"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                ingestasHoy.forEach { ingesta ->
                    FilaComidaReal(
                        ingesta = ingesta,
                        guardando = guardando,
                        onEliminar = { onEliminar(ingesta.id) }
                    )
                }
            }
            mensaje?.let { texto ->
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvisoPremium(
                        texto = texto,
                        tipo = TipoAvisoPremium.EXITO,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onLimpiarMensaje) {
                        Text("Vale", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (formularioAbierto) {
                FormularioComidaReal(
                    guardando = guardando,
                    onRegistrar = { nombre, tipo, kcal, proteinas, ch, grasas ->
                        val guardada = onRegistrar(
                            nombre, tipo, kcal, proteinas, ch, grasas
                        )
                        if (guardada) formularioAbierto = false
                        guardada
                    },
                    onCerrar = { formularioAbierto = false }
                )
            } else {
                Button(
                    onClick = { formularioAbierto = true },
                    enabled = !guardando,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Registrar comida")
                }
            }
        }
    }
}

/** Fila de una comida registrada con su borrado confirmado en dos toques. */
@Composable
private fun FilaComidaReal(
    ingesta: IngestaRegistrada,
    guardando: Boolean,
    onEliminar: () -> Unit
) {
    var confirmando by remember(ingesta.id) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ingesta.nombre,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = buildString {
                    append(nombreTomaComidaReal(ingesta.tipoIngesta))
                    append(" · ${redondear1(ingesta.kcal)} kcal")
                    if (ingesta.proteinasG > 0) {
                        append(" · ${redondear1(ingesta.proteinasG)} g P")
                    }
                    if (ingesta.carbohidratosG > 0) {
                        append(" · ${redondear1(ingesta.carbohidratosG)} g CH")
                    }
                    if (ingesta.grasasG > 0) {
                        append(" · ${redondear1(ingesta.grasasG)} g G")
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (confirmando) {
            TextButton(onClick = { confirmando = false }) { Text("No") }
            Button(
                onClick = onEliminar,
                enabled = !guardando,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Borrar")
            }
        } else {
            IconButton(
                onClick = { confirmando = true },
                enabled = !guardando
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Borrar ${ingesta.nombre}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Formulario de registro manual: toma con chips, nombre opcional,
 * kcal obligatorias y macros opcionales. Todo con teclado numérico
 * decimal para poder escribir la coma.
 */
@Composable
private fun FormularioComidaReal(
    guardando: Boolean,
    onRegistrar: (
        nombre: String,
        tipoIngesta: String,
        kcalTexto: String,
        proteinasTexto: String,
        carbohidratosTexto: String,
        grasasTexto: String
    ) -> Boolean,
    onCerrar: () -> Unit
) {
    var tipoIngesta by remember { mutableStateOf(TIPOS_TOMA_COMIDA_REAL[2]) }
    var nombre by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var proteinas by remember { mutableStateOf("") }
    var carbohidratos by remember { mutableStateOf("") }
    var grasas by remember { mutableStateOf("") }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nueva comida",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onCerrar) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cerrar formulario"
                )
            }
        }
        // Chips de toma en dos filas para que quepan en el móvil.
        TIPOS_TOMA_COMIDA_REAL.chunked(3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { tipo ->
                    FilterChip(
                        selected = tipoIngesta == tipo,
                        onClick = { tipoIngesta = tipo },
                        label = { Text(nombreTomaComidaReal(tipo)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Qué has comido (opcional)") },
            placeholder = { Text("Pollo con arroz") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = kcal,
            onValueChange = { kcal = it },
            label = { Text("Kcal") },
            placeholder = { Text("650") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = proteinas,
                onValueChange = { proteinas = it },
                label = { Text("Proteína g") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = carbohidratos,
                onValueChange = { carbohidratos = it },
                label = { Text("CH g") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = grasas,
                onValueChange = { grasas = it },
                label = { Text("Grasa g") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Los macros son opcionales; si no los sabes, déjalos " +
                "vacíos y cuenta solo las kcal.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCerrar,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = {
                    onRegistrar(
                        nombre, tipoIngesta, kcal,
                        proteinas, carbohidratos, grasas
                    )
                },
                enabled = !guardando,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (guardando) "Guardando…" else "Guardar comida")
            }
        }
    }
}
