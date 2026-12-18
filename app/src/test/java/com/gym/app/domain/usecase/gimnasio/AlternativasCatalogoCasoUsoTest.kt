/**
 * @file AlternativasCatalogoCasoUsoTest.kt
 * @brief Pruebas del botón «Ver alternativas» del catálogo: misma máquina
 * de otra marca solo si está en el parque, ejercicios similares solo si se
 * pueden hacer con las máquinas o el material marcados, y nada inventado.
 */
package com.gym.app.domain.usecase.gimnasio

import com.gym.app.domain.model.CatalogoMaquinaria
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.OpcionSustitucion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class AlternativasCatalogoCasoUsoTest
 * @brief Verifica [AlternativasCatalogoCasoUso] sobre la prensa del catálogo.
 */
class AlternativasCatalogoCasoUsoTest {

    private val casoUso = AlternativasCatalogoCasoUso()

    private val entradaPrensa = CatalogoMaquinaria.maquinas.first { it.id == "prensa-45" }

    private val sentadillaBarra = Ejercicio(
        id = "sentadilla-barra",
        nombre = "Sentadilla con barra",
        grupoMuscularPrincipal = "CUADRICEPS",
        equipamiento = Ejercicio.EQUIPAMIENTO_BARRA
    )

    private val zancadaMancuernas = Ejercicio(
        id = "zancada-mancuernas",
        nombre = "Zancada con mancuernas",
        grupoMuscularPrincipal = "CUADRICEPS",
        equipamiento = Ejercicio.EQUIPAMIENTO_MANCUERNAS
    )

    private val sentadillaPesoCorporal = Ejercicio(
        id = "sentadilla-peso-corporal",
        nombre = "Sentadilla peso corporal",
        grupoMuscularPrincipal = "CUADRICEPS",
        equipamiento = Ejercicio.EQUIPAMIENTO_CALISTENIA
    )

    @Test
    fun `misma maquina de otra marca solo si esta en el parque`() {
        val prensaOtraMarca = Maquina(
            id = "prensa-hammer",
            nombre = "Prensa de piernas Hammer Strength",
            grupoMuscular = listOf("CUADRICEPS", "GLUTEO"),
            marca = "Hammer Strength",
            ejerciciosPosibles = listOf("prensa-45")
        )
        val conParque = casoUso.ejecutar(
            entradaPrensa, listOf(prensaOtraMarca), emptyList()
        )
        assertEquals(1, conParque.size)
        val primera = conParque.first() as OpcionSustitucion.MismaMaquinaOtraMarca
        assertEquals("prensa-hammer", primera.maquina.id)

        val sinParque = casoUso.ejecutar(entradaPrensa, emptyList(), emptyList())
        assertTrue(sinParque.isEmpty())
    }

    @Test
    fun `similares de peso libre exigen su material marcado`() {
        val ejercicios = listOf(sentadillaBarra, zancadaMancuernas, sentadillaPesoCorporal)

        val sinMaterial = casoUso.ejecutar(entradaPrensa, emptyList(), ejercicios)
            .filterIsInstance<OpcionSustitucion.EjercicioSimilar>()
            .map { it.ejercicio.id }
        assertEquals(listOf("sentadilla-peso-corporal"), sinMaterial)

        val barra = Maquina(
            id = "material-barra-olimpica",
            nombre = "Barra olímpica 20 kg",
            grupoMuscular = emptyList(),
            tipoEquipamiento = Maquina.TIPO_BARRA
        )
        val conBarra = casoUso.ejecutar(entradaPrensa, listOf(barra), ejercicios)
            .filterIsInstance<OpcionSustitucion.EjercicioSimilar>()
            .map { it.ejercicio.id }
        assertTrue("sentadilla-barra" in conBarra)
        assertTrue("zancada-mancuernas" !in conBarra)
    }

    @Test
    fun `no ofrece la propia maquina ni ejercicios de otro musculo`() {
        val curlBiceps = Ejercicio(
            id = "curl-biceps",
            nombre = "Curl de bíceps",
            grupoMuscularPrincipal = "BICEPS",
            equipamiento = Ejercicio.EQUIPAMIENTO_CALISTENIA
        )
        val opciones = casoUso.ejecutar(
            entradaPrensa,
            listOf(CatalogoMaquinaria.aMaquina(entradaPrensa)),
            listOf(curlBiceps, sentadillaPesoCorporal)
        )
        assertTrue(
            opciones.filterIsInstance<OpcionSustitucion.MismaMaquinaOtraMarca>()
                .none { it.maquina.id == entradaPrensa.id }
        )
        assertTrue(
            opciones.filterIsInstance<OpcionSustitucion.EjercicioSimilar>()
                .none { it.ejercicio.id == "curl-biceps" }
        )
    }
}
