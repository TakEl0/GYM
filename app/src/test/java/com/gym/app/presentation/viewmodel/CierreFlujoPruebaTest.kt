/**
 * @file CierreFlujoPruebaTest.kt
 * @brief Pruebas del bloque de cierre del flujo de prueba: agua y
 * adherencia con errores visibles, acceso que no borra lo escrito,
 * rutinas que no se quedan «construyendo» y perfil con coma decimal.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioIngestaFake
import com.gym.app.data.repository.RepositorioPlanComidaFake
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.EstadoSesion
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.PerfilUsuario
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.model.Toma
import com.gym.app.domain.repository.RepositorioAgua
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.domain.repository.RepositorioRutina
import com.gym.app.domain.usecase.autenticacion.CerrarSesionCasoUso
import com.gym.app.domain.usecase.autenticacion.IniciarSesionCasoUso
import com.gym.app.domain.usecase.autenticacion.ObservarEstadoSesionCasoUso
import com.gym.app.domain.usecase.autenticacion.RegistrarUsuarioCasoUso
import com.gym.app.domain.usecase.entrenamiento.ConstruirRutinaCasoUso
import com.gym.app.domain.usecase.perfil.ActualizarObjetivosPerfilCasoUso
import com.gym.app.domain.usecase.perfil.GuardarPerfilCasoUso
import com.gym.app.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class CierreFlujoPruebaTest
 * @brief Verifica que ningún botón del flujo de prueba falla en silencio.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CierreFlujoPruebaTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    /** Repositorio de agua en memoria con fallo programable. */
    private class RepositorioAguaFake : RepositorioAgua {
        val total = MutableStateFlow(0)
        var fallar: Boolean = false
        private val registros = mutableListOf<Int>()

        override suspend fun registrar(mililitros: Int) {
            if (fallar) throw IllegalStateException("Disco lleno.")
            registros += mililitros
            total.value = registros.sum()
        }

        override suspend fun deshacerUltimoDeHoy(): Boolean {
            if (fallar) throw IllegalStateException("Disco lleno.")
            if (registros.isEmpty()) return false
            registros.removeAt(registros.lastIndex)
            total.value = registros.sum()
            return true
        }

        override fun observarTotalHoy(): Flow<Int> = total
    }

    @Test
    fun `el agua se suma se deshace y sus fallos se dicen`() {
        val agua = RepositorioAguaFake()
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake(),
            repositorioAgua = agua
        )

        viewModel.registrarAgua(250)
        viewModel.registrarAgua(500)
        assertEquals(750, viewModel.estado.value.aguaHoyMl)
        assertNull(viewModel.estado.value.error)

        // El toque accidental se deshace vaso a vaso.
        viewModel.deshacerUltimoAgua()
        assertEquals(250, viewModel.estado.value.aguaHoyMl)
        viewModel.deshacerUltimoAgua()
        assertEquals(0, viewModel.estado.value.aguaHoyMl)

        // Deshacer sin nada registrado se explica, no calla.
        viewModel.deshacerUltimoAgua()
        assertTrue(
            viewModel.estado.value.error?.contains("todavía no hay agua") == true
        )

        // Y un fallo al guardar se ve en pantalla.
        agua.fallar = true
        viewModel.registrarAgua(250)
        assertEquals("Disco lleno.", viewModel.estado.value.error)
        assertEquals(0, viewModel.estado.value.aguaHoyMl)
    }

    @Test
    fun `rebalancear sin plan y marcar sin repositorio se explican`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake()
        )

        viewModel.rebalancear()
        assertTrue(viewModel.estado.value.ajustesRebalanceo.isEmpty())
        assertTrue(
            viewModel.estado.value.error?.contains("Sin plan") == true
        )

        viewModel.marcarAdherencia(Toma.TIPO_DESAYUNO, EstadoAdherencia.CUMPLE)
        assertTrue(
            viewModel.estado.value.error?.contains("no está disponible") == true
        )
    }

    @Test
    fun `una emision de sesion no borra la contrasena que se escribe`() = runTest {
        val flujoEstado = MutableStateFlow(EstadoSesion.NO_AUTENTICADO)
        val observar = mockk<ObservarEstadoSesionCasoUso>()
        every { observar.ejecutar() } returns flujoEstado
        val viewModel = AutenticacionViewModel(
            iniciarSesionCasoUso = mockk<IniciarSesionCasoUso>(),
            registrarUsuarioCasoUso = mockk<RegistrarUsuarioCasoUso>(),
            cerrarSesionCasoUso = mockk<CerrarSesionCasoUso>(),
            observarEstadoSesionCasoUso = observar
        )
        advanceUntilIdle()

        viewModel.actualizarPassword("contrasena123")
        // Restauración que termina sin sesión: no es un cierre de sesión y
        // no debe borrar lo que el usuario acaba de escribir.
        flujoEstado.value = EstadoSesion.CARGANDO
        advanceUntilIdle()
        flujoEstado.value = EstadoSesion.NO_AUTENTICADO
        advanceUntilIdle()

        assertEquals("contrasena123", viewModel.estado.value.password)
        assertFalse(viewModel.estado.value.cargando)
    }

    @Test
    fun `si cerrar sesion falla se dice en pantalla`() = runTest {
        val observar = mockk<ObservarEstadoSesionCasoUso>()
        every { observar.ejecutar() } returns
            MutableStateFlow(EstadoSesion.AUTENTICADO)
        val cerrar = mockk<CerrarSesionCasoUso>()
        coEvery { cerrar.ejecutar() } throws
            IllegalStateException("Sin conexión para cerrar sesión.")
        val viewModel = AutenticacionViewModel(
            iniciarSesionCasoUso = mockk<IniciarSesionCasoUso>(),
            registrarUsuarioCasoUso = mockk<RegistrarUsuarioCasoUso>(),
            cerrarSesionCasoUso = cerrar,
            observarEstadoSesionCasoUso = observar
        )
        advanceUntilIdle()

        viewModel.cerrarSesion()
        advanceUntilIdle()

        assertEquals(
            "Sin conexión para cerrar sesión.",
            viewModel.estado.value.error
        )
    }

    @Test
    fun `si guardar la rutina construida falla no se queda construyendo`() {
        val repositorioRutina = mockk<RepositorioRutina>()
        val repositorioGimnasio = mockk<RepositorioGimnasio>()
        val repositorioEjercicio = mockk<RepositorioEjercicio>()
        val construir = mockk<ConstruirRutinaCasoUso>()
        every { repositorioRutina.observarRutinas() } returns flowOf(emptyList())
        every { repositorioGimnasio.observarGimnasio() } returns flowOf(
            Gimnasio(id = "gym-1", nombre = "Fitness Park Aljub")
        )
        every { repositorioEjercicio.observarEjercicios() } returns flowOf(emptyList())
        val rutina = Rutina(
            id = "rutina-ppl",
            nombre = "PPL lunes",
            descripcion = "Construida",
            diasSemana = listOf(1),
            bloques = emptyList()
        )
        coEvery { construir.ejecutar(1, any(), any()) } returns Result.success(rutina)
        coEvery { repositorioRutina.guardarRutina(rutina) } throws
            IllegalStateException("No se pudo escribir en el móvil.")

        val viewModel = RutinasViewModel(
            repositorioRutina = repositorioRutina,
            repositorioGimnasio = repositorioGimnasio,
            repositorioEjercicio = repositorioEjercicio,
            construirRutinaCasoUso = construir
        )
        viewModel.construirRutina(1)

        assertFalse(viewModel.estado.value.construyendo)
        assertEquals(
            "No se pudo escribir en el móvil.",
            viewModel.estado.value.error
        )
    }

    @Test
    fun `el peso objetivo del perfil acepta coma decimal`() {
        val perfil = PerfilUsuario(
            id = "usuario-1",
            email = "manu@ejemplo.com",
            nombre = "Manu"
        )
        val viewModel = PerfilViewModel(
            usuarioId = "usuario-1",
            correoSesion = "manu@ejemplo.com",
            guardarPerfilCasoUso = mockk<GuardarPerfilCasoUso>(relaxed = true),
            actualizarObjetivosCasoUso =
                mockk<ActualizarObjetivosPerfilCasoUso>(relaxed = true),
            observarPerfil = flowOf(perfil)
        )

        viewModel.actualizarCampo(CampoPerfil.PESO, "80,5")
        viewModel.actualizarCampo(CampoPerfil.ALTURA, "178,5")

        assertEquals(80.5, viewModel.estado.value.perfil?.pesoObjetivoKg ?: 0.0, 0.001)
        assertEquals(178.5, viewModel.estado.value.perfil?.alturaCm ?: 0.0, 0.001)
        assertNotNull(viewModel.estado.value.perfil)
    }
}
