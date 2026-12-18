/**
 * @file DisenoPremiumGYM.kt
 * @brief Sistema visual premium de MMG Performance.
 *
 * Piezas compartidas del rediseño pedido por Manu a partir de la maqueta:
 * cabecera de marca, tarjetas con borde fino, anillos y barras de progreso
 * y chips. Todo se construye con los roles semánticos del tema (azules mar,
 * blancos, marrones chocolate y verde militar), así que el mismo acabado
 * funciona en modo claro y en modo oscuro sin colores en duro por pantalla.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Radio de las tarjetas premium, como en la maqueta. */
internal val RadioTarjetaPremium: Dp = 20.dp

/**
 * @brief Cabecera de marca MMG PERFORMANCE con avatar opcional.
 * @param inicialAvatar Inicial del usuario para el círculo de la derecha;
 * si es nula se muestra el icono de persona.
 */
@Composable
internal fun CabeceraMarcaMMG(inicialAvatar: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "MMG",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = 1.sp
            )
            Text(
                text = "P E R F O R M A N C E",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (inicialAvatar.isNullOrBlank()) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = inicialAvatar.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * @brief Título grande de pantalla con subtítulo opcional, estilo maqueta.
 * @param titulo Título principal (p. ej. «Nutrición»).
 * @param subtitulo Línea secundaria (fecha o contexto), puede ser nula.
 */
@Composable
internal fun TituloPantallaPremium(titulo: String, subtitulo: String? = null) {
    Column {
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Black
        )
        if (!subtitulo.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * @brief Tarjeta premium: superficie del tema, borde fino y esquinas de 20 dp.
 * @param modifier Modificador externo.
 * @param onClick Acción al pulsar; si es nula la tarjeta no es pulsable.
 * @param relleno Relleno interior del contenido.
 * @param contenido Contenido de la tarjeta.
 */
@Composable
internal fun TarjetaPremium(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    relleno: PaddingValues = PaddingValues(16.dp),
    contenido: @Composable () -> Unit
) {
    val borde = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    )
    val forma = RoundedCornerShape(RadioTarjetaPremium)
    val colores = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface
    )
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = forma,
            colors = colores,
            border = borde,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(modifier = Modifier.padding(relleno)) { contenido() }
        }
    } else {
        Card(
            modifier = modifier,
            shape = forma,
            colors = colores,
            border = borde,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(modifier = Modifier.padding(relleno)) { contenido() }
        }
    }
}

/**
 * @brief Anillo de progreso con contenido en el centro (porcentaje, tiempo…).
 * @param progreso Fracción completada entre 0 y 1.
 * @param modifier Modificador externo (tamaño del anillo).
 * @param grosor Grosor del trazo.
 * @param color Color del arco de progreso.
 * @param contenido Contenido centrado dentro del anillo.
 */
@Composable
internal fun AnilloProgresoPremium(
    progreso: Float,
    modifier: Modifier = Modifier.size(84.dp),
    grosor: Dp = 9.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    contenido: @Composable () -> Unit = {}
) {
    val colorPista = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val trazo = grosor.toPx()
            val inset = trazo / 2f
            val tamanoArco = Size(size.width - trazo, size.height - trazo)
            drawArc(
                color = colorPista,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = tamanoArco,
                style = Stroke(width = trazo, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progreso.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = tamanoArco,
                style = Stroke(width = trazo, cap = StrokeCap.Round)
            )
        }
        contenido()
    }
}

/**
 * @brief Barra de progreso redondeada con pista suave, estilo maqueta.
 * @param progreso Fracción completada entre 0 y 1.
 * @param modifier Modificador externo.
 * @param color Color del relleno.
 * @param altura Alto de la barra.
 */
@Composable
internal fun BarraProgresoPremium(
    progreso: Float,
    modifier: Modifier = Modifier.fillMaxWidth(),
    color: Color = MaterialTheme.colorScheme.primary,
    altura: Dp = 8.dp
) {
    Box(
        modifier = modifier
            .height(altura)
            .clip(RoundedCornerShape(altura))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progreso.coerceIn(0f, 1f))
                .height(altura)
                .clip(RoundedCornerShape(altura))
                .background(color)
        )
    }
}

