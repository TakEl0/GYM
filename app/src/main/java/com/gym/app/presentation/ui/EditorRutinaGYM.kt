/**
 * @file EditorRutinaGYM.kt
 * @brief Editor manual de rutinas de entrenamiento de la aplicación GYM.
 * Diálogo a pantalla casi completa para crear una rutina desde cero o editar
 * una existente: nombre, descripción, días de la semana y bloques de
 * ejercicio (series, repeticiones, peso y descanso) que se pueden añadir,
 * quitar y reordenar. Si el catálogo de ejercicios está vacío o falta el
 * ejercicio buscado, permite darlo de alta sin salir del editor.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Rutina
import java.util.UUID
import kotlinx.coroutines.launch

/** Días de la semana del editor (1 = lunes ... 7 = domingo) con su letra. */
private val DIAS_EDITOR: List<Pair<Int, String>> = listOf(
    1 to "L", 2 to "M", 3 to "X", 4 to "J", 5 to "V", 6 to "S", 7 to "D"
)

/**
 * @class BloqueEditable
 * @brief Estado editable de un bloque dentro del editor de rutinas.
 * Los valores numéricos se guardan como texto mientras se escribe y se
 * convierten al guardar; la validación final la hace el caso de uso.
 *
 * @property id Identificador del bloque (se conserva al editar).
 * @property ejercicioId Ejercicio elegido del catálogo (vacío si aún no hay).
 * @property series Series prescritas, como texto.
 * @property repeticiones Repeticiones por serie, como texto.
 * @property pesoKg Peso en kg como texto (vacío = peso corporal).
 * @property descansoSegundos Descanso entre series en segundos, como texto.
 */
private class BloqueEditable(
    val id: String,
    ejercicioId: String,
    series: String,
    repeticiones: String,
    pesoKg: String,
    descansoSegundos: String
) {
    var ejercicioId by mutableStateOf(ejercicioId)
    var series by mutableStateOf(series)
    var repeticiones by mutableStateOf(repeticiones)
    var pesoKg by mutableStateOf(pesoKg)
    var descansoSegundos by mutableStateOf(descansoSegundos)

    /** Convierte el bloque editable a bloque de dominio listo para guardar. */
    fun aBloqueRutina(): BloqueRutina = BloqueRutina(
        id = id,
        ejercicioId = ejercicioId,
        serie = series.toIntOrNull() ?: 0,
        repeticiones = repeticiones.toIntOrNull() ?: 0,
        pesoKg = pesoKg.replace(',', '.').toDoubleOrNull(),
        descansoSegundos = descansoSegundos.toIntOrNull() ?: 90
    )

    companion object {
        /** Bloque nuevo con valores por defecto sensatos (4×10, 90 s). */
        fun nuevo(ejercicioId: String = ""): BloqueEditable = BloqueEditable(
            id = UUID.randomUUID().toString(),
            ejercicioId = ejercicioId,
            series = "4",
            repeticiones = "10",
            pesoKg = "",
            descansoSegundos = "90"
        )

        /** Bloque editable a partir de un bloque ya guardado. */
        fun desde(bloque: BloqueRutina): BloqueEditable = BloqueEditable(
            id = bloque.id,
            ejercicioId = bloque.ejercicioId,
            series = bloque.serie.toString(),
            repeticiones = bloque.repeticiones.toString(),
            pesoKg = bloque.pesoKg?.let { peso ->
                if (peso % 1.0 == 0.0) peso.toInt().toString() else peso.toString()
            } ?: "",
            descansoSegundos = bloque.descansoSegundos.toString()
        )
    }
}

/**
 * @brief Diálogo de creación y edición manual de una rutina.
 *
 * @param rutinaInicial Rutina a editar, o `null` para crear una nueva.
 * @param ejercicios Catálogo de ejercicios disponible para los bloques.
 * @param guardando Indica si el guardado está en curso (deshabilita guardar).
 * @param error Error de validación o guardado a mostrar dentro del editor.
 * @param onCrearEjercicio Alta de un ejercicio nuevo en el catálogo; invoca
 * el callback con el ejercicio creado (o `null` si falló) para seleccionarlo.
 * @param onGuardar Acción de guardado con la rutina construida en el editor.
 * @param onCancelar Acción de cancelación sin guardar.
 */
