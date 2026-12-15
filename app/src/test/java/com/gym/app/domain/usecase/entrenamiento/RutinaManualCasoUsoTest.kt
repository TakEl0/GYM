/**
 * @file RutinaManualCasoUsoTest.kt
 * @brief Pruebas unitarias de la creación, edición, duplicado y eliminación
 * manual de rutinas ([GuardarRutinaCasoUso], [DuplicarRutinaCasoUso] y
 * [EliminarRutinaCasoUso]).
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.repository.RepositorioRutina
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class RutinaManualCasoUsoTest
 * @brief Verifica la validación y normalización al guardar una rutina a mano,
 * que duplicar crea una copia independiente y que eliminar delega en el
 * repositorio rechazando identificadores vacíos.
 */
class RutinaManualCasoUsoTest {

    /** Repositorio en memoria para comprobar lo que se persiste de verdad. */
    private class RepositorioRutinaMemoria : RepositorioRutina {
        val rutinas = MutableStateFlow<List<Rutina>>(emptyList())

        override fun observarRutinas(): Flow<List<Rutina>> = rutinas

        override suspend fun guardarRutina(rutina: Rutina) {
            rutinas.value = rutinas.value.filter { it.id != rutina.id } + rutina
        }

        override suspend fun eliminarRutina(id: String) {
            rutinas.value = rutinas.value.filter { it.id != id }
        }
    }

    private fun bloqueValido(
        id: String = "bloque-1",
        ejercicioId: String = "ej-1"
    ): BloqueRutina = BloqueRutina(
        id = id,
        ejercicioId = ejercicioId,
        serie = 4,
        repeticiones = 10,
        pesoKg = 60.0,
        descansoSegundos = 90
    )

    private fun rutinaValida(): Rutina = Rutina(
        id = "",
        nombre = "  Empuje A  ",
        descripcion = "  Pecho, hombro y tríceps  ",
        diasSemana = listOf(4, 1, 1),
        bloques = listOf(bloqueValido(), bloqueValido(id = "", ejercicioId = "ej-2"))
    )

    @Test
    fun `guardar una rutina nueva la normaliza y genera ids`() = runTest {
        val repositorio = RepositorioRutinaMemoria()
        val casoUso = GuardarRutinaCasoUso(repositorio)

        val resultado = casoUso.ejecutar(rutinaValida())

        assertTrue(resultado.isSuccess)
        val guardada = resultado.getOrThrow()
        assertTrue(guardada.id.isNotBlank())
        assertEquals("Empuje A", guardada.nombre)
        assertEquals("Pecho, hombro y tríceps", guardada.descripcion)
        assertEquals(listOf(1, 4), guardada.diasSemana)
        assertTrue(guardada.bloques.all { it.id.isNotBlank() })
        assertEquals(listOf(guardada), repositorio.rutinas.value)
    }

    @Test
    fun `editar una rutina conserva su id y sustituye los bloques`() = runTest {
        val repositorio = RepositorioRutinaMemoria()
        val casoUso = GuardarRutinaCasoUso(repositorio)
        val original = casoUso.ejecutar(rutinaValida()).getOrThrow()

        val editada = original.copy(
            nombre = "Empuje B",
            bloques = listOf(bloqueValido(id = "bloque-nuevo", ejercicioId = "ej-3"))
        )
        val resultado = casoUso.ejecutar(editada)

        assertTrue(resultado.isSuccess)
        assertEquals(original.id, resultado.getOrThrow().id)
        assertEquals(1, repositorio.rutinas.value.size)
        assertEquals("Empuje B", repositorio.rutinas.value.single().nombre)
        assertEquals(
            listOf("ej-3"),
            repositorio.rutinas.value.single().bloques.map { it.ejercicioId }
        )
    }

    @Test
    fun `una rutina sin nombre no se guarda`() = runTest {
        val repositorio = RepositorioRutinaMemoria()
        val casoUso = GuardarRutinaCasoUso(repositorio)

        val resultado = casoUso.ejecutar(rutinaValida().copy(nombre = "   "))

        assertTrue(resultado.isFailure)
        assertEquals(
            GuardarRutinaCasoUso.MENSAJE_NOMBRE_VACIO,
            resultado.exceptionOrNull()?.message
        )
        assertTrue(repositorio.rutinas.value.isEmpty())
    }

