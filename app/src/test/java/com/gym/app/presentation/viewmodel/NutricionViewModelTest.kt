/**
 * @file NutricionViewModelTest.kt
 * @brief Pruebas unitarias del ViewModel de la pantalla de Nutrición.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioIngestaFake
import com.gym.app.data.repository.RepositorioPlanComidaFake
import com.gym.app.domain.model.AdherenciaComida
import com.gym.app.domain.model.Alimento
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.IngestaRegistrada
import com.gym.app.domain.model.IngredienteToma
import com.gym.app.domain.model.PlanComida
import com.gym.app.domain.model.TIPOS_TOMA_FIJOS_ADHERENCIA
import com.gym.app.domain.model.Toma
import com.gym.app.domain.repository.RepositorioAdherencia
import com.gym.app.test.MainDispatcherRule
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class NutricionViewModelTest
 * @brief Verifica la carga del plan de hoy, la construcción del resumen
 * nutricional y el rebalanceo intra-día con los repositorios Fake.
 */
class NutricionViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    /** Fecha de referencia: coincide con la fecha observada por el ViewModel. */
    private val hoy: LocalDate = LocalDate.now()

    /**
     * @brief Construye un plan de hoy con macros conocidos: 550 kcal totales,
     * 50 g de proteína, 75 g de CH y 0 g de grasa.
     */
    private fun crearPlan(): PlanComida {
        val pechuga = Alimento(
            id = "alimento-pechuga",
            nombre = "Pechuga de pollo",
            kcalPor100g = 120.0,
            proteinasPor100g = 25.0,
            carbohidratosPor100g = 0.0,
            grasasPor100g = 0.0
        )
        val panecillo = Alimento(
            id = "alimento-panecillo",
            nombre = "Panecillo integral",
            kcalPor100g = 200.0,
            proteinasPor100g = 0.0,
            carbohidratosPor100g = 50.0,
            grasasPor100g = 0.0
        )
        val arroz = Alimento(
            id = "alimento-arroz",
            nombre = "Arroz blanco",
            kcalPor100g = 110.0,
            proteinasPor100g = 0.0,
            carbohidratosPor100g = 25.0,
            grasasPor100g = 0.0
        )
        fun ingrediente(nombre: String, gramos: Double, alimento: Alimento) = IngredienteToma(
            id = "ingrediente-${nombre}",
            alimentoId = alimento.id,
            nombre = nombre,
            cantidadGramos = gramos,
            pesaje = IngredienteToma.PESAJE_CRUDO,
            origenPlan = true,
            alimentoResuelto = alimento
        )
        return PlanComida(
            id = "plan-hoy",
            nombre = "Plan de hoy",
            fecha = hoy,
            tomas = listOf(
                Toma(
                    id = "toma-desayuno",
                    tipoIngesta = Toma.TIPO_DESAYUNO,
                    orden = 1,
                    ingredientes = listOf(ingrediente("Pechuga de pollo", 100.0, pechuga))
                ),
                Toma(
                    id = "toma-comida",
                    tipoIngesta = Toma.TIPO_COMIDA,
                    orden = 2,
                    ingredientes = listOf(ingrediente("Pechuga de pollo", 100.0, pechuga))
                ),
                Toma(
                    id = "toma-merienda",
                    tipoIngesta = Toma.TIPO_MERIENDA,
                    orden = 3,
                    ingredientes = listOf(ingrediente("Panecillo integral", 100.0, panecillo))
                ),
                Toma(
                    id = "toma-cena",
                    tipoIngesta = Toma.TIPO_CENA,
                    orden = 4,
                    ingredientes = listOf(ingrediente("Arroz blanco", 100.0, arroz))
                )
            )
        )
    }

    /**
     * @brief Construye una ingesta consumida de hoy con los macros indicados.
     */
    private fun crearIngesta(
        proteinas: Double,
        carbohidratos: Double,
        grasas: Double,
        kcal: Double,
        tipoIngesta: String = Toma.TIPO_COMIDA
    ): IngestaRegistrada = IngestaRegistrada(
        id = "ingesta-${UUID.randomUUID()}",
        userId = "usuario-1",
        nombre = "Ingesta de prueba",
        kcal = kcal,
        proteinasG = proteinas,
        carbohidratosG = carbohidratos,
        grasasG = grasas,
        tipoIngesta = tipoIngesta,
        fecha = hoy,
        momentoDia = "TARDE",
        origen = IngestaRegistrada.ORIGEN_MANUAL
    )

    @Test
    fun `estado inicial termina la carga sin plan`() {
        val viewModel = NutricionViewModel(RepositorioPlanComidaFake(), RepositorioIngestaFake())

        assertEquals(false, viewModel.estado.value.cargando)
        assertNull(viewModel.estado.value.planHoy)
        assertTrue(viewModel.estado.value.ingestasHoy.isEmpty())
        assertNull(viewModel.estado.value.resumen)
    }

    @Test
    fun `carga el plan de hoy y calcula el resumen nutricional`() {
        val repositorioPlan = RepositorioPlanComidaFake()
        val repositorioIngesta = RepositorioIngestaFake()
        val viewModel = NutricionViewModel(repositorioPlan, repositorioIngesta)

        runBlocking {
            repositorioPlan.guardarPlan(crearPlan())
            repositorioIngesta.registrarIngesta(
                crearIngesta(proteinas = 50.0, carbohidratos = 75.0, grasas = 0.0, kcal = 550.0)
            )
        }

        assertEquals("plan-hoy", viewModel.estado.value.planHoy?.id)
        assertEquals(550.0, viewModel.estado.value.resumen?.kcalConsumidas ?: 0.0, 0.001)
        assertEquals(550.0, viewModel.estado.value.resumen?.kcalObjetivo ?: 0.0, 0.001)
        assertEquals(0.0, viewModel.estado.value.resumen?.kcalRestantes ?: 1.0, 0.001)
        assertEquals(false, viewModel.estado.value.cargando)
    }

    @Test
    fun `rebalancear con desvio propone ajustes y los expone en el estado`() {
        val repositorioPlan = RepositorioPlanComidaFake()
        val repositorioIngesta = RepositorioIngestaFake()
        val viewModel = NutricionViewModel(repositorioPlan, repositorioIngesta)

        runBlocking {
            repositorioPlan.guardarPlan(crearPlan())
            // Exceso de carbohidratos frente a lo planificado.
            repositorioIngesta.registrarIngesta(
                crearIngesta(proteinas = 60.0, carbohidratos = 120.0, grasas = 20.0, kcal = 950.0)
            )
        }

        viewModel.rebalancear()

        val ajustes = viewModel.estado.value.ajustesRebalanceo
        assertTrue(ajustes.isNotEmpty())
        assertEquals(Toma.TIPO_DESAYUNO, ajustes[0].tipoIngesta)
        assertTrue(ajustes[0].cambios.any { it.contains("panecillo") && it.contains("merienda") })
        assertNull(viewModel.estado.value.error)
        assertEquals(false, viewModel.estado.value.rebalanceando)
    }

    @Test
    fun `rebalancear sin plan no hace nada`() {
        val viewModel = NutricionViewModel(RepositorioPlanComidaFake(), RepositorioIngestaFake())

        viewModel.rebalancear()

        assertTrue(viewModel.estado.value.ajustesRebalanceo.isEmpty())
        assertNull(viewModel.estado.value.planHoy)
    }

    @Test
    fun `descartarAjustes limpia los ajustes propuestos`() {
        val repositorioPlan = RepositorioPlanComidaFake()
        val repositorioIngesta = RepositorioIngestaFake()
        val viewModel = NutricionViewModel(repositorioPlan, repositorioIngesta)

        runBlocking {
            repositorioPlan.guardarPlan(crearPlan())
            repositorioIngesta.registrarIngesta(
                crearIngesta(proteinas = 60.0, carbohidratos = 120.0, grasas = 20.0, kcal = 950.0)
            )
        }
        viewModel.rebalancear()
        assertTrue(viewModel.estado.value.ajustesRebalanceo.isNotEmpty())

        viewModel.descartarAjustes()

        assertTrue(viewModel.estado.value.ajustesRebalanceo.isEmpty())
    }

    @Test
    fun `registrar una ingesta en el repositorio actualiza el estado de forma reactiva`() {
        val repositorioPlan = RepositorioPlanComidaFake()
        val repositorioIngesta = RepositorioIngestaFake()
        val viewModel = NutricionViewModel(repositorioPlan, repositorioIngesta)

        runBlocking { repositorioPlan.guardarPlan(crearPlan()) }
        assertEquals(0.0, viewModel.estado.value.resumen?.kcalConsumidas ?: -1.0, 0.001)

        runBlocking {
            repositorioIngesta.registrarIngesta(
                crearIngesta(proteinas = 50.0, carbohidratos = 75.0, grasas = 0.0, kcal = 550.0)
            )
        }

        assertNotNull(viewModel.estado.value.resumen)
        assertEquals(550.0, viewModel.estado.value.resumen?.kcalConsumidas ?: 0.0, 0.001)
        assertEquals(1, viewModel.estado.value.ingestasHoy.size)
    }

    @Test
    fun `marcar adherencia se refleja en el estado y repetir el estado lo desmarca`() {
        val repositorioAdherencia = RepositorioAdherenciaFake()
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake(),
            repositorioAdherencia = repositorioAdherencia
        )

        viewModel.marcarAdherencia(Toma.TIPO_DESAYUNO, EstadoAdherencia.CUMPLE)
        assertEquals(
            EstadoAdherencia.CUMPLE,
            viewModel.estado.value.adherenciaHoy[Toma.TIPO_DESAYUNO]
        )

        // Cambiar a otro estado sustituye la marca, no la duplica.
        viewModel.marcarAdherencia(Toma.TIPO_DESAYUNO, EstadoAdherencia.LIBRE)
        assertEquals(
            EstadoAdherencia.LIBRE,
            viewModel.estado.value.adherenciaHoy[Toma.TIPO_DESAYUNO]
        )
        assertEquals(1, viewModel.estado.value.adherenciaHoy.size)

        // Pulsar el mismo estado quita la marca.
        viewModel.marcarAdherencia(Toma.TIPO_DESAYUNO, EstadoAdherencia.LIBRE)
        assertTrue(viewModel.estado.value.adherenciaHoy.isEmpty())
        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun `sin plan importado se puede marcar adherencia en las tomas fijas`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake(),
            repositorioAdherencia = RepositorioAdherenciaFake()
        )

        // Sin dieta importada no hay plan, pero las tomas fijas están disponibles.
        assertNull(viewModel.estado.value.planHoy)
        assertEquals(
            listOf(
                Toma.TIPO_DESAYUNO,
                Toma.TIPO_MEDIA_MAÑANA,
                Toma.TIPO_COMIDA,
                Toma.TIPO_MERIENDA,
                Toma.TIPO_CENA
            ),
            TIPOS_TOMA_FIJOS_ADHERENCIA
        )

        // Marcar el almuerzo y la cena se guarda igual que con plan.
        viewModel.marcarAdherencia(Toma.TIPO_MEDIA_MAÑANA, EstadoAdherencia.CUMPLE)
        viewModel.marcarAdherencia(Toma.TIPO_CENA, EstadoAdherencia.NO_CUMPLE)
        assertEquals(
            EstadoAdherencia.CUMPLE,
            viewModel.estado.value.adherenciaHoy[Toma.TIPO_MEDIA_MAÑANA]
        )
        assertEquals(
            EstadoAdherencia.NO_CUMPLE,
            viewModel.estado.value.adherenciaHoy[Toma.TIPO_CENA]
        )
        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun `el resumen semanal cuenta las marcas de la semana sin penalizar la libre`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake(),
            repositorioAdherencia = RepositorioAdherenciaFake()
        )

        // Sin marcas, no hay porcentaje engañoso.
        assertEquals(0, viewModel.estado.value.resumenSemanalAdherencia.totalMarcas)
        assertNull(viewModel.estado.value.resumenSemanalAdherencia.porcentajeCumplimiento)

        // Hoy siempre cae dentro de la semana actual (lunes a domingo).
        viewModel.marcarAdherencia(Toma.TIPO_DESAYUNO, EstadoAdherencia.CUMPLE)
        viewModel.marcarAdherencia(Toma.TIPO_COMIDA, EstadoAdherencia.CUMPLE)
        viewModel.marcarAdherencia(Toma.TIPO_MERIENDA, EstadoAdherencia.LIBRE)
        viewModel.marcarAdherencia(Toma.TIPO_CENA, EstadoAdherencia.NO_CUMPLE)

        val resumen = viewModel.estado.value.resumenSemanalAdherencia
        assertEquals(2, resumen.cumple)
        assertEquals(1, resumen.libre)
        assertEquals(1, resumen.noCumple)
        // 2 / (2 + 1) = 67 %; la libre no entra en el denominador.
        assertEquals(67, resumen.porcentajeCumplimiento)
        assertNull(viewModel.estado.value.error)
    }

    /** Repositorio de adherencia en memoria solo para estos tests. */
    private class RepositorioAdherenciaFake : RepositorioAdherencia {
        private val marcas = MutableStateFlow<List<AdherenciaComida>>(emptyList())

        override suspend fun marcar(
            fechaDia: LocalDate,
            tipoIngesta: String,
            estado: EstadoAdherencia,
            nota: String?
        ) {
            marcas.value = marcas.value.filterNot {
                it.fechaDia == fechaDia.toString() && it.tipoIngesta == tipoIngesta
            } + AdherenciaComida(fechaDia.toString(), tipoIngesta, estado, nota)
        }

        override suspend fun desmarcar(fechaDia: LocalDate, tipoIngesta: String) {
            marcas.value = marcas.value.filterNot {
                it.fechaDia == fechaDia.toString() && it.tipoIngesta == tipoIngesta
            }
        }

        override fun observarDia(fechaDia: LocalDate): Flow<List<AdherenciaComida>> =
            marcas.map { lista -> lista.filter { it.fechaDia == fechaDia.toString() } }

        override fun observarRango(
            desde: LocalDate,
            hasta: LocalDate
        ): Flow<List<AdherenciaComida>> = marcas.map { lista ->
            lista.filter { it.fechaDia >= desde.toString() && it.fechaDia <= hasta.toString() }
        }
    }
}