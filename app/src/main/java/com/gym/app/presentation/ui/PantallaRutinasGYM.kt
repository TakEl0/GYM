/**
 * @file PantallaRutinasGYM.kt
 * @brief Pantalla de Rutinas de la aplicación GYM en Jetpack Compose.
 * Muestra las rutinas configuradas con sus bloques de series y los días de la
 * semana en los que se ejecutan, permite crearlas y editarlas a mano
 * ([DialogoEditorRutina]), duplicarlas y eliminarlas, construir
 * automáticamente una rutina PPL para el día elegido y ofrece una
 * calculadora de 1RM (Epley/Brzycki).
 */
package com.gym.app.presentation.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.Rutina
import com.gym.app.presentation.viewmodel.RutinasViewModel

/**
 * @brief Pantalla de Rutinas de la aplicación GYM.
 *
 * Crea el [RutinasViewModel] a partir del [ContenedorDependencias] y muestra la
 * lista de rutinas configuradas con sus bloques y días de la semana, una
 * calculadora de 1RM y el botón flotante que abre el diálogo de construcción
 * automática de una rutina PPL para el día seleccionado. Cada tarjeta de rutina
 * incluye el botón "Entrenar" que inicia la sesión en vivo.
 *
 * @param contenedor Contenedor de dependencias de la aplicación.
 * @param alNavegar Acción de navegación a otra pantalla con la ruta destino.
 */
@Composable
fun PantallaRutinasGYM(
    contenedor: ContenedorDependencias,
    alNavegar: (String) -> Unit = {}
) {
    val viewModel: RutinasViewModel = viewModel { RutinasViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    var mostrarDialogoConstruccion by remember { mutableStateOf(false) }
    var mostrarMenuNuevaRutina by remember { mutableStateOf(false) }
    // Rutina en edición; el booleano distingue «editor cerrado» de «rutina nueva».
    var editorAbierto by remember { mutableStateOf(false) }
    var rutinaEnEdicion by remember { mutableStateOf<Rutina?>(null) }
    var rutinaAEliminar by remember { mutableStateOf<Rutina?>(null) }
    val contexto = LocalContext.current
    // Selector de PDF de rutina: al elegir, se parsea y se revisa en el editor.
    val selectorPdfRutina = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importarRutinaPdf(contexto, uri) { rutina ->
                if (rutina != null) {
                    rutinaEnEdicion = rutina
                    editorAbierto = true
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (!estado.construyendo && !estado.guardando) {
                        mostrarMenuNuevaRutina = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                if (estado.construyendo || estado.guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(Icons.Filled.Add, contentDescription = "Nueva rutina")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            EncabezadoPantallaPremium(
                titulo = "Rutinas",
                subtitulo = when {
                    estado.cargando -> "Cargando tus rutinas…"
                    estado.rutinas.isEmpty() ->
                        "Crea tu primera rutina o construye la PPL del día"
                    estado.rutinas.size == 1 ->
                        "1 rutina lista: toca Entrenar y a darle"
                    else -> "${estado.rutinas.size} rutinas listas: toca Entrenar y a darle"
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Respuesta visible junto a la cabecera, sin tener que bajar
            // hasta el final de la lista para ver si algo salió bien o mal.
            if ((estado.construyendo || estado.guardando) && !editorAbierto) {
                AvisoPremium(
                    texto = if (estado.construyendo) {
                        "Construyendo tu rutina PPL…"
                    } else {
                        "Guardando… un momento."
                    },
                    tipo = TipoAvisoPremium.INFO
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (!estado.mensaje.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvisoPremium(
                        texto = estado.mensaje!!,
                        tipo = TipoAvisoPremium.EXITO,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::limpiarMensaje) {
                        Text("Vale", color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (!estado.error.isNullOrBlank() && !editorAbierto) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvisoPremium(
                        texto = estado.error!!,
                        tipo = TipoAvisoPremium.ERROR,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::limpiarError) {
                        Text("Vale", color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            CalculadoraUnRM(
                onCalcular = viewModel::calcularUnRM,
                resultado = estado.calculoUnRM
            )
            Spacer(modifier = Modifier.height(16.dp))

            TituloSeccionPremium(
                texto = "Mis rutinas",
                accion = "Nueva",
                onAccion = {
                    if (!estado.construyendo && !estado.guardando) {
                        mostrarMenuNuevaRutina = true
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (estado.cargando) {
                TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = "Cargando tus rutinas…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else if (estado.rutinas.isEmpty()) {
                EstadoVacioRutinas()
            } else {
                estado.rutinas.forEach { rutina ->
                    TarjetaRutina(
                        rutina = rutina,
                        ejercicios = estado.ejercicios,
                        onEntrenar = { id ->
                            alNavegar("${RutasSegundoNivelGYM.SESION_ACTIVA}/$id")
                        },
                        onEditar = {
                            viewModel.limpiarError()
                            rutinaEnEdicion = rutina
                            editorAbierto = true
                        },
                        onDuplicar = { viewModel.duplicarRutina(rutina) },
                        onEliminar = { rutinaAEliminar = rutina },
                        accionesHabilitadas = !estado.guardando && !estado.construyendo
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (mostrarMenuNuevaRutina) {
        AlertDialog(
            onDismissRequest = { mostrarMenuNuevaRutina = false },
            title = { Text("Nueva rutina") },
            text = {
                Column {
                    Text(
                        text = "Créala a mano, importa el PDF de tu entrenador " +
                            "para revisarlo antes de guardar, o deja que la app " +
                            "construya la rutina PPL del día con tu maquinaria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            mostrarMenuNuevaRutina = false
                            viewModel.limpiarError()
                            rutinaEnEdicion = null
                            editorAbierto = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Crear a mano", color = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            mostrarMenuNuevaRutina = false
                            selectorPdfRutina.launch(arrayOf("application/pdf"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Importar PDF de rutina", color = MaterialTheme.colorScheme.secondary)
                    }
                    TextButton(
                        onClick = {
                            mostrarMenuNuevaRutina = false
                            mostrarDialogoConstruccion = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Construir PPL automática", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { mostrarMenuNuevaRutina = false }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.secondary)
                }
            }
        )
    }

    if (mostrarDialogoConstruccion) {
        DialogoConstruirRutina(
            onConfirmar = { dia ->
                viewModel.construirRutina(dia)
                mostrarDialogoConstruccion = false
            },
            onCancelar = { mostrarDialogoConstruccion = false }
        )
    }

    if (editorAbierto) {
        DialogoEditorRutina(
            rutinaInicial = rutinaEnEdicion,
            ejercicios = estado.ejercicios,
            guardando = estado.guardando,
            error = estado.error,
            onCrearEjercicio = viewModel::crearEjercicio,
            onGuardar = { rutina ->
                viewModel.guardarRutina(rutina) { guardada ->
                    if (guardada) editorAbierto = false
                }
            },
            onCancelar = { editorAbierto = false }
        )
    }

    rutinaAEliminar?.let { rutina ->
        AlertDialog(
            onDismissRequest = { rutinaAEliminar = null },
            title = { Text("Eliminar rutina") },
            text = {
                Text(
                    text = "Se eliminará «${rutina.nombre}» y sus ejercicios. " +
                        "Las sesiones que ya entrenaste con ella se conservan " +
                        "en el historial.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarRutina(rutina)
                        rutinaAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { rutinaAEliminar = null }) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.secondary)
                }
            }
        )
    }
}
