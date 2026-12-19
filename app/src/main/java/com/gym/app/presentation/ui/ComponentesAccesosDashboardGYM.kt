/**
 * @file ComponentesAccesosDashboardGYM.kt
 * @brief Componentes del inicio: accesos, salud, próxima rutina y comidas.
 *
 * Accesos rápidos y avanzados, tarjeta de salud, próxima rutina y
 * próximas comidas de la pantalla de inicio (Dashboard), troceados por
 * sección sin cambiar textos ni comportamiento: solo se ha movido
 * código desde PantallaDashboardGYM.kt.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.Entrenamiento

/**
 * @brief Atajos rápidos a las secciones de Entrenamiento y Nutrición.
 * @param onNavegar Acción de navegación por ruta.
 */
@Composable
internal fun AccesosRapidos(onNavegar: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaAcceso(
            icono = Icons.Filled.FitnessCenter,
            titulo = "Entrenamiento",
            colorFondo = MaterialTheme.colorScheme.secondaryContainer,
            colorContenido = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = { onNavegar(RutasSegundoNivelGYM.RUTINAS) },
            modifier = Modifier.weight(1f)
        )
        TarjetaAcceso(
            icono = Icons.Filled.Restaurant,
            titulo = "Nutrición",
            colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
            colorContenido = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = { onNavegar(DestinoGYM.NUTRICION.ruta) },
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * @brief Accesos avanzados a las pantallas de segundo nivel: Lista de la compra,
 * Gimnasio, Rutinas e Historial de sesiones.
 * @param onNavegar Acción de navegación por ruta.
 */
@Composable
internal fun AccesosAvanzados(onNavegar: (String) -> Unit) {
    TituloSeccionPremium(texto = "Herramientas")
    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaAcceso(
            icono = Icons.Filled.ShoppingCart,
            titulo = "Lista de la compra",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.LISTA_COMPRA) },
            modifier = Modifier.weight(1f)
        )
        TarjetaAcceso(
            icono = Icons.Filled.FitnessCenter,
            titulo = "Gimnasio",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.GIMNASIO) },
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaAcceso(
            icono = Icons.Filled.FormatListBulleted,
            titulo = "Rutinas",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.RUTINAS) },
            modifier = Modifier.weight(1f)
        )
        TarjetaAcceso(
            icono = Icons.Filled.History,
            titulo = "Historial de sesiones",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.SESIONES) },
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaAcceso(
            icono = Icons.Filled.Videocam,
            titulo = "Técnica por vídeo",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.TECNICA) },
            modifier = Modifier.weight(1f)
        )
        TarjetaAcceso(
            icono = Icons.Filled.TrendingUp,
            titulo = "Evolución",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.EVOLUCION) },
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaAcceso(
            icono = Icons.Filled.Favorite,
            titulo = "Salud",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.SALUD) },
            modifier = Modifier.weight(1f)
        )
        TarjetaAcceso(
            icono = Icons.Filled.AutoAwesome,
            titulo = "Entrenador",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.ENTRENADOR) },
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaAcceso(
            icono = Icons.Filled.Backup,
            titulo = "Copia de seguridad",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.COPIA_SEGURIDAD) },
            modifier = Modifier.weight(1f)
        )
        TarjetaAcceso(
            icono = Icons.Filled.PrivacyTip,
            titulo = "Tus datos y privacidad",
            colorFondo = MaterialTheme.colorScheme.surface,
            onClick = { onNavegar(RutasSegundoNivelGYM.PRIVACIDAD_DATOS) },
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * @brief Tarjeta de salud del inicio: resumen de Health Connect si está
 * conectado, o invitación a conectarlo. Tocar lleva a la pantalla de salud.
 * @param contenedor Contenedor de dependencias.
 * @param onNavegar Acción de navegación por ruta.
 */
@Composable
internal fun TarjetaSaludInicio(
    contenedor: ContenedorDependencias,
    onNavegar: (String) -> Unit
) {
    val viewModelSalud: com.gym.app.presentation.viewmodel.SaludViewModel =
        viewModel { com.gym.app.presentation.viewmodel.SaludViewModel(contenedor) }
    val estadoSalud by viewModelSalud.estado.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavegar(RutasSegundoNivelGYM.SALUD) }
    ) {
        if (estadoSalud.conectado && !estadoSalud.resumen.vacio) {
            TarjetaResumenSalud(estadoSalud.resumen)
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(RadioTarjetaPremium),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Salud",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Column {
                        Text(
                            text = "Tu salud",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Conecta Health Connect: sueño, pasos y pulsaciones",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * @brief Tarjeta de acceso rápido con fondo de color y acción de navegación.
 * @param icono Icono del acceso.
 * @param titulo Nombre del acceso.
 * @param colorFondo Color de fondo de la tarjeta.
 * @param onClick Acción al pulsar la tarjeta.
 * @param modifier Modificador de la tarjeta.
 */
@Composable
private fun TarjetaAcceso(
    icono: ImageVector,
    titulo: String,
    colorFondo: Color,
    colorContenido: Color = Color.Unspecified,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val esDestacada = colorContenido != Color.Unspecified
    val colorTexto = if (esDestacada) {
        colorContenido
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = colorFondo),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (esDestacada) {
                            colorTexto.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = titulo,
                    tint = if (esDestacada) {
                        colorTexto
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                color = colorTexto,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * @brief Tarjeta con la próxima rutina y su barra de progreso.
 * @param entrenamiento Rutina de entrenamiento a mostrar.
 */
@Composable
internal fun TarjetaProximaRutina(
    entrenamiento: Entrenamiento,
    alEntrenar: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (entrenamiento.completo) "Hoy · hecha" else "Hoy toca",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = entrenamiento.nombre,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            val detalle = entrenamiento.grupoMuscular
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (detalle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (entrenamiento.totalEjercicios > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                BarraProgresoPremium(
                    progreso = entrenamiento.progresoPorcentaje / 100f,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${entrenamiento.ejerciciosRealizados}/${entrenamiento.totalEjercicios} ejercicios · ${entrenamiento.progresoPorcentaje}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (entrenamiento.seriesTotales > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${entrenamiento.seriesTotales} series previstas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (alEntrenar != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = alEntrenar,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (entrenamiento.completo) {
                            "Entrenar otra vez"
                        } else {
                            "Entrenar ahora"
                        }
                    )
                }
            }
        }
    }
}

/**
 * @brief Tarjeta con las comidas del día.
 * Muestra un estado vacío elegante mientras el ViewModel de nutrición no esté
 * conectado: no se muestran comidas ni macronutrientes inventados.
 */
@Composable
internal fun TarjetaProximasComidas() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Próximas comidas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sin comidas registradas hoy",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Tu plan de comidas aparecerá aquí",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
