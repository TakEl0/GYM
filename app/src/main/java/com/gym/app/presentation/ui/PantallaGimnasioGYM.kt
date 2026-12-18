/**
 * @file PantallaGimnasioGYM.kt
 * @brief Pantalla de Gimnasio de la aplicación GYM en Jetpack Compose.
 * Muestra el gimnasio configurado con su parque de máquinas, permite guardar el
 * gimnasio, IMPORTAR su maquinaria desde el [CatalogoMaquinaria] mediante un
 * selector con checkboxes y consultar ejercicios alternativos cuando una máquina
 * no está disponible.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.CatalogoGuiasMaquinaria
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.GuiaMaquina
import com.gym.app.presentation.viewmodel.GimnasioViewModel

/**
 * @brief Pantalla de Gimnasio de la aplicación GYM.
 *
 * Crea el [GimnasioViewModel] a partir del [ContenedorDependencias]. Si el
 * gimnasio aún no está configurado se muestra un formulario de guardado con su
 * nombre; una vez configurado, se listan sus máquinas con el grupo muscular y el
 * estado de disponibilidad. El botón flotante abre el diálogo de alta de máquina
 * y cada máquina ofrece la consulta de ejercicios alternativos.
 *
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
fun PantallaGimnasioGYM(contenedor: ContenedorDependencias) {
    val viewModel: GimnasioViewModel = viewModel { GimnasioViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    var mostrarDialogoMaquina by remember { mutableStateOf(false) }
    var guiaVisible by remember { mutableStateOf<GuiaMaquina?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { mostrarDialogoMaquina = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Añadir máquina")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(modifier = Modifier.height(8.dp))
                CabeceraGimnasio()
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Avisos siempre visibles arriba: antes el error iba tras la lista
            // a pantalla completa y quedaba fuera de la vista.
            estado.mensajeGuardado?.takeIf { it.isNotBlank() }?.let { mensaje ->
                AvisoPremium(
                    texto = mensaje,
                    tipo = TipoAvisoPremium.EXITO,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = viewModel::limpiarError) { Text("Entendido") }
                }
            }
            estado.error?.takeIf { it.isNotBlank() }?.let { error ->
                AvisoPremium(
                    texto = error,
                    tipo = TipoAvisoPremium.ERROR,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = viewModel::limpiarError) { Text("Entendido") }
                }
            }

            val gimnasio = estado.gimnasio
            if (gimnasio == null) {
                if (estado.cargando) {
                    TarjetaPremium(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = "Cargando tu gimnasio…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    FormularioGuardarGimnasio(onGuardar = viewModel::guardarGimnasio)
                }
            } else {
                TarjetaInfoGimnasio(gimnasio = gimnasio)
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    SeccionCatalogoGimnasio(
                        gimnasio = gimnasio,
                        onPreset = viewModel::aplicarPresetCadena,
                        onAlternarMaquina = viewModel::alternarMaquinaCatalogo,
                        onGuardarMaterial = viewModel::guardarMaterial,
                        onVerAlternativas = viewModel::verAlternativasCatalogo,
                        onPonerClubComoMiGimnasio = viewModel::aplicarClub,
                        onVerGuia = { maquina ->
                            guiaVisible = CatalogoGuiasMaquinaria.paraMaquina(maquina)
                        }
                    )
                }
            }
        }
    }

    if (mostrarDialogoMaquina) {
        DialogoImportarCatalogo(
            maquinasExistentes = estado.gimnasio?.maquinas?.map { it.id }.orEmpty(),
            onConfirmar = { idsSeleccionados ->
                viewModel.importarMaquinasDelCatalogo(idsSeleccionados)
                mostrarDialogoMaquina = false
            },
            onCancelar = { mostrarDialogoMaquina = false }
        )
    }

    guiaVisible?.let { guia ->
        DialogoGuiaMaquina(guia = guia, onCerrar = { guiaVisible = null })
    }

    estado.maquinaAlternativasNombre?.let { nombreMaquina ->
        DialogoAlternativasCatalogo(
            nombreMaquina = nombreMaquina,
            opciones = estado.alternativasCatalogo,
            onCerrar = viewModel::cerrarAlternativasCatalogo
        )
    }

    if (estado.alternativas.isNotEmpty() || estado.consultandoAlternativas) {
        DialogoAlternativas(
            alternativas = estado.alternativas,
            consultando = estado.consultandoAlternativas,
            onCerrar = viewModel::cerrarAlternativas
        )
    }
}
