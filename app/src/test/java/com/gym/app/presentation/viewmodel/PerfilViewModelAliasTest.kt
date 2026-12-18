/**
 * @file PerfilViewModelAliasTest.kt
 * @brief Pruebas del guardado de nombre y alias desde Perfil.
 *
 * Cubren el fallo que vio Manu en su móvil: en Perfil no le dejaba guardar
 * el alias. La causa era que guardar nombre/alias exigía el perfil de
 * objetivos completo, y el perfil que crea el registro nace sin peso,
 * altura, edad, sexo, factor ni objetivo.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.domain.model.PerfilUsuario
import com.gym.app.domain.repository.RepositorioPerfil
import com.gym.app.domain.usecase.perfil.ActualizarObjetivosPerfilCasoUso
import com.gym.app.domain.usecase.perfil.GuardarPerfilCasoUso
import com.gym.app.test.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/**
 * @class PerfilViewModelAliasTest
 * @brief Verifica que el alias se guarda con perfil incompleto, sin perfil
 * local previo y que borrarlo no lo resucita al reemitir el perfil.
 */
class PerfilViewModelAliasTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    /** Repositorio en memoria que recuerda el último perfil guardado. */
    private class RepositorioPerfilMemoria(
        inicial: PerfilUsuario?
    ) : RepositorioPerfil {
        val flujo = MutableStateFlow(inicial)
        var guardado: PerfilUsuario? = null

        override fun observarPerfil(id: String): Flow<PerfilUsuario?> = flujo

        override suspend fun obtenerPerfil(id: String): PerfilUsuario? = flujo.value

        override suspend fun guardarPerfil(perfil: PerfilUsuario) {
            guardado = perfil
            flujo.value = perfil
        }

        override suspend fun actualizarObjetivos(
            id: String,
            pesoObjetivoKg: Double,
            alturaCm: Double,
            edad: Int,
            sexo: String,
            factorActividad: String,
            objetivo: String
        ) {
            flujo.value = flujo.value?.copy(
                pesoObjetivoKg = pesoObjetivoKg,
                alturaCm = alturaCm,
                edad = edad,
                sexo = sexo,
                factorActividad = factorActividad,
                objetivo = objetivo
            )
        }
    }

    /** Crea el ViewModel con casos de uso reales sobre el repositorio dado. */
    private fun crearViewModel(
        repositorio: RepositorioPerfilMemoria
    ): PerfilViewModel = PerfilViewModel(
        usuarioId = "usuario-1",
        correoSesion = "manu@correo.com",
        guardarPerfilCasoUso = GuardarPerfilCasoUso(
            repositorioPerfil = repositorio,
            dispatcher = Dispatchers.Unconfined
        ),
        actualizarObjetivosCasoUso = ActualizarObjetivosPerfilCasoUso(
            repositorioPerfil = repositorio,
            dispatcher = Dispatchers.Unconfined
        ),
        observarPerfil = repositorio.flujo
    )

    @Test
    fun `guardar alias con perfil sin objetivos funciona y confirma`() {
        // Así nace el perfil al registrarse: solo id, correo y nombre.
        val repositorio = RepositorioPerfilMemoria(
            PerfilUsuario(id = "usuario-1", email = "manu@correo.com", nombre = "Manu")
        )
        val viewModel = crearViewModel(repositorio)

        viewModel.actualizarAlias("manu_gym")
        viewModel.guardarPerfilCompleto()

        assertNull(viewModel.estado.value.error)
        assertNotNull(viewModel.estado.value.mensajeExito)
        assertEquals("manu_gym", repositorio.guardado?.alias)
        assertEquals("Manu", repositorio.guardado?.nombre)
    }

    @Test
    fun `guardar alias sin perfil local previo lo crea con la sesion`() {
        val repositorio = RepositorioPerfilMemoria(inicial = null)
        val viewModel = crearViewModel(repositorio)

        viewModel.actualizarNombre("Manu")
        viewModel.actualizarAlias("takelo")
        viewModel.guardarPerfilCompleto()

        assertNull(viewModel.estado.value.error)
        assertEquals("usuario-1", repositorio.guardado?.id)
        assertEquals("manu@correo.com", repositorio.guardado?.email)
        assertEquals("takelo", repositorio.guardado?.alias)
    }

    @Test
    fun `borrar el alias no lo resucita cuando el perfil reemite`() {
        val repositorio = RepositorioPerfilMemoria(
            PerfilUsuario(
                id = "usuario-1",
                email = "manu@correo.com",
                nombre = "Manu",
                alias = "manu_gym"
            )
        )
        val viewModel = crearViewModel(repositorio)
        assertEquals("manu_gym", viewModel.estado.value.aliasEditado)

        viewModel.actualizarAlias("")
        // El perfil guardado vuelve a emitir con el alias antiguo.
        repositorio.flujo.value = repositorio.flujo.value?.copy(nombre = "Manu M")

        assertEquals("", viewModel.estado.value.aliasEditado)
    }

    @Test
    fun `alias invalido muestra error en lenguaje llano y no guarda`() {
        val repositorio = RepositorioPerfilMemoria(
            PerfilUsuario(id = "usuario-1", email = "manu@correo.com", nombre = "Manu")
        )
        val viewModel = crearViewModel(repositorio)

        viewModel.actualizarAlias("manu gym")
        viewModel.guardarPerfilCompleto()

        assertNotNull(viewModel.estado.value.error)
        assertNull(viewModel.estado.value.mensajeExito)
        assertNull(repositorio.guardado)
    }
}
