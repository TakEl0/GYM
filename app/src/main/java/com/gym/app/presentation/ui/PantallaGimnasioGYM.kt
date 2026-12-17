/**
 * @file PantallaGimnasioGYM.kt
 * @brief Pantalla de Gimnasio de la aplicación GYM en Jetpack Compose.
 * Muestra el gimnasio configurado con su parque de máquinas, permite guardar el
 * gimnasio, IMPORTAR su maquinaria desde el [CatalogoMaquinaria] mediante un
 * selector con checkboxes y consultar ejercicios alternativos cuando una máquina
 * no está disponible.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.CatalogoGuiasMaquinaria
import com.gym.app.domain.model.GuiaMaquina
import com.gym.app.domain.model.Gimnasio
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

            val gimnasio = estado.gimnasio
            if (gimnasio == null) {
                if (!estado.cargando) {
                    FormularioGuardarGimnasio(onGuardar = viewModel::guardarGimnasio)
                }
            } else {
                TarjetaInfoGimnasio(gimnasio = gimnasio)
                Spacer(modifier = Modifier.height(8.dp))
                SeccionCatalogoGimnasio(
                    gimnasio = gimnasio,
                    onPreset = viewModel::aplicarPresetCadena,
                    onAlternarMaquina = viewModel::alternarMaquinaCatalogo,
                    onGuardarMaterial = viewModel::guardarMaterial,
                    onPonerClubComoMiGimnasio = viewModel::aplicarClub,
                    onVerGuia = { maquina ->
                        guiaVisible = CatalogoGuiasMaquinaria.paraMaquina(maquina)
                    }
                )
            }

            if (!estado.error.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = estado.error!!,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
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

    if (estado.alternativas.isNotEmpty() || estado.consultandoAlternativas) {
        DialogoAlternativas(
            alternativas = estado.alternativas,
            consultando = estado.consultandoAlternativas,
            onCerrar = viewModel::cerrarAlternativas
        )
    }
}
