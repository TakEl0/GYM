/**
 * @file SesionRecuperableTest.kt
 * @brief Pruebas del entreno que sobrevive a que la app se cierre:
 * borrador local, retomar la sesión, proteger otro entreno en curso,
 * sustituciones recuperadas, descarte y cronómetros por marca de tiempo.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.BorradorSesionActiva
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.EjercicioConMaquina
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.OpcionSustitucion
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.SustitucionSesionGuardada
import com.gym.app.domain.repository.RepositorioBorradorSesion
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.domain.repository.RepositorioSerieRealizada
import com.gym.app.domain.usecase.entrenamiento.CalcularCargaSugeridaCasoUso
import com.gym.app.domain.usecase.entrenamiento.CalcularResumenSesionCasoUso
import com.gym.app.domain.usecase.entrenamiento.DescartarBorradorSesionCasoUso
import com.gym.app.domain.usecase.entrenamiento.EditarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.EliminarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.FinalizarSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObtenerRutinaPorIdCasoUso
import com.gym.app.domain.usecase.entrenamiento.PrepararSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.RegistrarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.ResumenSesion
import com.gym.app.domain.usecase.entrenamiento.ResultadoPreparacionSesion
import com.gym.app.domain.usecase.gimnasio.SugerirSustitucionesCasoUso
import com.gym.app.test.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Borrador en memoria para pruebas, con fallo inyectable al guardar. */
private class BorradorEnMemoria(
    inicial: BorradorSesionActiva? = null
) : RepositorioBorradorSesion {
    private val estado = MutableStateFlow(inicial)
    var fallarAlGuardar: Boolean = false

    override fun observarBorrador(): Flow<BorradorSesionActiva?> =
        estado.asStateFlow()

    override suspend fun leerBorrador(): BorradorSesionActiva? = estado.value

    override suspend fun guardarBorrador(borrador: BorradorSesionActiva) {
        if (fallarAlGuardar) throw IllegalStateException("disco lleno")
        estado.value = borrador
    }

    override suspend fun limpiarBorrador() {
        estado.value = null
    }

    val actual: BorradorSesionActiva? get() = estado.value
}