/**
 * @brief Chip pequeño de etiqueta (grupo muscular, estado, fecha…).
 * @param texto Texto del chip.
 * @param colorFondo Fondo del chip.
 * @param colorTexto Color del texto y del icono.
 * @param icono Icono opcional a la izquierda.
 * @param onClick Acción al pulsar; si es nula no es pulsable.
 */
@Composable
internal fun ChipPremium(
    texto: String,
    colorFondo: Color = MaterialTheme.colorScheme.surfaceVariant,
    colorTexto: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    icono: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    var modificador: Modifier = Modifier
        .clip(RoundedCornerShape(999.dp))
        .background(colorFondo)
    if (onClick != null) {
        modificador = modificador.clickable(onClick = onClick)
    }
    Row(
        modifier = modificador.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colorTexto,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = colorTexto,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * @brief Título de sección con peso fuerte, como «Tomas del día» en la maqueta.
 * @param texto Texto de la sección.
 * @param accion Texto de acción opcional a la derecha (p. ej. «Ver plan»).
 * @param onAccion Acción al pulsar el texto de la derecha.
 */
@Composable
internal fun TituloSeccionPremium(
    texto: String,
    accion: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (!accion.isNullOrBlank() && onAccion != null) {
            Text(
                text = accion,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAccion)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * @brief Formatea un entero con separador de miles español (1.750).
 * @param valor Valor a formatear.
 * @return Texto con puntos de miles.
 */
internal fun formatearMiles(valor: Int): String {
    val signo = if (valor < 0) "-" else ""
    val digitos = kotlin.math.abs(valor).toString()
    val grupos = digitos.reversed().chunked(3).joinToString(".").reversed()
    return signo + grupos
}

/** Tipo de aviso en pantalla del sistema premium. */
internal enum class TipoAvisoPremium { EXITO, ERROR, INFO }

/**
 * @brief Aviso visible dentro de la pantalla (éxito, error o información).
 *
 * A diferencia de un mensaje fugaz, queda en la propia pantalla junto a la
 * acción que lo provocó, para que guardar, publicar o reaccionar nunca
 * parezca que no ha hecho nada.
 *
 * @param texto Mensaje en lenguaje llano.
 * @param tipo Éxito (verde militar), error (rojo del tema) o información
 * (chocolate).
 * @param modifier Modificador externo.
 */
@Composable
internal fun AvisoPremium(
    texto: String,
    tipo: TipoAvisoPremium = TipoAvisoPremium.INFO,
    modifier: Modifier = Modifier
) {
    val fondo = when (tipo) {
        TipoAvisoPremium.EXITO -> MaterialTheme.colorScheme.tertiaryContainer
        TipoAvisoPremium.ERROR -> MaterialTheme.colorScheme.errorContainer
        TipoAvisoPremium.INFO -> MaterialTheme.colorScheme.secondaryContainer
    }
    val tinta = when (tipo) {
        TipoAvisoPremium.EXITO -> MaterialTheme.colorScheme.onTertiaryContainer
        TipoAvisoPremium.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        TipoAvisoPremium.INFO -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val icono = when (tipo) {
        TipoAvisoPremium.EXITO -> Icons.Filled.CheckCircle
        TipoAvisoPremium.ERROR -> Icons.Filled.ErrorOutline
        TipoAvisoPremium.INFO -> Icons.Filled.Info
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadioTarjetaPremium))
            .background(fondo)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = tinta,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = tinta,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * @brief Encabezado completo de pantalla principal: marca MMG PERFORMANCE
 * arriba y título grande con subtítulo debajo, como en Inicio y Nutrición.
 * @param titulo Título principal de la pantalla.
 * @param subtitulo Línea secundaria de contexto, puede ser nula.
 * @param inicialAvatar Inicial del usuario para el círculo de la marca.
 */
@Composable
internal fun EncabezadoPantallaPremium(
    titulo: String,
    subtitulo: String? = null,
    inicialAvatar: String? = null
) {
    CabeceraMarcaMMG(inicialAvatar = inicialAvatar)
    Spacer(modifier = Modifier.height(16.dp))
    TituloPantallaPremium(titulo = titulo, subtitulo = subtitulo)
}
