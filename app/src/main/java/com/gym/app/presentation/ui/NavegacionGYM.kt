/**
 * @file NavegacionGYM.kt
 * @brief Configuración de navegación de la aplicación GYM.
 * Establece la navegación condicional por sesión: si el usuario está autenticado
 * muestra el grafo principal con la barra de navegación inferior; si no lo está
 * (o su configuración está pendiente) muestra la pantalla de autenticación; y si
 * la sesión se está restaurando muestra la pantalla de carga.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EstadoSesion
import java.time.LocalDate
import kotlinx.coroutines.launch
import com.gym.app.presentation.viewmodel.AutenticacionViewModel

/**
 * @enum class DestinoGYM
 * @brief Rutas de las pantallas principales de la aplicación.
 * Cada destino incluye su ruta, título y el icono de la navegación inferior.
 */
enum class DestinoGYM(
    val ruta: String,
    val titulo: String,
    val etiquetaBarra: String,
    val icono: ImageVector
) {
    INICIO("inicio", "Inicio", "Inicio", Icons.Filled.Home),

    // Con seis destinos, «Calendario» y «Comunidad» salían cortados con
    // puntos suspensivos en móvil estrecho («Calend…», «Comuni…»). En la
    // barra se usan «Agenda» y «Social», completas y claras; el título
    // completo se mantiene dentro de cada pantalla y para accesibilidad.
    CALENDARIO("calendario", "Calendario", "Agenda", Icons.Filled.CalendarMonth),
    NUTRICION("nutricion", "Nutrición", "Nutrición", Icons.Filled.RestaurantMenu),
    PESO("peso", "Peso", "Peso", Icons.Filled.MonitorWeight),
    COMUNIDAD("comunidad", "Comunidad", "Social", Icons.Filled.Forum),
    PERFIL("perfil", "Perfil", "Perfil", Icons.Filled.Person)
}

/**
 * @brief Rutas de segundo nivel (no presentes en la barra de navegación inferior).
 * Agrupa las rutas de las pantallas avanzadas accesibles desde el panel de
 * control: lista de la compra, gimnasio, rutinas e historial de sesiones.
 */
object RutasSegundoNivelGYM {
    /** Ruta de la pantalla de Lista de la Compra. */
    const val LISTA_COMPRA: String = "lista_compra"

    /** Ruta de la pantalla de Gimnasio. */
    const val GIMNASIO: String = "gimnasio"

    /** Ruta de la pantalla de Rutinas. */
    const val RUTINAS: String = "rutinas"

    /** Ruta de la pantalla de Sesiones (historial semanal). */
    const val SESIONES: String = "sesiones"

    /** Ruta de la pantalla de importación de documentos Naturvitia. */
    const val IMPORTAR: String = "importar"

    /** Ruta de la pantalla de entrenamiento en vivo (recibe el id de la rutina). */
    const val SESION_ACTIVA: String = "sesion_activa"

    /** Ruta de la pantalla de técnica por vídeo (cualquier ejercicio). */
    const val TECNICA: String = "tecnica"

    /** Ruta de evolución: fotos de control y tests de rendimiento. */
    const val EVOLUCION: String = "evolucion"

    /** Ruta de salud: conexión con Health Connect y resumen. */
    const val SALUD: String = "salud"

    /** Ruta del entrenador IA: recomendaciones por reglas con su dato. */
    const val ENTRENADOR: String = "entrenador"

    /** Ruta de copia de seguridad local: exportar e importar en JSON. */
    const val COPIA_SEGURIDAD: String = "copia_seguridad"

    /** Ruta de datos y privacidad: conteos, CSV y borrado total local. */
    const val PRIVACIDAD_DATOS: String = "privacidad_datos"
}

