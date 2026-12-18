/**
 * @file SesionActivaCierreTest.kt
 * @brief Pruebas del bloque de cierre de la sesión en vivo: errores que no
 * se tragan, doble toque que no duplica y descanso coherente al ajustarlo.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.EjercicioConMaquina
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.OpcionSustitucion
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.domain.repository.RepositorioSerieRealizada
import com.gym.app.domain.usecase.entrenamiento.CalcularCargaSugeridaCasoUso
import com.gym.app.domain.usecase.entrenamiento.CalcularResumenSesionCasoUso
import com.gym.app.domain.usecase.entrenamiento.EditarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.EliminarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.FinalizarSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObtenerRutinaPorIdCasoUso
import com.gym.app.domain.usecase.entrenamiento.PrepararSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.RegistrarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.ResumenSesion
import com.gym.app.domain.usecase.entrenamiento.ResultadoPreparacionSesion
import com.gym.app.domain.usecase.gimnasio.AprenderMapeoManualCasoUso
import com.gym.app.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class SesionActivaCierreTest
 * @brief Verifica las guardas y errores del cierre de la sesión en vivo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SesionActivaCierreTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val obtenerRutinaPorIdCasoUso = mockk<ObtenerRutinaPorIdCasoUso>()
    private val prepararSesionActivaCasoUso = mockk<PrepararSesionActivaCasoUso>()
    private val registrarSerieCasoUso = mockk<RegistrarSerieCasoUso>()
    private val editarSerieCasoUso = mockk<EditarSerieCasoUso>()
    private val eliminarSerieCasoUso = mockk<EliminarSerieCasoUso>()
    private val finalizarSesionActivaCasoUso = mockk<FinalizarSesionActivaCasoUso>()
    private val calcularCargaSugeridaCasoUso = mockk<CalcularCargaSugeridaCasoUso>()
    private val calcularResumenSesionCasoUso = mockk<CalcularResumenSesionCasoUso>()
    private val repositorioSerieRealizada = mockk<RepositorioSerieRealizada>()
    private val repositorioGimnasio = mockk<RepositorioGimnasio>()
    private val repositorioEjercicio = mockk<RepositorioEjercicio>()
    private val aprenderMapeoManualCasoUso = mockk<AprenderMapeoManualCasoUso>(relaxed = true)

    /** Construye el ViewModel con mocks y dispatcher inmediato. */
    private fun crearViewModel(): SesionActivaViewModel = SesionActivaViewModel(
        obtenerRutinaPorIdCasoUso = obtenerRutinaPorIdCasoUso,
        prepararSesionActivaCasoUso = prepararSesionActivaCasoUso,
        registrarSerieCasoUso = registrarSerieCasoUso,
        editarSerieCasoUso = editarSerieCasoUso,
        eliminarSerieCasoUso = eliminarSerieCasoUso,
        finalizarSesionActivaCasoUso = finalizarSesionActivaCasoUso,
        calcularCargaSugeridaCasoUso = calcularCargaSugeridaCasoUso,
        calcularResumenSesionCasoUso = calcularResumenSesionCasoUso,
        repositorioSerieRealizada = repositorioSerieRealizada,
        repositorioGimnasio = repositorioGimnasio,
        repositorioEjercicio = repositorioEjercicio,
        aprenderMapeoManualCasoUso = aprenderMapeoManualCasoUso,
        userId = "usuario-1",
        dispatcher = UnconfinedTestDispatcher(TestCoroutineScheduler())
    )

    /** Rutina de prueba con un bloque y 60 s de descanso. */
    private fun crearRutina(): Rutina = Rutina(
        id = "rutina-1",
        nombre = "PPL - Pecho",
        descripcion = "Rutina de empuje",
        diasSemana = listOf(1),
        bloques = listOf(
            BloqueRutina(
                id = "bloque-1",
                ejercicioId = "ej-1",
                serie = 3,
                repeticiones = 12,
                pesoKg = 60.0,
                descansoSegundos = 60
            )
        )
    )

    /** Preparación de sesión con un ejercicio. */
    private fun crearPreparacion(): ResultadoPreparacionSesion =
        ResultadoPreparacionSesion(
            ejercicios = listOf(
                EjercicioConMaquina(
                    bloque = crearRutina().bloques.first(),
                    ejercicio = Ejercicio(
                        id = "ej-1",
                        nombre = "Press de banca",
                        grupoMuscularPrincipal = "PECHO"
                    ),
                    maquina = null
                )
            ),
            seriesTotales = 3
        )

    /** Configura el inicio correcto de la sesión. */
    private fun configurarInicio() {
        coEvery { obtenerRutinaPorIdCasoUso.ejecutar("rutina-1") } returns crearRutina()
        coEvery {
            prepararSesionActivaCasoUso.ejecutar(any())
        } returns Result.success(crearPreparacion())
        coEvery {
            repositorioSerieRealizada.observarPorSesion(any())
        } returns flowOf(emptyList())
    }

    /** Configura el registro correcto de una serie. */
    private fun configurarRegistroCorrecto() {
        coEvery {
            registrarSerieCasoUso.ejecutar(any(), "ej-1", 80.0, 12, any(), any())
        } returns Result.success(
            SerieRealizada(
                id = "serie-1",
                sesionId = "sesion-1",
                ejercicioId = "ej-1",
                numeroSerie = 1,
                pesoKg = 80.0,
                repeticiones = 12,
                fecha = 0L
            )
        )
    }

    @Test
    fun `si cargar la rutina explota se dice y se puede reintentar`() = runTest {
        var intentos = 0
        coEvery { obtenerRutinaPorIdCasoUso.ejecutar("rutina-1") } answers {
            intentos++
            if (intentos == 1) {
                throw IllegalStateException("La base de datos no responde.")
            }
            crearRutina()
        }
        coEvery {
            prepararSesionActivaCasoUso.ejecutar(any())
        } returns Result.success(crearPreparacion())
        coEvery {
            repositorioSerieRealizada.observarPorSesion(any())
        } returns flowOf(emptyList())

        val viewModel = crearViewModel()
        viewModel.iniciarSesion("rutina-1")

        // Nada de «cargando» para siempre ni pantalla muda.
        assertFalse(viewModel.estado.value.cargando)
        assertEquals("La base de datos no responde.", viewModel.estado.value.error)
        assertNull(viewModel.estado.value.sesionId)

        viewModel.iniciarSesion("rutina-1")
        assertNotNull(viewModel.estado.value.sesionId)
        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun `ajustar el descanso sin descanso no crea uno fantasma`() = runTest {
        configurarInicio()
        val viewModel = crearViewModel()
        viewModel.iniciarSesion("rutina-1")

        viewModel.ajustarDescanso(15)

        assertEquals(0, viewModel.estado.value.descansoRestante)
        assertFalse(viewModel.estado.value.descansoActivo)
        assertFalse(viewModel.estado.value.descansoTerminado)
    }

    @Test
    fun `restar el descanso hasta cero avisa y sumar lo revive`() = runTest {
        configurarInicio()
        configurarRegistroCorrecto()
        val viewModel = crearViewModel()
        viewModel.iniciarSesion("rutina-1")
        viewModel.registrarSerie("ej-1", 80.0, 12)
        assertEquals(60, viewModel.estado.value.descansoRestante)

        repeat(4) { viewModel.ajustarDescanso(-15) }

        // Terminado con aviso, no barra muerta ni desaparición silenciosa.
        assertEquals(0, viewModel.estado.value.descansoRestante)
        assertFalse(viewModel.estado.value.descansoActivo)
        assertTrue(viewModel.estado.value.descansoTerminado)

        // Restar ya terminado no hace nada; sumar revive y pone a correr.
        viewModel.ajustarDescanso(-15)
        assertTrue(viewModel.estado.value.descansoTerminado)
        viewModel.ajustarDescanso(15)
        assertEquals(15, viewModel.estado.value.descansoRestante)
        assertEquals(15, viewModel.estado.value.descansoTotal)
        assertTrue(viewModel.estado.value.descansoActivo)
        assertFalse(viewModel.estado.value.descansoTerminado)
    }

    @Test
    fun `doble toque al registrar no duplica la serie`() = runTest {
        configurarInicio()
        val puerta = CompletableDeferred<Result<SerieRealizada>>()
        coEvery {
            registrarSerieCasoUso.ejecutar(any(), "ej-1", 80.0, 12, any(), any())
        } coAnswers { puerta.await() }

        val viewModel = crearViewModel()
        viewModel.iniciarSesion("rutina-1")
        viewModel.registrarSerie("ej-1", 80.0, 12)
        assertTrue(viewModel.estado.value.guardandoSerie)

        // Segundo toque mientras la primera serie aún se está guardando.
        viewModel.registrarSerie("ej-1", 80.0, 12)
        viewModel.repetirUltimaSerie("ej-1")

        puerta.complete(
            Result.success(
                SerieRealizada(
                    id = "serie-1",
                    sesionId = "sesion-1",
                    ejercicioId = "ej-1",
                    numeroSerie = 1,
                    pesoKg = 80.0,
                    repeticiones = 12,
                    fecha = 0L
                )
            )
        )

        assertFalse(viewModel.estado.value.guardandoSerie)
        coVerify(exactly = 1) {
            registrarSerieCasoUso.ejecutar(any(), "ej-1", 80.0, 12, any(), any())
        }
    }

    @Test
    fun `finalizar dos veces solo persiste una y el resumen se reintenta`() = runTest {
        configurarInicio()
        coEvery {
            finalizarSesionActivaCasoUso.ejecutar(any(), "PPL - Pecho", "usuario-1", 0)
        } returns Result.success(Unit)
        var intentosResumen = 0
        coEvery { calcularResumenSesionCasoUso.ejecutar(any()) } answers {
            intentosResumen++
            if (intentosResumen == 1) {
                Result.failure(IllegalStateException("Resumen no disponible."))
            } else {
                Result.success(
                    ResumenSesion(
                        volumenTotalKg = 960.0,
                        seriesTotales = 1,
                        ejerciciosConUnRM = emptyList()
                    )
                )
            }
        }

        val viewModel = crearViewModel()
        viewModel.iniciarSesion("rutina-1")
        viewModel.finalizarSesion()

        // La sesión quedó guardada; el error lo dice y deja reintentar.
        assertFalse(viewModel.estado.value.finalizada)
        assertFalse(viewModel.estado.value.finalizando)
        assertTrue(
            viewModel.estado.value.error?.contains("ya quedó guardada") == true
        )

        viewModel.finalizarSesion()
        assertTrue(viewModel.estado.value.finalizada)
        assertNotNull(viewModel.estado.value.resumen)

        // Y un tercer toque ya no hace nada.
        viewModel.finalizarSesion()
        coVerify(exactly = 1) {
            finalizarSesionActivaCasoUso.ejecutar(any(), "PPL - Pecho", "usuario-1", 0)
        }
    }

    @Test
    fun `si aprender la maquina sustituta falla se dice en pantalla`() = runTest {
        configurarInicio()
        val otraMarca = Maquina(
            id = "press-hammer",
            nombre = "Press de pecho Hammer Strength",
            grupoMuscular = listOf("PECHO"),
            marca = "Hammer Strength",
            sinonimos = listOf("Press de banca")
        )
        coEvery { repositorioGimnasio.observarGimnasio() } returns flowOf(
            Gimnasio(id = "gym-1", nombre = "Mi gimnasio", maquinas = listOf(otraMarca))
        )
        coEvery { repositorioEjercicio.observarEjercicios() } returns flowOf(emptyList())
        coEvery {
            aprenderMapeoManualCasoUso.ejecutar("Press de banca", "press-hammer")
        } returns Result.failure(IllegalStateException("No se pudo guardar."))

        val viewModel = crearViewModel()
        viewModel.iniciarSesion("rutina-1")
        viewModel.pedirSustituciones("ej-1")
        val opcion = viewModel.estado.value.opcionesSustitucion
            .filterIsInstance<OpcionSustitucion.MismaMaquinaOtraMarca>().single()
        viewModel.aplicarSustitucion(opcion)

        // La sustitución se aplicó en esta sesión y el fallo se cuenta.
        assertEquals("press-hammer", viewModel.estado.value.ejercicios.first().maquina?.id)
        assertTrue(
            viewModel.estado.value.error?.contains("no se pudo guardar") == true
        )
    }
}
