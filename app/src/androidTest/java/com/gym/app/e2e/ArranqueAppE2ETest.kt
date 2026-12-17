/**
 * @file ArranqueAppE2ETest.kt
 * @brief La app real (MainActivity) abre en el emulador sin caerse y llega
 * a una primera pantalla usable: acceso o inicio según haya sesión.
 */
package com.gym.app.e2e

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.gym.app.MainActivity
import org.junit.Rule
import org.junit.Test

/**
 * @class ArranqueAppE2ETest
 * @brief Arranque en frío de la actividad principal, tal cual la abre Manu.
 */
class ArranqueAppE2ETest {

    @get:Rule
    val reglaCompose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `la app abre y muestra acceso u onboarding o inicio`() {
        reglaCompose.waitUntil(timeoutMillis = 20_000) {
            listOf(
                "Iniciar sesión",
                "Vamos a dejarlo a tu manera",
                "Resumen de hoy"
            ).any { texto ->
                reglaCompose.onAllNodesWithText(texto)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        }
    }
}
