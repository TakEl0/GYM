/**
 * @file MarcaMMG.kt
 * @brief Marca visual compartida de MMG Performance en Jetpack Compose.
 * Reutiliza el mismo primer plano del icono del lanzador elegido por Manu
 * (escudo dorado con pesa rusa sobre fondo marrón chocolate), para que la
 * identidad dentro de la aplicación coincida exactamente con la del móvil.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gym.app.R

/** Fondo marrón chocolate del icono adaptativo de MMG Performance. */
private val FondoChocolateMarca = Color(0xFF2F150E)

/**
 * @brief Logotipo de MMG Performance con el escudo del icono del lanzador.
 * @param tamano Tamaño del bloque cuadrado que contiene el escudo.
 * @param modifier Modificador externo opcional.
 */
@Composable
fun LogotipoMMG(
    tamano: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(tamano)
            .clip(RoundedCornerShape(28.dp))
            .background(FondoChocolateMarca),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Logotipo de MMG Performance",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(tamano)
                .padding(4.dp)
        )
    }
}
