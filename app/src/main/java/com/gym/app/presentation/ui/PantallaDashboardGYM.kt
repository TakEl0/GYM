/**
 * @file PantallaDashboardGYM.kt
 * @brief Panel de control (Dashboard) de la aplicación GYM en Jetpack Compose.
 * Muestra el saludo con la fecha real, el resumen diario, los contadores
 * semanales y los accesos rápidos a Entrenamiento y Nutrición. Todos los datos
 * provienen del estado reactivo del ViewModel o de la sesión real; no se
 * muestran datos inventados ni fijos.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.presentation.viewmodel.DashboardViewModel

/**
 * @brief Pantalla principal del panel de control de GYM.
 * Crea el ViewModel (inyectando el repositorio real desde el contenedor de
 * dependencias) y muestra el estado reactivo con las distintas tarjetas
 * de resumen, manteniendo toda la lógica de negocio en la capa de dominio.
 * El saludo se muestra de inmediato ("¡Hola!") sin bloquear la interfaz; si la
 * sesión activa expone un correo, se deriva el nombre del usuario como
 * marcador temporal hasta que el perfil completo esté sincronizado.
 * @param contenedor Contenedor de dependencias de la aplicación.
 * @param alNavegar Acción de navegación por ruta para los accesos rápidos
 * (p. ej. "nutricion", "lista_compra", "gimnasio", "rutinas" o "sesiones").
 * Por defecto no hace nada.
 */
@Composable
fun PantallaDashboardGYM(
    contenedor: ContenedorDependencias,
    alNavegar: (String) -> Unit = {}
) {
    val viewModel: DashboardViewModel = viewModel { DashboardViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Correo e identificador de la sesión activa (si existe).
    val sesionActiva = remember {
        contenedor.obtenerSesionActualCasoUso.ejecutar()
    }
    val correoSesion = sesionActiva?.user?.email
    val usuarioId = sesionActiva?.user?.id

    // Nombre real del usuario observado de forma reactiva desde el perfil
    // completo (poblado al autenticarse). Si el perfil aún no está disponible,
    // se usa como último recurso el nombre derivado del correo.
    val flujoPerfil = remember(usuarioId) {
        if (usuarioId.isNullOrBlank()) {
            kotlinx.coroutines.flow.flowOf(null)
        } else {
            contenedor.obtenerPerfilCasoUso.ejecutar(usuarioId)
        }
    }
    val perfilUsuario by flujoPerfil.collectAsStateWithLifecycle(initialValue = null)
    val nombreSesion = remember(perfilUsuario, correoSesion) {
        perfilUsuario?.nombre?.takeIf { it.isNotBlank() }
            ?: derivarNombreDesdeEmail(correoSesion)
    }

    LaunchedEffect(Unit) {
        viewModel.cargarDatos()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            CabeceraBienvenida(nombreUsuario = nombreSesion)
            Spacer(modifier = Modifier.height(20.dp))
            // Si un entreno quedó sin terminar (app cerrada a mitad o
            // salida sin finalizar), se ofrece retomarlo lo primero.
            TarjetaEntrenoSinTerminar(
                contenedor = contenedor,
                alNavegar = alNavegar
            )
            TarjetaResumenDiario()
            Spacer(modifier = Modifier.height(16.dp))
            FilaMetricasSemana(
                sesionesCompletadas = estado.sesionesCompletadas,
                totalSesiones = estado.totalSesionesSemana,
                entrenamientoDeHoy = estado.entrenamientoDeHoy
            )
            Spacer(modifier = Modifier.height(16.dp))
            AccesosRapidos(onNavegar = alNavegar)
            Spacer(modifier = Modifier.height(12.dp))
            TarjetaSaludInicio(contenedor = contenedor, onNavegar = alNavegar)
            Spacer(modifier = Modifier.height(12.dp))
            AccesosAvanzados(onNavegar = alNavegar)
            Spacer(modifier = Modifier.height(16.dp))
            estado.entrenamientoDeHoy?.let { entrenamiento ->
                TarjetaProximaRutina(
                    entrenamiento = entrenamiento,
                    alEntrenar = estado.rutinaHoyId?.let { rutinaId ->
                        {
                            alNavegar(
                                "${RutasSegundoNivelGYM.SESION_ACTIVA}/$rutinaId"
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            TarjetaProximasComidas()
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
