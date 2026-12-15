/**
 * @file FormatearListaCompraTextoTest.kt
 * @brief Pruebas del formateo compartible de la lista de la compra.
 */
package com.gym.app.domain.usecase.compra

import com.gym.app.domain.model.ItemListaCompra
import com.gym.app.domain.model.ListaCompra
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * @class FormatearListaCompraTextoTest
 * @brief Verifica agrupación por supermercado, cantidades y marcas de comprado.
 */
class FormatearListaCompraTextoTest {

    private val formateador = FormatearListaCompraTexto()

    /** La lista se agrupa por supermercado con paquetes, peso y comprados. */
    @Test
    fun `agrupa por supermercado y marca comprados`() {
        val lista = ListaCompra(
            id = "lista1",
            semanaInicio = LocalDate.of(2026, 12, 14),
            items = listOf(
                ItemListaCompra(
                    id = "1", nombreAlimento = "Pechuga de pollo",
                    cantidadGramos = 1400.0, supermercado = "Mercadona",
                    comprado = true
                ),
                ItemListaCompra(
                    id = "2", nombreAlimento = "Panecillos integrales",
                    cantidadGramos = 560.0, unidadComercial = "paquete",
                    cantidadPaquetes = 2, supermercado = "Mercadona"
                ),
                ItemListaCompra(
                    id = "3", nombreAlimento = "Whey",
                    cantidadGramos = 280.0, supermercado = null
                )
            )
        )
        val texto = formateador.ejecutar(lista)
        assertTrue(texto.contains("MERCADONA"))
        assertTrue(texto.contains("✅ Pechuga de pollo — 1,4 kg"))
        assertTrue(texto.contains("▢ Panecillos integrales — 2 paquetes · 560 g"))
        assertTrue(texto.contains("OTROS"))
        assertTrue(texto.contains("1/3 comprados"))
    }

    /** Una lista vacía no inventa ítems. */
    @Test
    fun `lista vacia avisa sin inventar`() {
        val texto = formateador.ejecutar(
            ListaCompra(id = "vacia", semanaInicio = LocalDate.of(2026, 12, 14))
        )
        assertTrue(texto.contains("Sin ítems"))
    }
}
