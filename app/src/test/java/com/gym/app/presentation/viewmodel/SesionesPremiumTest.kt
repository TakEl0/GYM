/**
 * @file SesionesPremiumTest.kt
 * @brief Pruebas del aviso visible de registro en la pantalla de Sesiones.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioSesionEntrenamientoFake
import com.gym.app.domain.repository.RepositorioSesionEntrenamiento
import com.gym.app.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class SesionesPremiumTest
 * @brief Verifica que registrar una sesión deja una confirmación visible en
 * el estado y que un fallo de guardado deja error sin confirmación.
 */
class SesionesPremiumTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    @Test
    fun `registrarSesion deja confirmacion visible con el resumen`() {
        val viewModel = SesionesViewModel(
            RepositorioSesionEntrenamientoFake(),
            dispatcher = Dispatchers.Unconfined
        )

        viewModel.registrarSesion(
            nombreRutina = "Pierna completa",
            serieRealizadas = 14,
            duracionMinutos = 70,
            completo = true
        )

        val estado = viewModel.estado.value
        assertFalse(estado.registrando)
        assertNull(estado.error)
        assertNotNull(estado.mensajeGuardado)
        assertTrue(estado.mensajeGuardado!!.contains("Pierna completa"))
        assertTrue(estado.mensajeGuardado!!.contains("14 series"))
        assertEquals(1, estado.sesiones.size)
    }

    @Test
    fun `registrarSesion con fallo de guardado avisa y no confirma`() {
        val repositorio = mockk<RepositorioSesionEntrenamiento>()
        every { repositorio.observarSesiones(any(), any()) } returns
            MutableStateFlow(emptyList())
        coEvery { repositorio.guardarSesion(any()) } throws
            IllegalStateException("No se pudo guardar en el dispositivo.")
        val viewModel = SesionesViewModel(
            repositorio,
            dispatcher = Dispatchers.Unconfined
        )

        viewModel.registrarSesion(
            nombreRutina = "Pierna completa",
            serieRealizadas = 14,
            duracionMinutos = 70,
            completo = true
        )

        val estado = viewModel.estado.value
        assertFalse(estado.registrando)
        assertNull(estado.mensajeGuardado)
        assertEquals("No se pudo guardar en el dispositivo.", estado.error)
    }
}
