/**
 * @file EntrenadorTecnicaPremiumTardeTest.kt
 * @brief Pruebas de respuesta visible ante fallos en Entrenador y Técnica.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.repository.DetectorPuntosCorporales
import com.gym.app.domain.repository.RepositorioAnalisisTecnica
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioSesionEntrenamiento
import com.gym.app.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class EntrenadorTecnicaPremiumTardeTest
 * @brief Verifica que un fallo al analizar en Entrenador no deja la pantalla
 * «cargando» para siempre y que borrar un análisis de técnica que falla
 * deja un mensaje visible en vez de fallar en silencio.
 */
class EntrenadorTecnicaPremiumTardeTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    @Test
    fun `entrenador deja de cargar y enseña el error si leer sesiones falla`() {
        val repositorioSesiones = mockk<RepositorioSesionEntrenamiento>()
        every { repositorioSesiones.observarSesiones(any(), any()) } returns
            flow { throw IllegalStateException("base de datos ocupada") }
        val contenedor = mockk<ContenedorDependencias>()
        every { contenedor.repositorioSesionEntrenamiento } returns
            repositorioSesiones

        val viewModel = EntrenadorViewModel(contenedor)

        val estado = viewModel.estado.value
        assertFalse(estado.cargando)
        assertNotNull(estado.error)
        assertTrue(estado.error!!.contains("Volver a analizar"))
    }

    @Test
    fun `borrar un analisis que falla deja mensaje visible`() {
        val detector = mockk<DetectorPuntosCorporales>()
        every { detector.estaDisponible } returns false
        val repositorioEjercicio = mockk<RepositorioEjercicio>()
        every { repositorioEjercicio.observarEjercicios() } returns emptyFlow()
        val repositorioTecnica = mockk<RepositorioAnalisisTecnica>()
        every { repositorioTecnica.observarHistorial() } returns emptyFlow()
        coEvery { repositorioTecnica.eliminar(any()) } throws
            IllegalStateException("sin espacio")
        val contenedor = mockk<ContenedorDependencias>()
        every { contenedor.detectorPuntosCorporales } returns detector
        every { contenedor.repositorioEjercicio } returns repositorioEjercicio
        every { contenedor.repositorioAnalisisTecnica } returns
            repositorioTecnica

        val viewModel = TecnicaViewModel(contenedor)
        viewModel.eliminarAnalisis("analisis-1")

        val mensaje = viewModel.estado.value.mensaje
        assertNotNull(mensaje)
        assertTrue(mensaje!!.contains("No se ha podido borrar"))
    }
}
