/**
 * @file FlujosPrincipalesE2ETest.kt
 * @brief Viaje completo de punta a punta en emulador: entrar, onboarding,
 * navegar las pantallas principales, crear una rutina, entrenar en vivo
 * registrando una serie, y registrar agua y adherencia en Nutrición.
 *
 * Se ejecuta con la app real (navegación, ViewModels y Room reales; solo la
 * autenticación es la simulada de desarrollo porque no hay credenciales de
 * Supabase en el emulador). Un único método en orden, como lo haría Manu,
 * para no depender del orden en que JUnit ejecute métodos sueltos.
 */
package com.gym.app.e2e

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.gym.app.di.ContenedorDependencias
import com.gym.app.presentation.ui.NavegacionGYM
import com.gym.app.presentation.ui.theme.TemaGYM
import org.junit.Rule
import org.junit.Test

/**
 * @class FlujosPrincipalesE2ETest
 * @brief Comprueba que los flujos que Manu probará el lunes funcionan
 * tocando la interfaz de verdad, no solo que el código compila.
 */
class FlujosPrincipalesE2ETest {

    @get:Rule
    val reglaCompose = createComposeRule()

    /** Espera a que un texto exista en pantalla (datos asíncronos de Room). */
    private fun esperarTexto(texto: String) {
        reglaCompose.waitUntil(timeoutMillis = 15_000) {
            reglaCompose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Pulsa el botón (rol Button) con ese texto, no pestañas ni etiquetas. */
    private fun pulsarBotonTexto(texto: String) {
        esperarTexto(texto)
        val nodo = reglaCompose.onNode(hasText(texto) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        try { nodo.performScrollTo() } catch (sinScroll: AssertionError) { }
        nodo.performClick()
        reglaCompose.waitForIdle()
    }

    /** Pulsa el primer nodo con ese texto, desplazándose hasta él si hace falta. */
    private fun pulsarTexto(texto: String) {
        esperarTexto(texto)
        val nodo = reglaCompose.onAllNodesWithText(texto)[0]
        try {
            nodo.performScrollTo()
        } catch (sinScroll: AssertionError) {
            // Ya visible sin desplazar (barra inferior, diálogos…).
        }
        nodo.performClick()
        reglaCompose.waitForIdle()
    }

    @Test
    fun `viaje completo entrar onboarding navegar rutina entreno agua y adherencia`() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val contenedor = ContenedorDependencias(contexto)

        reglaCompose.setContent {
            TemaGYM {
                NavegacionGYM(contenedor = contenedor)
            }
        }

        // --- Entrar (autenticación simulada sin Supabase) ---
        esperarTexto("Iniciar sesión")
        reglaCompose.onNodeWithTag("campoEmail")
            .performTextInput("manu@ejemplo.com")
        reglaCompose.onNodeWithTag("campoPassword")
            .performTextInput("contrasena123")
        pulsarBotonTexto("Iniciar sesión")

        // --- Onboarding de primera vez, si aparece ---
        reglaCompose.waitUntil(timeoutMillis = 15_000) {
            reglaCompose.onAllNodesWithText("Vamos a dejarlo a tu manera")
                .fetchSemanticsNodes().isNotEmpty() ||
                reglaCompose.onAllNodesWithText("Resumen de hoy")
                    .fetchSemanticsNodes().isNotEmpty()
        }
        if (reglaCompose.onAllNodesWithText("Saltar por ahora")
                .fetchSemanticsNodes().isNotEmpty()
        ) {
            pulsarTexto("Saltar por ahora")
        }

        // --- Inicio y pantallas principales de la barra inferior ---
        esperarTexto("Resumen de hoy")
        pulsarTexto("Calendario")
        pulsarTexto("Peso")
        pulsarTexto("Comunidad")
        pulsarTexto("Perfil")
        pulsarTexto("Inicio")
        esperarTexto("Resumen de hoy")

        // --- Nutrición: agua y adherencia ---
        pulsarTexto("Nutrición")
        esperarTexto("Agua de hoy")
        pulsarTexto("+250 ml")
        // Sin pauta importada hay tomas fijas con botones de adherencia.
        reglaCompose.onAllNodes(hasText("Cumple") and hasClickAction())[0].performScrollTo()
        reglaCompose.onAllNodes(hasText("Cumple") and hasClickAction())[0].performClick()
        reglaCompose.waitForIdle()

        // --- Rutinas: crear una a mano con un ejercicio nuevo ---
        pulsarTexto("Inicio")
        pulsarTexto("Rutinas")
        esperarTexto("Mis rutinas")
        reglaCompose.onNodeWithContentDescription("Añadir rutina")
            .performClick()
        reglaCompose.waitForIdle()
        pulsarTexto("Crear a mano")
        esperarTexto("Nombre de la rutina")
        reglaCompose.onNodeWithText("P. ej. Empuje A").performTextInput("Empuje E2E")
        // Elegir ejercicio: con catálogo vacío el editor abre directo en
        // ejercicio nuevo; con catálogo, desplegable y opción de nuevo.
        reglaCompose.waitUntil(timeoutMillis = 15_000) {
            reglaCompose.onAllNodesWithText("Nombre del ejercicio nuevo")
                .fetchSemanticsNodes().isNotEmpty() ||
                reglaCompose.onAllNodesWithText("Ejercicio")
                    .fetchSemanticsNodes().isNotEmpty()
        }
        if (reglaCompose.onAllNodesWithText("Nombre del ejercicio nuevo")
                .fetchSemanticsNodes().isEmpty()
        ) {
            pulsarTexto("Ejercicio")
            pulsarTexto("＋ Ejercicio nuevo…")
            esperarTexto("Nombre del ejercicio nuevo")
        }
        reglaCompose.onNodeWithText("P. ej. Press inclinado con mancuernas")
            .performTextInput("Press banca E2E")
        pulsarTexto("Crear y elegir")
        pulsarTexto("Guardar rutina")
        esperarTexto("Empuje E2E")
        reglaCompose.onNodeWithText("Empuje E2E").performScrollTo()
        reglaCompose.onNodeWithText("Empuje E2E").assertIsDisplayed()

        // --- Entreno en vivo: registrar una serie y finalizar ---
        pulsarTexto("Entrenar")
        esperarTexto("Registrar serie")
        pulsarTexto("Registrar serie")
        esperarTexto("Peso (kg)")
        // Las repeticiones vienen de la rutina; el peso se teclea (60 kg).
        reglaCompose.onAllNodes(
            androidx.compose.ui.test.hasSetTextAction()
        )[0].performTextInput("60")
        pulsarTexto("Guardar")
        pulsarTexto("Finalizar")
        // Confirmación si quedan ejercicios sin completar.
        if (reglaCompose.onAllNodesWithText("¿Finalizar de todos modos?", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        ) {
            val botones = reglaCompose.onAllNodes(
                hasText("Finalizar") and hasClickAction()
            ).fetchSemanticsNodes()
            reglaCompose.onAllNodes(hasText("Finalizar") and hasClickAction())[
                botones.lastIndex
            ].performClick()
            reglaCompose.waitForIdle()
        }
        esperarTexto("¡Sesión completada!")
        // Resumen de la sesión o vuelta a rutinas: el flujo cerró sin caer.
        reglaCompose.waitUntil(timeoutMillis = 15_000) {
            reglaCompose.onAllNodesWithText("Mis rutinas")
                .fetchSemanticsNodes().isNotEmpty() ||
                reglaCompose.onAllNodesWithText("Volver a rutinas")
                    .fetchSemanticsNodes().isNotEmpty() ||
                reglaCompose.onAllNodesWithText("Resumen de hoy")
                    .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