    @Test
    fun `una rutina sin ejercicios no se guarda`() = runTest {
        val repositorio = RepositorioRutinaMemoria()
        val casoUso = GuardarRutinaCasoUso(repositorio)

        val resultado = casoUso.ejecutar(rutinaValida().copy(bloques = emptyList()))

        assertTrue(resultado.isFailure)
        assertEquals(
            GuardarRutinaCasoUso.MENSAJE_SIN_BLOQUES,
            resultado.exceptionOrNull()?.message
        )
        assertTrue(repositorio.rutinas.value.isEmpty())
    }

    @Test
    fun `un bloque con series o peso imposibles no se guarda`() = runTest {
        val repositorio = RepositorioRutinaMemoria()
        val casoUso = GuardarRutinaCasoUso(repositorio)

        val sinSeries = rutinaValida().copy(
            bloques = listOf(bloqueValido().copy(serie = 0))
        )
        val pesoNegativo = rutinaValida().copy(
            bloques = listOf(bloqueValido().copy(pesoKg = -5.0))
        )
        val sinEjercicio = rutinaValida().copy(
            bloques = listOf(bloqueValido(ejercicioId = ""))
        )

        assertEquals(
            GuardarRutinaCasoUso.MENSAJE_SERIES_INVALIDAS,
            casoUso.ejecutar(sinSeries).exceptionOrNull()?.message
        )
        assertEquals(
            GuardarRutinaCasoUso.MENSAJE_PESO_INVALIDO,
            casoUso.ejecutar(pesoNegativo).exceptionOrNull()?.message
        )
        assertEquals(
            GuardarRutinaCasoUso.MENSAJE_BLOQUE_SIN_EJERCICIO,
            casoUso.ejecutar(sinEjercicio).exceptionOrNull()?.message
        )
        assertTrue(repositorio.rutinas.value.isEmpty())
    }

    @Test
    fun `la descripcion vacia se guarda como nula y el peso corporal es valido`() =
        runTest {
            val repositorio = RepositorioRutinaMemoria()
            val casoUso = GuardarRutinaCasoUso(repositorio)
            val rutina = rutinaValida().copy(
                descripcion = "   ",
                bloques = listOf(bloqueValido().copy(pesoKg = null))
            )

            val guardada = casoUso.ejecutar(rutina).getOrThrow()

            assertNull(guardada.descripcion)
            assertNull(guardada.bloques.single().pesoKg)
        }

    @Test
    fun `duplicar crea una copia independiente con ids nuevos`() = runTest {
        val repositorio = RepositorioRutinaMemoria()
        val guardar = GuardarRutinaCasoUso(repositorio)
        val duplicar = DuplicarRutinaCasoUso(repositorio)
        val original = guardar.ejecutar(rutinaValida()).getOrThrow()

        val copia = duplicar.ejecutar(original).getOrThrow()

        assertNotEquals(original.id, copia.id)
        assertEquals("Empuje A (copia)", copia.nombre)
        assertEquals(original.diasSemana, copia.diasSemana)
        assertEquals(
            original.bloques.map { it.ejercicioId },
            copia.bloques.map { it.ejercicioId }
        )
        assertTrue(
            copia.bloques.map { it.id }
                .intersect(original.bloques.map { it.id }.toSet())
                .isEmpty()
        )
        assertEquals(2, repositorio.rutinas.value.size)
    }

    @Test
    fun `eliminar delega en el repositorio y rechaza el id vacio`() = runTest {
        val repositorio = mockk<RepositorioRutina>(relaxed = true)
        val casoUso = EliminarRutinaCasoUso(repositorio)

        assertTrue(casoUso.ejecutar("rutina-1").isSuccess)
        coVerify(exactly = 1) { repositorio.eliminarRutina("rutina-1") }

        val resultado = casoUso.ejecutar("  ")
        assertTrue(resultado.isFailure)
        assertEquals(
            EliminarRutinaCasoUso.MENSAJE_ID_VACIO,
            resultado.exceptionOrNull()?.message
        )
    }

    @Test
    fun `si el repositorio falla al guardar se devuelve el error`() = runTest {
        val repositorio = mockk<RepositorioRutina>()
        val capturada = slot<Rutina>()
        coEvery { repositorio.guardarRutina(capture(capturada)) } throws
            IllegalStateException("Disco lleno")
        val casoUso = GuardarRutinaCasoUso(repositorio)

        val resultado = casoUso.ejecutar(rutinaValida())

        assertTrue(resultado.isFailure)
        assertEquals("Disco lleno", resultado.exceptionOrNull()?.message)
        assertEquals("Empuje A", capturada.captured.nombre)
    }
}