@Composable
fun DialogoEditorRutina(
    rutinaInicial: Rutina?,
    ejercicios: List<Ejercicio>,
    guardando: Boolean,
    error: String?,
    onCrearEjercicio: (nombre: String, grupo: String, alTerminar: (Ejercicio?) -> Unit) -> Unit,
    onGuardar: (Rutina) -> Unit,
    onCancelar: () -> Unit
) {
    var nombre by remember { mutableStateOf(rutinaInicial?.nombre ?: "") }
    var descripcion by remember { mutableStateOf(rutinaInicial?.descripcion ?: "") }
    val diasSeleccionados = remember {
        mutableStateListOf<Int>().apply { addAll(rutinaInicial?.diasSemana ?: emptyList()) }
    }
    val bloques = remember {
        mutableStateListOf<BloqueEditable>().apply {
            val iniciales = rutinaInicial?.bloques ?: emptyList()
            if (iniciales.isEmpty()) {
                add(BloqueEditable.nuevo(ejercicios.firstOrNull()?.id ?: ""))
            } else {
                addAll(iniciales.map { BloqueEditable.desde(it) })
            }
        }
    }
    // Validación local explicada en pantalla: antes, pulsar Guardar con el
    // nombre vacío o sin ejercicio dejaba el error al final del scroll del
    // diálogo y parecía que el botón no hacía nada.
    var errorLocal by remember { mutableStateOf<String?>(null) }
    var intentoGuardar by remember { mutableStateOf(false) }
    val estadoScroll = rememberScrollState()
    val alcance = rememberCoroutineScope()
    // Si el guardado falla en el ViewModel, el error se enseña arriba y el
    // diálogo sube hasta él para que se vea sí o sí.
    LaunchedEffect(error) {
        if (!error.isNullOrBlank()) estadoScroll.animateScrollTo(0)
    }
    fun motivoNoGuardar(): String? = when {
        nombre.isBlank() -> "Falta el nombre de la rutina: escríbelo arriba " +
            "para poder guardarla."
        bloques.isEmpty() -> "Falta al menos un ejercicio: añade uno con " +
            "«Añadir ejercicio»."
        bloques.any { it.ejercicioId.isBlank() } ->
            "Hay un ejercicio sin elegir (o sin crear): elígelo del catálogo " +
                "o créalo antes de guardar."
        bloques.any {
            (it.series.toIntOrNull() ?: 0) <= 0 ||
                (it.repeticiones.toIntOrNull() ?: 0) <= 0
        } -> "Revisa series y repeticiones: tienen que ser mayores que cero."
        bloques.any {
            it.pesoKg.isNotBlank() &&
                (it.pesoKg.replace(',', '.').toDoubleOrNull() ?: 0.0) <= 0.0
        } -> "Revisa el peso: déjalo vacío si es peso corporal o pon un " +
            "número mayor que cero."
        else -> null
    }

    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = {
            Column {
                Text(
                    text = if (rutinaInicial == null) "Nueva rutina" else "Editar rutina",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Nombre, días y ejercicios. Se guarda en este móvil " +
                        "al pulsar Guardar rutina.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(estadoScroll)
            ) {
                val errorVisible = errorLocal ?: error
                if (!errorVisible.isNullOrBlank()) {
                    AvisoPremium(texto = errorVisible, tipo = TipoAvisoPremium.ERROR)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre de la rutina") },
                    placeholder = { Text("P. ej. Empuje A") },
                    singleLine = true,
                    isError = intentoGuardar && nombre.isBlank(),
                    supportingText = if (intentoGuardar && nombre.isBlank()) {
                        { Text("El nombre es obligatorio.") }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Días de la semana",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DIAS_EDITOR.forEach { (dia, letra) ->
                        FilterChip(
                            selected = dia in diasSeleccionados,
                            onClick = {
                                if (dia in diasSeleccionados) {
                                    diasSeleccionados.remove(dia)
                                } else {
                                    diasSeleccionados.add(dia)
                                }
                            },
                            label = { Text(letra) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    text = "Sin días marcados, la rutina queda libre para cualquier día.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                TituloSeccionPremium(texto = "Ejercicios")
                Spacer(modifier = Modifier.height(8.dp))
                if (bloques.isEmpty()) {
                    AvisoPremium(
                        texto = "Has quitado todos los ejercicios. Añade al " +
                            "menos uno para poder guardar la rutina.",
                        tipo = TipoAvisoPremium.INFO
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                bloques.forEachIndexed { indice, bloque ->
                    TarjetaBloqueEditable(
                        bloque = bloque,
                        ejercicios = ejercicios,
                        esPrimero = indice == 0,
                        esUltimo = indice == bloques.lastIndex,
                        onSubir = {
                            bloques.removeAt(indice)
                            bloques.add(indice - 1, bloque)
                        },
                        onBajar = {
                            bloques.removeAt(indice)
                            bloques.add(indice + 1, bloque)
                        },
                        onQuitar = { bloques.removeAt(indice) },
                        onCrearEjercicio = onCrearEjercicio
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedButton(
                    onClick = {
                        bloques.add(
                            BloqueEditable.nuevo(ejercicios.firstOrNull()?.id ?: "")
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Añadir ejercicio")
                }

            }
        },
        confirmButton = {
            Button(
                onClick = {
                    intentoGuardar = true
                    val motivo = motivoNoGuardar()
                    if (motivo != null) {
                        errorLocal = motivo
                        alcance.launch { estadoScroll.animateScrollTo(0) }
                    } else {
                        errorLocal = null
                        onGuardar(
                            Rutina(
                                id = rutinaInicial?.id ?: "",
                                nombre = nombre,
                                descripcion = descripcion.ifBlank { null },
                                diasSemana = diasSeleccionados.toList(),
                                bloques = bloques.map { it.aBloqueRutina() }
                            )
                        )
                    }
                },
                enabled = !guardando,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Guardando…", color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Guardar rutina", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !guardando) {
                Text("Cancelar", color = MaterialTheme.colorScheme.secondary)
            }
        }
    )
}

/**
 * @brief Tarjeta editable de un bloque: ejercicio, series, repeticiones, peso,
 * descanso y acciones de reordenar o quitar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TarjetaBloqueEditable(
    bloque: BloqueEditable,
    ejercicios: List<Ejercicio>,
    esPrimero: Boolean,
    esUltimo: Boolean,
    onSubir: () -> Unit,
    onBajar: () -> Unit,
    onQuitar: () -> Unit,
    onCrearEjercicio: (nombre: String, grupo: String, alTerminar: (Ejercicio?) -> Unit) -> Unit
) {
    var menuExpandido by remember { mutableStateOf(false) }
    var creandoEjercicio by remember { mutableStateOf(ejercicios.isEmpty()) }
    var nombreNuevo by remember { mutableStateOf("") }
    var grupoNuevo by remember { mutableStateOf("") }
    // Respuesta visible al crear: antes, si fallaba, no pasaba nada en pantalla.
    var creandoEnCurso by remember { mutableStateOf(false) }
    var errorCreacion by remember { mutableStateOf<String?>(null) }

    val ejercicioSeleccionado = ejercicios.firstOrNull { it.id == bloque.ejercicioId }

    TarjetaPremium(
        modifier = Modifier.fillMaxWidth(),
        relleno = PaddingValues(12.dp)
    ) {
        Column {
            if (creandoEjercicio) {
                OutlinedTextField(
                    value = nombreNuevo,
                    onValueChange = { nombreNuevo = it },
                    label = { Text("Nombre del ejercicio nuevo") },
                    placeholder = { Text("P. ej. Press inclinado con mancuernas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = grupoNuevo,
                    onValueChange = { grupoNuevo = it },
                    label = { Text("Grupo muscular (opcional)") },
                    placeholder = { Text("P. ej. Pecho") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (nombreNuevo.isBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Escribe el nombre del ejercicio para poder crearlo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                errorCreacion?.let { mensaje ->
                    Spacer(modifier = Modifier.height(8.dp))
                    AvisoPremium(texto = mensaje, tipo = TipoAvisoPremium.ERROR)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            creandoEnCurso = true
                            errorCreacion = null
                            onCrearEjercicio(nombreNuevo, grupoNuevo) { ejercicio ->
                                creandoEnCurso = false
                                if (ejercicio != null) {
                                    bloque.ejercicioId = ejercicio.id
                                    creandoEjercicio = false
                                } else {
                                    errorCreacion = "No se pudo crear el " +
                                        "ejercicio. Revisa el nombre e inténtalo " +
                                        "de nuevo."
                                }
                            }
                        },
                        enabled = nombreNuevo.isNotBlank() && !creandoEnCurso,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (creandoEnCurso) "Creando…" else "Crear y elegir",
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    if (ejercicios.isNotEmpty()) {
                        TextButton(
                            onClick = { creandoEjercicio = false },
                            enabled = !creandoEnCurso
                        ) {
                            Text("Elegir del catálogo", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            } else {
                ExposedDropdownMenuBox(
                    expanded = menuExpandido,
                    onExpandedChange = { menuExpandido = !menuExpandido }
                ) {
                    OutlinedTextField(
                        value = ejercicioSeleccionado?.nombre ?: "Elige un ejercicio",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ejercicio") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = menuExpandido
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpandido,
                        onDismissRequest = { menuExpandido = false }
                    ) {
                        ejercicios.forEach { ejercicio ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${ejercicio.nombre} · " +
                                            ejercicio.grupoMuscularPrincipal
                                    )
                                },
                                onClick = {
                                    bloque.ejercicioId = ejercicio.id
                                    menuExpandido = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("＋ Ejercicio nuevo…") },
                            onClick = {
                                creandoEjercicio = true
                                menuExpandido = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampoNumerico(
                    valor = bloque.series,
                    etiqueta = "Series",
                    alCambiar = { bloque.series = it },
                    modifier = Modifier.weight(1f)
                )
                CampoNumerico(
                    valor = bloque.repeticiones,
                    etiqueta = "Reps",
                    alCambiar = { bloque.repeticiones = it },
                    modifier = Modifier.weight(1f)
                )
                CampoNumerico(
                    valor = bloque.pesoKg,
                    etiqueta = "Kg",
                    alCambiar = { bloque.pesoKg = it },
                    permiteDecimal = true,
                    modifier = Modifier.weight(1f)
                )
                CampoNumerico(
                    valor = bloque.descansoSegundos,
                    etiqueta = "Desc. (s)",
                    alCambiar = { bloque.descansoSegundos = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onSubir, enabled = !esPrimero) {
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = "Subir ejercicio"
                    )
                }
                IconButton(onClick = onBajar, enabled = !esUltimo) {
                    Icon(
                        Icons.Filled.ArrowDownward,
                        contentDescription = "Bajar ejercicio"
                    )
                }
                IconButton(onClick = onQuitar) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Quitar ejercicio",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/**
 * @brief Campo de texto numérico compacto del editor de bloques.
 * Filtra los caracteres no numéricos (y admite un separador decimal si se pide).
 */
@Composable
private fun CampoNumerico(
    valor: String,
    etiqueta: String,
    alCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    permiteDecimal: Boolean = false
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { texto ->
            alCambiar(
                texto.filter { caracter ->
                    caracter.isDigit() ||
                        (permiteDecimal && (caracter == '.' || caracter == ','))
                }
            )
        },
        label = { Text(etiqueta) },
        singleLine = true,
        modifier = modifier
    )
}
