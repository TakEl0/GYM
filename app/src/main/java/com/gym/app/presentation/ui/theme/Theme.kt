/**
 * @file Theme.kt
 * @brief Tema Material 3 de la aplicación GYM, claro y oscuro.
 *
 * Aplica la paleta de Manu (azules mar, blancos, marrones chocolate y verde
 * militar, definida en Color.kt) a los esquemas claro y oscuro de Material
 * 3. Por defecto sigue el modo del sistema; el usuario puede forzar claro u
 * oscuro desde Perfil y la elección se guarda en local.
 */
package com.gym.app.presentation.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.gym.app.domain.model.ModoTema

/** Esquema claro: blancos cálidos, azul mar, chocolate y verde militar. */
private val EsquemaClaroGYM = lightColorScheme(
    primary = AzulMar,
    onPrimary = Color.White,
    primaryContainer = AzulMarSuave,
    onPrimaryContainer = TintaMarina,
    secondary = Chocolate,
    onSecondary = Color.White,
    secondaryContainer = ChocolateSuave,
    onSecondaryContainer = TintaMarina,
    tertiary = VerdeMilitar,
    onTertiary = Color.White,
    tertiaryContainer = VerdeMilitarSuave,
    onTertiaryContainer = TintaMarina,
    background = BlancoCalido,
    onBackground = TintaMarina,
    surface = BlancoSuperficie,
    onSurface = TintaMarina,
    surfaceVariant = ArenaSuave,
    onSurfaceVariant = GrisMarino,
    surfaceTint = AzulMar,
    outline = BordeArena,
    outlineVariant = BordeArena,
    error = ErrorClaro,
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

/** Esquema oscuro: azul mar profundo, chocolate claro y verde militar claro. */
private val EsquemaOscuroGYM = darkColorScheme(
    primary = AzulMarClaro,
    onPrimary = FondoMarino,
    primaryContainer = AzulMarProfundo,
    onPrimaryContainer = BlancoAzulado,
    secondary = ChocolateClaro,
    onSecondary = FondoMarino,
    secondaryContainer = ChocolateProfundo,
    onSecondaryContainer = BlancoAzulado,
    tertiary = VerdeMilitarClaro,
    onTertiary = FondoMarino,
    tertiaryContainer = VerdeMilitarProfundo,
    onTertiaryContainer = BlancoAzulado,
    background = FondoMarino,
    onBackground = BlancoAzulado,
    surface = SuperficieMarina,
    onSurface = BlancoAzulado,
    surfaceVariant = SuperficieMarinaElevada,
    onSurfaceVariant = GrisAzulado,
    surfaceTint = AzulMarClaro,
    outline = BordeMarino,
    outlineVariant = BordeMarino,
    error = ErrorOscuro,
    onError = FondoMarino,
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * @brief Aplica el tema de GYM al contenido.
 * @param modoTema Preferencia del usuario: sistema, claro u oscuro.
 * @param content Contenido composable envuelto por el tema.
 */
@Composable
fun TemaGYM(
    modoTema: ModoTema = ModoTema.SISTEMA,
    content: @Composable () -> Unit
) {
    val oscuro = modoTema.esOscuro(sistemaOscuro = isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = if (oscuro) EsquemaOscuroGYM else EsquemaClaroGYM,
        typography = TipografiaGYM,
        content = content
    )
}