/**
 * @brief Contenedor raíz de navegación de la aplicación GYM.
 *
 * Crea un [AutenticacionViewModel] a partir del [ContenedorDependencias] y
 * observa de forma reactiva el [EstadoSesion] para decidir qué contenido mostrar:
 * - [EstadoSesion.CARGANDO]: pantalla de carga (restauración de sesión).
 * - [EstadoSesion.AUTENTICADO]: grafo principal con barra de navegación inferior.
 * - [EstadoSesion.NO_AUTENTICADO] o [EstadoSesion.CONFIGURACION_PENDIENTE]:
 *   pantalla de autenticación.
 *
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
fun NavegacionGYM(contenedor: ContenedorDependencias) {
    val autenticacionViewModel: AutenticacionViewModel =
        viewModel { AutenticacionViewModel(contenedor) }
    val estado by autenticacionViewModel.estado.collectAsStateWithLifecycle()

    when (estado.estadoSesion) {
        EstadoSesion.CARGANDO -> PantallaCargandoGYM()

        EstadoSesion.AUTENTICADO -> ContenidoAutenticado(contenedor = contenedor)

        EstadoSesion.NO_AUTENTICADO,
        EstadoSesion.CONFIGURACION_PENDIENTE -> PantallaAutenticacionGYM(contenedor = contenedor)
    }
}

/**
 * @brief Grafo de navegación principal mostrado cuando la sesión está activa.
 * Establece la barra de navegación inferior y el grafo de rutas entre las
 * pantallas de Inicio, Peso y Perfil, pasando el contenedor de dependencias
 * a cada pantalla para que resuelvan sus repositorios reales.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
private fun ContenidoAutenticado(contenedor: ContenedorDependencias) {
    // Onboarding corto de primera vez: solo si nunca se hizo y aún no hay
    // datos. Quien ya tiene rutinas o sesiones entra directo, sin bloqueo.
    // Sin valor inicial inventado: hasta que las preferencias reales
    // emiten no se decide, para no enseñar el inicio y sustituirlo por el
    // onboarding un instante después (o al revés).
    val preferencias by contenedor.repositorioPreferencias
        .observarPreferencias()
        .collectAsStateWithLifecycle(initialValue = null)
    val rutinas by contenedor.repositorioRutina.observarRutinas()
        .collectAsStateWithLifecycle(initialValue = null)
    val sesiones by contenedor.repositorioSesionEntrenamiento
        .observarSesiones(LocalDate.now().minusYears(5), LocalDate.now().plusYears(1))
        .collectAsStateWithLifecycle(initialValue = null)
    val alcance = rememberCoroutineScope()
    var guardandoOnboarding by remember { mutableStateOf(false) }
    var errorOnboarding by remember { mutableStateOf<String?>(null) }
    // Hasta que Room emite no se decide: enseñar el dashboard y sustituirlo
    // por el onboarding un instante después es un flash para el usuario.
    if (preferencias == null || rutinas == null || sesiones == null) {
        PantallaCargandoGYM()
        return
    }
    val preferenciasActuales = preferencias!!
    val mostrarOnboarding = preferenciasActuales.debeMostrarOnboarding(
        tieneRutinas = rutinas!!.isNotEmpty(),
        tieneSesiones = sesiones!!.isNotEmpty(),
        perfilCompleto = false
    )
    if (mostrarOnboarding) {
        PantallaOnboardingGYM(
            alTerminar = { objetivo, nivel, equipamiento ->
                if (!guardandoOnboarding) {
                    guardandoOnboarding = true
                    errorOnboarding = null
                    alcance.launch {
                        // Si guardar falla se dice y se puede reintentar con
                        // lo elegido intacto; antes el botón no hacía nada
                        // visible y el onboarding se quedaba en pantalla.
                        runCatching {
                            contenedor.repositorioPreferencias.guardarPreferencias(
                                preferenciasActuales.copy(
                                    onboardingCompletado = true,
                                    objetivo = objetivo,
                                    nivel = nivel,
                                    equipamiento = equipamiento
                                )
                            )
                        }.onFailure {
                            errorOnboarding = "No se pudo guardar tu elección. " +
                                "Pulsa Empezar otra vez."
                        }
                        guardandoOnboarding = false
                    }
                }
            },
            guardando = guardandoOnboarding,
            error = errorOnboarding
        )
        return
    }

    val controlador = rememberNavController()
    val estadoNavegacion by controlador.currentBackStackEntryAsState()
    val destinoActual = estadoNavegacion?.destination

    // Durante el entrenamiento en vivo no hay barra inferior: un toque
    // accidental en Inicio/Agenda no debe sacar a Manu de la sesión, y la
    // barra de descanso gana ese espacio.
    val enSesionActiva = destinoActual?.route
        ?.startsWith(RutasSegundoNivelGYM.SESION_ACTIVA) == true
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!enSesionActiva) NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                DestinoGYM.entries.forEach { destino ->
                    val seleccionado = destinoActual?.hierarchy
                        ?.any { it.route == destino.ruta } == true
                    NavigationBarItem(
                        selected = seleccionado,
                        onClick = {
                            controlador.navigate(destino.ruta) {
                                popUpTo(controlador.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destino.icono,
                                contentDescription = destino.titulo
                            )
                        },
                        label = {
                            // Etiqueta corta completa, en una línea y sin
                            // puntos suspensivos: con seis destinos en un
                            // móvil estrecho, «Calendario»/«Comunidad» se
                            // cortaban. 11 sp deja aire sin perder lectura.
                            Text(
                                text = destino.etiquetaBarra,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = controlador,
            startDestination = DestinoGYM.INICIO.ruta,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(DestinoGYM.INICIO.ruta) {
                PantallaDashboardGYM(
                    contenedor = contenedor,
                    alNavegar = { ruta -> controlador.navigate(ruta) }
                )
            }
            composable(DestinoGYM.CALENDARIO.ruta) {
                PantallaCalendarioEntrenosGYM(
                    contenedor = contenedor,
                    alNavegar = { ruta -> controlador.navigate(ruta) }
                )
            }
            composable(DestinoGYM.NUTRICION.ruta) {
                PantallaNutricionGYM(
                    contenedor = contenedor,
                    alNavegar = { ruta -> controlador.navigate(ruta) }
                )
            }
            composable(DestinoGYM.PESO.ruta) {
                PantallaRegistroPesoGYM(contenedor = contenedor)
            }
            composable(DestinoGYM.COMUNIDAD.ruta) {
                PantallaComunidadGYM(contenedor = contenedor)
            }
            composable(DestinoGYM.PERFIL.ruta) {
                PantallaPerfilGYM(contenedor = contenedor)
            }

            // -----------------------------------------------------------------
            // Rutas de segundo nivel (accesos avanzados desde el panel de control).
            // No aparecen en la barra de navegación inferior.
            // -----------------------------------------------------------------
            composable(RutasSegundoNivelGYM.LISTA_COMPRA) {
                PantallaListaCompraGYM(contenedor = contenedor)
            }
            composable(RutasSegundoNivelGYM.GIMNASIO) {
                PantallaGimnasioGYM(contenedor = contenedor)
            }
            composable(RutasSegundoNivelGYM.RUTINAS) {
                PantallaRutinasGYM(
                    contenedor = contenedor,
                    alNavegar = { ruta -> controlador.navigate(ruta) }
                )
            }
            composable(
                route = "${RutasSegundoNivelGYM.SESIONES}" +
                    "?fecha={fecha}&nombre={nombre}",
                arguments = listOf(
                    navArgument("fecha") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("nombre") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entrada ->
                // Desde la Agenda: registrar un entreno olvidado en su día,
                // con la fecha y el nombre ya puestos en el diálogo.
                val fechaInicial = entrada.arguments?.getString("fecha")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { texto -> runCatching { LocalDate.parse(texto) }.getOrNull() }
                PantallaSesionesGYM(
                    contenedor = contenedor,
                    fechaInicial = fechaInicial,
                    nombreInicial = entrada.arguments?.getString("nombre").orEmpty()
                )
            }
            composable(RutasSegundoNivelGYM.IMPORTAR) {
                PantallaImportacionGYM(
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
            composable(RutasSegundoNivelGYM.TECNICA) {
                PantallaTecnicaGYM(
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
            composable(RutasSegundoNivelGYM.EVOLUCION) {
                PantallaEvolucionGYM(
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
            composable(RutasSegundoNivelGYM.SALUD) {
                PantallaSaludGYM(
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
            composable(RutasSegundoNivelGYM.ENTRENADOR) {
                PantallaEntrenadorGYM(
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
            composable(RutasSegundoNivelGYM.COPIA_SEGURIDAD) {
                PantallaCopiaSeguridadGYM(
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
            composable(RutasSegundoNivelGYM.PRIVACIDAD_DATOS) {
                PantallaPrivacidadDatosGYM(
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
            composable("${RutasSegundoNivelGYM.SESION_ACTIVA}/{rutinaId}") { entrada ->
                val rutinaId = entrada.arguments?.getString("rutinaId").orEmpty()
                PantallaEntrenamientoEnVivoGYM(
                    rutinaId = rutinaId,
                    contenedor = contenedor,
                    alVolver = { controlador.popBackStack() }
                )
            }
        }
    }
}