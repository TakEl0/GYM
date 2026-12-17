/**
 * @file Color.kt
 * @brief Paleta de colores de la aplicación GYM.
 *
 * Paleta elegida por Manu: azules mar, blancos, marrones chocolate y verde
 * militar. El oscuro es el azul mar casi negro de la maqueta premium
 * (fondo #06121E, tarjetas #0B1E30, borde #1D3A52). Se definen los
 * tonos de modo claro y de modo oscuro; las
 * pantallas nunca usan estos valores directamente, siempre a través de los
 * roles semánticos de Material 3 (primary, surface, tertiary...) para que
 * ambos modos se vean bien sin tocar cada pantalla.
 */
package com.gym.app.presentation.ui.theme

import androidx.compose.ui.graphics.Color

// --- Modo claro ---

/** Azul mar principal (botones y destacados en claro). */
val AzulMar = Color(0xFF0B4F7C)

/** Azul mar suave para contenedores primarios en claro. */
val AzulMarSuave = Color(0xFFD6EAF8)

/** Marrón chocolate (acento secundario en claro). */
val Chocolate = Color(0xFF7A4A28)

/** Chocolate suave para contenedores secundarios en claro. */
val ChocolateSuave = Color(0xFFF0E2D6)

/** Verde militar (progreso y completado en claro). */
val VerdeMilitar = Color(0xFF4E6B2A)

/** Verde militar suave para contenedores terciarios en claro. */
val VerdeMilitarSuave = Color(0xFFE3EAD3)

/** Fondo blanco cálido en claro. */
val BlancoCalido = Color(0xFFF7F3EC)

/** Superficie blanca de tarjetas en claro. */
val BlancoSuperficie = Color(0xFFFFFFFF)

/** Superficie variante en claro (tarjetas elevadas, campos). */
val ArenaSuave = Color(0xFFECE5D8)

/** Texto principal en claro (azul mar casi negro). */
val TintaMarina = Color(0xFF12242F)

/** Texto secundario en claro. */
val GrisMarino = Color(0xFF5A6B74)

/** Borde en claro. */
val BordeArena = Color(0xFFD8D2C4)

/** Error en claro. */
val ErrorClaro = Color(0xFFB3261E)

// --- Modo oscuro ---

/** Azul mar claro (primario legible sobre fondo oscuro). */
val AzulMarClaro = Color(0xFF4DA3E8)

/** Contenedor primario en oscuro. */
val AzulMarProfundo = Color(0xFF12395E)

/** Chocolate claro (secundario en oscuro). */
val ChocolateClaro = Color(0xFFD9B48F)

/** Contenedor secundario en oscuro. */
val ChocolateProfundo = Color(0xFF5C3A21)

/** Verde militar claro (progreso y completado en oscuro). */
val VerdeMilitarClaro = Color(0xFF9DBE7A)

/** Contenedor terciario en oscuro. */
val VerdeMilitarProfundo = Color(0xFF33451F)

/** Fondo azul mar muy oscuro. */
val FondoMarino = Color(0xFF06121E)

/** Superficie de tarjetas en oscuro. */
val SuperficieMarina = Color(0xFF0B1E30)

/** Superficie variante en oscuro. */
val SuperficieMarinaElevada = Color(0xFF122A40)

/** Texto principal en oscuro (blanco azulado). */
val BlancoAzulado = Color(0xFFEAF2F8)

/** Texto secundario en oscuro. */
val GrisAzulado = Color(0xFFA9BCC7)

/** Borde en oscuro. */
val BordeMarino = Color(0xFF1D3A52)

/** Error en oscuro. */
val ErrorOscuro = Color(0xFFFFB4AB)