/**
 * @class SesionRecuperableTest
 * @brief Verifica que un entreno sin terminar se retoma tal cual y que
 * ningún camino pierde series en silencio.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SesionRecuperableTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val obtenerRutina = mockk<ObtenerRutinaPorIdCasoUso>()
    private val preparar = mockk<PrepararSesionActivaCasoUso>()
    private val registrarSerie = mockk<RegistrarSerieCasoUso>()
    private val editarSerie = mockk<EditarSerieCasoUso>()
    private val eliminarSerie = mockk<EliminarSerieCasoUso>()
    private val finalizar = mockk<FinalizarSesionActivaCasoUso>()
    private val cargaSugerida = mockk<CalcularCargaSugeridaCasoUso>()
    private val resumen = mockk<CalcularResumenSesionCasoUso>()
    private val repoSeries = mockk<RepositorioSerieRealizada>()
    private val repoGimnasio = mockk<RepositorioGimnasio>()
    private val repoEjercicio = mockk<RepositorioEjercicio>()
    private val sugerir = mockk<SugerirSustitucionesCasoUso>()

    /** Reloj falso controlable por cada prueba. */
    private var ahora = 1_000_000_000L

    private fun crearViewModel(
        borrador: BorradorEnMemoria
    ): SesionActivaViewModel = SesionActivaViewModel(
        obtenerRutinaPorIdCasoUso = obtenerRutina,
        prepararSesionActivaCasoUso = preparar,
        registrarSerieCasoUso = registrarSerie,
        editarSerieCasoUso = editarSerie,
        eliminarSerieCasoUso = eliminarSerie,
        finalizarSesionActivaCasoUso = finalizar,
        calcularCargaSugeridaCasoUso = cargaSugerida,
        calcularResumenSesionCasoUso = resumen,
        repositorioSerieRealizada = repoSeries,
        repositorioGimnasio = repoGimnasio,
        repositorioEjercicio = repoEjercicio,
        sugerirSustitucionesCasoUso = sugerir,
        userId = "usuario-1",
        repositorioBorradorSesion = borrador,
        ahoraMs = { ahora },
        dispatcher = UnconfinedTestDispatcher(TestCoroutineScheduler())
    )

    private fun rutina(id: String = "rutina-1", nombre: String = "PPL - Pecho") =
        Rutina(
            id = id,
            nombre = nombre,
            descripcion = "Empuje",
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

    private fun preparacion() = ResultadoPreparacionSesion(
        ejercicios = listOf(
            EjercicioConMaquina(
                bloque = rutina().bloques.first(),
                ejercicio = Ejercicio("ej-1", "Press de banca", "PECHO"),
                maquina = null
            )
        ),
        seriesTotales = 3
    )

    private fun serie(id: String, sesionId: String) = SerieRealizada(
        id = id,
        sesionId = sesionId,
        ejercicioId = "ej-1",
        numeroSerie = 1,
        pesoKg = 80.0,
        repeticiones = 12,
        fecha = ahora
    )

    private fun configurarInicio(
        seriesPorSesion: Map<String, List<SerieRealizada>> = emptyMap()
    ) {
        coEvery { obtenerRutina.ejecutar("rutina-1") } returns rutina()
        coEvery { preparar.ejecutar(any()) } returns
            Result.success(preparacion())
        coEvery { cargaSugerida.ejecutar(any()) } returns 60.0
        coEvery { repoSeries.observarPorSesion(any()) } answers {
            flowOf(seriesPorSesion[firstArg<String>()] ?: emptyList())
        }
    }

    private fun borradorDe(
        rutinaId: String = "rutina-1",
        sesionId: String = "sesion-guardada",
        segundosContados: Long = 600L,
        sustituciones: List<SustitucionSesionGuardada> = emptyList()
    ) = BorradorSesionActiva(
        rutinaId = rutinaId,
        sesionId = sesionId,
        nombreRutina = "PPL - Pecho",
        inicioEpochMs = ahora - 3_600_000L - segundosContados * 1_000L,
        ultimaActividadEpochMs = ahora - 3_600_000L,
        ejercicioActualId = "ej-1",
        sustituciones = sustituciones
    )

    @Test
    fun `el borrador cuenta solo el tiempo hasta la ultima actividad`() {
        val borrador = borradorDe(segundosContados = 600L)
        assertTrue(borrador.esValido)
        assertEquals(600L, borrador.segundosContados)
        // Al retomar una hora después, el cronómetro sigue en 600 s.
        assertEquals(
            ahora - 600_000L,
            borrador.inicioVirtualAlRetomar(ahora)
        )
        assertEquals("hace 1 h", borrador.textoAntiguedad(ahora))
        assertEquals(
            "ahora mismo",
            borrador.textoAntiguedad(borrador.ultimaActividadEpochMs)
        )
        assertFalse(
            borrador.copy(inicioEpochMs = 0L).esValido
        )
    }

    @Test
    fun `empezar un entreno guarda su borrador en el movil`() = runTest {
        configurarInicio()
        val borrador = BorradorEnMemoria()
        val viewModel = crearViewModel(borrador)

        viewModel.iniciarSesion("rutina-1")

        val estado = viewModel.estado.value
        assertFalse(estado.sesionReanudada)
        assertEquals(estado.sesionId, borrador.actual?.sesionId)
        assertEquals("rutina-1", borrador.actual?.rutinaId)
        assertEquals("PPL - Pecho", borrador.actual?.nombreRutina)
    }

    @Test
    fun `si la app se cerro el entreno se retoma con series y cronometro`() =
        runTest {
            val guardada = serie("serie-1", "sesion-guardada")
            configurarInicio(mapOf("sesion-guardada" to listOf(guardada)))
            val borrador = BorradorEnMemoria(borradorDe())
            val viewModel = crearViewModel(borrador)

            viewModel.iniciarSesion("rutina-1")

            val estado = viewModel.estado.value
            assertTrue(estado.sesionReanudada)
            assertEquals("sesion-guardada", estado.sesionId)
            assertEquals(listOf(guardada), estado.series)
            // 10 min contados; la hora con la app cerrada no suma.
            assertEquals(600L, estado.segundosTranscurridos)
            assertEquals("ej-1", estado.ejercicioActualId)
            assertNull(estado.error)
        }

    @Test
    fun `otro entreno sin terminar con series no se pisa en silencio`() =
        runTest {
            configurarInicio(
                mapOf(
                    "sesion-otra" to listOf(
                        serie("s1", "sesion-otra"),
                        serie("s2", "sesion-otra")
                    )
                )
            )
            val borrador = BorradorEnMemoria(
                borradorDe(rutinaId = "rutina-2", sesionId = "sesion-otra")
            )
            val viewModel = crearViewModel(borrador)

            viewModel.iniciarSesion("rutina-1")

            val estado = viewModel.estado.value
            assertNull(estado.sesionId)
            assertFalse(estado.cargando)
            assertTrue(estado.error!!.contains("sin terminar"))
            assertTrue(estado.error!!.contains("Inicio"))
            // El borrador anterior sigue intacto.
            assertEquals("sesion-otra", borrador.actual?.sesionId)
        }

    @Test
    fun `otro entreno sin series se reemplaza sin bloquear`() = runTest {
        configurarInicio()
        val borrador = BorradorEnMemoria(
            borradorDe(rutinaId = "rutina-2", sesionId = "sesion-vacia")
        )
        val viewModel = crearViewModel(borrador)

        viewModel.iniciarSesion("rutina-1")

        assertFalse(viewModel.estado.value.sesionReanudada)
        assertEquals("rutina-1", borrador.actual?.rutinaId)
    }

    @Test
    fun `registrar una serie actualiza el borrador y arranca el descanso`() =
        runTest {
            configurarInicio()
            coEvery {
                registrarSerie.ejecutar(any(), "ej-1", 80.0, 12, any(), any())
            } returns Result.success(serie("serie-1", "sesion-x"))
            val borrador = BorradorEnMemoria()
            val viewModel = crearViewModel(borrador)
            viewModel.iniciarSesion("rutina-1")

            ahora += 120_000L
            viewModel.registrarSerie("ej-1", 80.0, 12)

            assertEquals(60, viewModel.estado.value.descansoRestante)
            assertEquals("ej-1", borrador.actual?.ejercicioActualId)
            assertEquals(120L, borrador.actual?.segundosContados)
            assertEquals(ahora, borrador.actual?.ultimaActividadEpochMs)
        }

    @Test
    fun `si el borrador no se puede guardar se avisa y el entreno sigue`() =
        runTest {
            configurarInicio()
            val borrador = BorradorEnMemoria().apply { fallarAlGuardar = true }
            val viewModel = crearViewModel(borrador)

            viewModel.iniciarSesion("rutina-1")

            val estado = viewModel.estado.value
            assertTrue(estado.sesionId != null)
            assertTrue(estado.error!!.contains("no se pudo guardar"))
        }

    @Test
    fun `la sustitucion por maquina ocupada se recupera al retomar`() =
        runTest {
            configurarInicio()
            val sustituto = Ejercicio("ej-2", "Press en máquina", "PECHO")
            val maquina = Maquina(id = "maq-9", nombre = "Press guiado")
            coEvery { repoEjercicio.observarEjercicios() } returns
                flowOf(listOf(sustituto))
            coEvery { repoGimnasio.observarGimnasio() } returns flowOf(
                Gimnasio("gym-1", "Fitness Park", maquinas = listOf(maquina))
            )
            val borrador = BorradorEnMemoria(
                borradorDe(
                    sustituciones = listOf(
                        SustitucionSesionGuardada("ej-1", "ej-2", "maq-9")
                    )
                )
            )
            val viewModel = crearViewModel(borrador)

            viewModel.iniciarSesion("rutina-1")

            val ejercicio = viewModel.estado.value.ejercicios.single()
            assertEquals("ej-2", ejercicio.bloque.ejercicioId)
            assertEquals("ej-1", ejercicio.ejercicioOriginalId)
            assertEquals("maq-9", ejercicio.maquina?.id)
            assertTrue("ej-1" in ejercicio.idsParaSeries)
            assertTrue("ej-2" in ejercicio.idsParaSeries)
        }

    @Test
    fun `aplicar una sustitucion la deja guardada en el borrador`() =
        runTest {
            configurarInicio()
            val sustituto = Ejercicio("ej-2", "Press en máquina", "PECHO")
            coEvery { repoGimnasio.observarGimnasio() } returns flowOf(
                Gimnasio("gym-1", "Fitness Park")
            )
            coEvery { repoEjercicio.observarEjercicios() } returns
                flowOf(listOf(sustituto))
            coEvery {
                sugerir.ejecutar(any(), any(), any(), any(), any())
            } returns listOf(
                OpcionSustitucion.EjercicioSimilar(
                    sustituto, null, "Mismo músculo"
                )
            )
            val borrador = BorradorEnMemoria()
            val viewModel = crearViewModel(borrador)
            viewModel.iniciarSesion("rutina-1")

            viewModel.pedirSustituciones("ej-1")
            viewModel.aplicarSustitucion(
                viewModel.estado.value.opcionesSustitucion.single()
            )

            assertEquals(
                listOf(SustitucionSesionGuardada("ej-1", "ej-2", null)),
                borrador.actual?.sustituciones
            )
        }

    @Test
    fun `finalizar limpia el borrador`() = runTest {
        configurarInicio()
        coEvery {
            finalizar.ejecutar(any(), "PPL - Pecho", "usuario-1", any())
        } returns Result.success(Unit)
        coEvery { resumen.ejecutar(any()) } returns Result.success(
            ResumenSesion(volumenTotalKg = 960.0, seriesTotales = 1,
                ejerciciosConUnRM = emptyList())
        )
        val borrador = BorradorEnMemoria(borradorDe())
        val viewModel = crearViewModel(borrador)
        viewModel.iniciarSesion("rutina-1")

        viewModel.finalizarSesion()

        assertTrue(viewModel.estado.value.finalizada)
        assertNull(borrador.actual)
        // La duración sale del cronómetro retomado: 600 s = 10 min.
        coVerify {
            finalizar.ejecutar("sesion-guardada", "PPL - Pecho", "usuario-1", 10)
        }
    }

    @Test
    fun `descartar borra las series y el borrador`() = runTest {
        val borrador = BorradorEnMemoria(borradorDe())
        coEvery { repoSeries.observarPorSesion("sesion-guardada") } returns
            flowOf(
                listOf(
                    serie("s1", "sesion-guardada"),
                    serie("s2", "sesion-guardada")
                )
            )
        coEvery { repoSeries.eliminarSerie(any()) } returns Unit

        val resultado = DescartarBorradorSesionCasoUso(
            borrador, repoSeries
        ).ejecutar()

        assertTrue(resultado.isSuccess)
        coVerify { repoSeries.eliminarSerie("s1") }
        coVerify { repoSeries.eliminarSerie("s2") }
        assertNull(borrador.actual)
    }

    @Test
    fun `el descanso se calcula por marca de tiempo y no por ticks`() =
        runTest {
            configurarInicio()
            coEvery {
                registrarSerie.ejecutar(any(), "ej-1", 80.0, 12, any(), any())
            } returns Result.success(serie("serie-1", "sesion-x"))
            val borrador = BorradorEnMemoria()
            val viewModel = crearViewModel(borrador)
            viewModel.iniciarSesion("rutina-1")
            viewModel.registrarSerie("ej-1", 80.0, 12)
            assertEquals(60, viewModel.estado.value.descansoRestante)

            // Pantalla apagada 45 s: al pausar quedan 15, no 60.
            ahora += 45_000L
            viewModel.pausarReanudarDescanso()
            assertEquals(15, viewModel.estado.value.descansoRestante)
            assertFalse(viewModel.estado.value.descansoActivo)

            // En pausa el tiempo no corre aunque pase una hora.
            ahora += 3_600_000L
            viewModel.ajustarDescanso(15)
            assertEquals(30, viewModel.estado.value.descansoRestante)

            // Reanudar y sumar mueve el fin real.
            viewModel.pausarReanudarDescanso()
            ahora += 10_000L
            viewModel.ajustarDescanso(-20)
            assertEquals(0, viewModel.estado.value.descansoRestante)
            assertTrue(viewModel.estado.value.descansoTerminado)
        }
}
