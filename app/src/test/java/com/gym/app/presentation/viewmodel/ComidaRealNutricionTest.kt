/**
 * @file ComidaRealNutricionTest.kt
 * @brief Pruebas del registro de la comida real en Nutrición.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioIngestaFake
import com.gym.app.data.repository.RepositorioPlanComidaFake
import com.gym.app.domain.model.Alimento
import com.gym.app.domain.model.IngestaRegistrada
import com.gym.app.domain.model.IngredienteToma
import com.gym.app.domain.model.PlanComida
import com.gym.app.domain.model.Toma
import com.gym.app.domain.model.momentoDiaComidaReal
import com.gym.app.domain.model.parsearNumeroComidaReal
import com.gym.app.domain.model.totalesComidaReal
import com.gym.app.domain.model.validarComidaReal
import com.gym.app.test.MainDispatcherRule
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class ComidaRealNutricionTest
 * @brief Verifica validación con coma decimal, registro manual,
 * totales sin plan, borrado y registro de la toma del plan sin
 * duplicarla en silencio.
 */
class ComidaRealNutricionTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val hoy: LocalDate = LocalDate.now()

    @Test
    fun `la coma decimal se parsea como decimal y nunca como miles`() {
        assertEquals(62.5, parsearNumeroComidaReal("62,5", 10_000.0) ?: -1.0, 0.001)
        assertEquals(650.0, parsearNumeroComidaReal(" 650 ", 10_000.0) ?: -1.0, 0.001)
        assertNull(parsearNumeroComidaReal("", 10_000.0))
        assertNull(parsearNumeroComidaReal("abc", 10_000.0))
        assertNull(parsearNumeroComidaReal("-5", 10_000.0))
        assertNull(parsearNumeroComidaReal("99999", 10_000.0))
    }

    @Test
    fun `validar exige kcal y macros validos si se escriben`() {
        assertTrue(
            validarComidaReal("", Toma.TIPO_COMIDA, "", "", "", "").isFailure
        )
        assertTrue(
            validarComidaReal("", Toma.TIPO_COMIDA, "0", "", "", "").isFailure
        )
        assertTrue(
            validarComidaReal("Pollo", Toma.TIPO_COMIDA, "650", "mucho", "", "")
                .isFailure
        )
        val validada = validarComidaReal(
            "", Toma.TIPO_CENA, "62,5", "12,5", "", ""
        ).getOrThrow()
        assertEquals("Cena", validada.nombre)
        assertEquals(62.5, validada.kcal, 0.001)
        assertEquals(12.5, validada.proteinasG, 0.001)
        assertEquals(0.0, validada.carbohidratosG, 0.001)
    }

    @Test
    fun `momento del dia segun la hora`() {
        assertEquals("MAÑANA", momentoDiaComidaReal(LocalTime.of(9, 0)))
        assertEquals("TARDE", momentoDiaComidaReal(LocalTime.of(15, 0)))
        assertEquals("NOCHE", momentoDiaComidaReal(LocalTime.of(22, 0)))
    }

    @Test
    fun `registrar comida a mano actualiza lista y totales sin plan`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake()
        )
        assertNull(viewModel.estado.value.planHoy)
        assertEquals(0, viewModel.estado.value.totalesComidaReal.numeroComidas)

        val guardada = viewModel.registrarComidaReal(
            nombre = "Pollo con arroz",
            tipoIngesta = Toma.TIPO_COMIDA,
            kcalTexto = "650,5",
            proteinasTexto = "45",
            carbohidratosTexto = "70",
            grasasTexto = "12,5"
        )

        assertTrue(guardada)
        val estado = viewModel.estado.value
        assertEquals(1, estado.ingestasHoy.size)
        assertEquals("Pollo con arroz", estado.ingestasHoy[0].nombre)
        assertEquals(IngestaRegistrada.ORIGEN_MANUAL, estado.ingestasHoy[0].origen)
        assertEquals(650.5, estado.totalesComidaReal.kcal, 0.001)
        assertEquals(45.0, estado.totalesComidaReal.proteinasG, 0.001)
        assertNotNull(estado.mensajeComida)
        assertNull(estado.error)
    }

    @Test
    fun `comida invalida no se guarda y el error se ve`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake()
        )

        val guardada = viewModel.registrarComidaReal(
            nombre = "Algo",
            tipoIngesta = Toma.TIPO_COMIDA,
            kcalTexto = "",
            proteinasTexto = "",
            carbohidratosTexto = "",
            grasasTexto = ""
        )

        assertFalse(guardada)
        assertTrue(viewModel.estado.value.ingestasHoy.isEmpty())
        assertNotNull(viewModel.estado.value.error)
    }

    @Test
    fun `borrar una comida recalcula los totales`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake()
        )
        viewModel.registrarComidaReal(
            "Desayuno fuerte", Toma.TIPO_DESAYUNO, "500", "30", "", ""
        )
        viewModel.registrarComidaReal(
            "Comida", Toma.TIPO_COMIDA, "700", "50", "", ""
        )
        assertEquals(1200.0, viewModel.estado.value.totalesComidaReal.kcal, 0.001)

        val idDesayuno = viewModel.estado.value.ingestasHoy
            .first { it.tipoIngesta == Toma.TIPO_DESAYUNO }.id
        viewModel.eliminarComidaReal(idDesayuno)

        assertEquals(1, viewModel.estado.value.ingestasHoy.size)
        assertEquals(700.0, viewModel.estado.value.totalesComidaReal.kcal, 0.001)
        assertEquals(
            totalesComidaReal(viewModel.estado.value.ingestasHoy),
            viewModel.estado.value.totalesComidaReal
        )
    }

    @Test
    fun `registrar la toma del plan suma al resumen y no se duplica`() {
        val repositorioPlan = RepositorioPlanComidaFake()
        val viewModel = NutricionViewModel(
            repositorioPlan,
            RepositorioIngestaFake()
        )
        val pechuga = Alimento(
            id = "alimento-pechuga",
            nombre = "Pechuga de pollo",
            kcalPor100g = 120.0,
            proteinasPor100g = 25.0,
            carbohidratosPor100g = 0.0,
            grasasPor100g = 0.0
        )
        runBlocking {
            repositorioPlan.guardarPlan(
                PlanComida(
                    id = "plan-hoy",
                    nombre = "Plan de hoy",
                    fecha = hoy,
                    tomas = listOf(
                        Toma(
                            id = "toma-comida",
                            tipoIngesta = Toma.TIPO_COMIDA,
                            orden = 1,
                            ingredientes = listOf(
                                IngredienteToma(
                                    id = "ingrediente-pechuga",
                                    alimentoId = pechuga.id,
                                    nombre = "Pechuga de pollo",
                                    cantidadGramos = 200.0,
                                    pesaje = IngredienteToma.PESAJE_CRUDO,
                                    origenPlan = true,
                                    alimentoResuelto = pechuga
                                )
                            )
                        )
                    )
                )
            )
        }
        assertEquals(0.0, viewModel.estado.value.resumen?.kcalConsumidas ?: -1.0, 0.001)

        viewModel.registrarTomaPlanComoComida(Toma.TIPO_COMIDA)

        assertEquals(1, viewModel.estado.value.ingestasHoy.size)
        assertEquals(240.0, viewModel.estado.value.totalesComidaReal.kcal, 0.001)
        assertEquals(240.0, viewModel.estado.value.resumen?.kcalConsumidas ?: -1.0, 0.001)
        assertEquals(50.0, viewModel.estado.value.resumen?.proteinasConsumidasG ?: -1.0, 0.001)

        // Segundo toque: no duplica y lo dice.
        viewModel.registrarTomaPlanComoComida(Toma.TIPO_COMIDA)
        assertEquals(1, viewModel.estado.value.ingestasHoy.size)
        assertNotNull(viewModel.estado.value.error)
    }

    @Test
    fun `registrar toma sin plan avisa en vez de guardar nada`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake()
        )

        viewModel.registrarTomaPlanComoComida(Toma.TIPO_CENA)

        assertTrue(viewModel.estado.value.ingestasHoy.isEmpty())
        assertNotNull(viewModel.estado.value.error)
    }
}
