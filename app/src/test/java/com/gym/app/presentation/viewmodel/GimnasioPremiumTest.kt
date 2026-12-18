/**
 * @file GimnasioPremiumTest.kt
 * @brief Pruebas del aviso visible de guardado en la pantalla de Gimnasio.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.domain.model.ClubGimnasio
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class GimnasioPremiumTest
 * @brief Verifica que guardar el gimnasio deja una confirmación visible en el
 * estado y que poner un club sin preset ya no falla en silencio.
 */
class GimnasioPremiumTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val flujoGimnasio = MutableStateFlow<Gimnasio?>(null)
    private val flujoEjercicios = MutableStateFlow<List<Ejercicio>>(emptyList())

    /** Crea el ViewModel con repositorios simulados y guardado síncrono. */
    private fun crearViewModel(): GimnasioViewModel {
        val repositorioGimnasio = mockk<RepositorioGimnasio>()
        val repositorioEjercicio = mockk<RepositorioEjercicio>()
        every { repositorioGimnasio.observarGimnasio() } returns flujoGimnasio
        every { repositorioEjercicio.observarEjercicios() } returns flujoEjercicios
        coEvery { repositorioGimnasio.guardarGimnasio(any()) } answers {
            flujoGimnasio.value = firstArg()
            Unit
        }
        return GimnasioViewModel(
            repositorioGimnasio = repositorioGimnasio,
            repositorioEjercicio = repositorioEjercicio,
            dispatcherOperaciones = Dispatchers.Unconfined
        )
    }

    @Test
    fun `guardarGimnasio deja confirmacion visible y sin error`() {
        val viewModel = crearViewModel()

        viewModel.guardarGimnasio("Fitness Park Elche - Aljub", null)

        val estado = viewModel.estado.value
        assertNull(estado.error)
        assertNotNull(estado.mensajeGuardado)
        assertTrue(estado.mensajeGuardado!!.contains("Fitness Park Elche - Aljub"))
    }

    @Test
    fun `aplicarClub sin preset avisa en vez de no hacer nada`() {
        val viewModel = crearViewModel()
        val clubSinPreset = ClubGimnasio(
            id = "club-sin-preset",
            cadena = "Cadena de prueba",
            nombre = "Club de prueba",
            ciudad = "Elche",
            ambito = "Elche",
            direccion = "Calle de prueba, 1",
            horario = "L-V 6:00-23:00",
            latitud = 38.2699,
            longitud = -0.7126,
            presetId = "preset-que-no-existe",
            fuenteUrl = "https://example.invalid/club"
        )

        viewModel.aplicarClub(clubSinPreset)

        val estado = viewModel.estado.value
        assertNull(estado.mensajeGuardado)
        assertNotNull(estado.error)
        assertTrue(estado.error!!.contains("Club de prueba"))
    }

    @Test
    fun `limpiarError descarta tambien la confirmacion`() {
        val viewModel = crearViewModel()
        viewModel.guardarGimnasio("Mi gimnasio", null)
        assertNotNull(viewModel.estado.value.mensajeGuardado)

        viewModel.limpiarError()

        assertNull(viewModel.estado.value.mensajeGuardado)
        assertNull(viewModel.estado.value.error)
    }
}
