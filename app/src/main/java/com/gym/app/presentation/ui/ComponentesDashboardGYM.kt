/**
 * @file ComponentesDashboardGYM.kt
 * @brief Componentes del inicio: cabecera, resumen diario y métricas de la semana.
 *
 * Piezas de la pantalla de inicio (Dashboard) troceadas por sección, sin
 * cambiar textos ni comportamiento: solo se ha movido código desde
 * PantallaDashboardGYM.kt.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.Entrenamiento
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * @brief Cabecera con el saludo genérico, la fecha real de hoy y, si está
 * disponible, el nombre del usuario derivado del correo de la sesión.
 * Muestra siempre "¡Hola!" de forma inmediata; el avatar circular solo aparece
 * cuando existe un nombre derivado que representar con su inicial.
 * @param nombreUsuario Nombre derivado de la sesión (puede ser null).
 */
@Composable
internal fun CabeceraBienvenida(nombreUsuario: String?) {
    Column {
        CabeceraMarcaMMG(inicialAvatar = nombreUsuario)
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (nombreUsuario.isNullOrBlank()) {
                "¡Hola!"
            } else {
                "¡Hola! $nombreUsuario"
            },
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = formatearFechaActual(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * @brief Tarjeta hero con el resumen diario.
 * Utiliza un gradiente azul profundo y muestra un estado vacío elegante mientras
 * no existan datos reales de nutrición (el ViewModel de nutrición se conectará
 * en una oleada posterior). No se muestran kilocalorías ni porcentajes fijos.
 */
@Composable
internal fun TarjetaResumenDiario() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    ),
                    RoundedCornerShape(RadioTarjetaPremium)
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Resumen de hoy",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sin datos de nutrición todavía",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Registra tus comidas o importa tu dieta",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * @brief Fila con las métricas de la semana.
 * @param sesionesCompletadas Sesiones completadas esta semana.
 * @param totalSesiones Total de sesiones planificadas.
 * @param entrenamientoDeHoy Rutina programada para hoy (puede ser null).
 */
@Composable
internal fun FilaMetricasSemana(
    sesionesCompletadas: Int,
    totalSesiones: Int,
    entrenamientoDeHoy: Entrenamiento?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaMetrica(
            icono = Icons.Filled.Bolt,
            titulo = "Sesión hoy",
            valor = entrenamientoDeHoy?.nombre ?: "Sin sesión",
            colorIcono = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f)
        )
        TarjetaMetrica(
            icono = Icons.Filled.TrendingUp,
            titulo = "Esta semana",
            valor = "$sesionesCompletadas/$totalSesiones",
            colorIcono = MaterialTheme.colorScheme.tertiary,
            progreso = if (totalSesiones > 0) {
                sesionesCompletadas.toFloat() / totalSesiones
            } else {
                0f
            },
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * @brief Tarjeta de métrica individual.
 * @param icono Icono representativo de la métrica.
 * @param titulo Título de la métrica.
 * @param valor Valor principal de la métrica.
 * @param colorIcono Color del icono de la métrica.
 * @param modifier Modificador de la tarjeta.
 */
@Composable
private fun TarjetaMetrica(
    icono: ImageVector,
    titulo: String,
    valor: String,
    colorIcono: Color,
    modifier: Modifier = Modifier,
    progreso: Float? = null
) {
    TarjetaPremium(modifier = modifier) {
        Column {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = titulo,
                    tint = colorIcono,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (progreso != null) {
                Spacer(modifier = Modifier.height(10.dp))
                BarraProgresoPremium(
                    progreso = progreso,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

/**
 * @brief Deriva un nombre de pila a partir del correo de la sesión activa.
 * Se emplea como marcador temporal mientras el perfil completo se sincroniza
 * desde el backend; si el correo no está disponible devuelve null.
 * @param email Correo electrónico de la sesión (puede ser null).
 * @return Nombre con la primera letra en mayúscula, o null si no hay correo.
 */
internal fun derivarNombreDesdeEmail(email: String?): String? {
    if (email.isNullOrBlank()) return null
    val prefijo = email.substringBefore('@').trim()
    if (prefijo.isEmpty()) return null
    return prefijo.replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }
}

/**
 * @brief Formatea la fecha actual en español (p. ej. "lunes, 16 de agosto").
 * Utiliza `java.time` con locale de España; el desugaring del proyecto permite
 * usarlo en versiones antiguas de Android (minSdk 24).
 * @return Fecha actual formateada en español con la primera letra en mayúscula.
 */
private fun formatearFechaActual(): String {
    val fecha = LocalDate.now()
    val formateador = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es", "ES"))
    val texto = fecha.format(formateador)
    return texto.replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }
}
