/**
 * @file FormatearListaCompraTexto.kt
 * @brief Formatea la lista de la compra como texto plano para compartir.
 */
package com.gym.app.domain.usecase.compra

import com.gym.app.domain.model.ItemListaCompra
import com.gym.app.domain.model.ListaCompra
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * @class FormatearListaCompraTexto
 * @brief Convierte una [ListaCompra] en texto listo para compartir por WhatsApp
 * o cualquier app: agrupado por supermercado, con cantidades legibles y los
 * ítems ya comprados marcados. Solo incluye lo que hay en la lista; no
 * inventa ingredientes ni cantidades.
 */
class FormatearListaCompraTexto {

    /**
     * @brief Genera el texto compartible de la lista.
     * @param lista Lista de la compra a formatear.
     * @return Texto plano con cabecera de semana y grupos por supermercado.
     */
    fun ejecutar(lista: ListaCompra): String {
        val fecha = lista.semanaInicio.format(
            DateTimeFormatter.ofPattern("d 'de' MMMM", Locale("es", "ES"))
        )
        val lineas = mutableListOf("🛒 Lista de la compra · semana del $fecha", "")
        if (lista.items.isEmpty()) {
            lineas += "Sin ítems. Genera la lista desde tu pauta."
            return lineas.joinToString("\n")
        }
        val grupos = lista.items.groupBy { it.supermercado ?: "Otros" }
        for ((supermercado, items) in grupos) {
            lineas += supermercado.uppercase(Locale("es", "ES"))
            for (item in items.sortedBy { it.nombreAlimento.lowercase() }) {
                val marca = if (item.comprado) "✅" else "▢"
                lineas += "$marca ${item.nombreAlimento} — ${cantidadLegible(item)}"
            }
            lineas += ""
        }
        val comprados = lista.items.count { it.comprado }
        lineas += "$comprados/${lista.items.size} comprados"
        return lineas.joinToString("\n").trimEnd()
    }

    /**
     * @brief Cantidad legible de un ítem: paquetes si se conocen, si no gramos/kg.
     * @param item Ítem de compra.
     * @return Texto de cantidad (p. ej. "2 paquetes · 560 g" o "1,4 kg").
     */
    private fun cantidadLegible(item: ItemListaCompra): String {
        val gramos = item.cantidadGramos.roundToInt()
        val peso = if (gramos >= 1000) {
            val kg = gramos / 1000.0
            "${"%.1f".format(Locale("es", "ES"), kg)} kg"
        } else {
            "$gramos g"
        }
        val unidad = item.unidadComercial
        return if (unidad != null && item.cantidadPaquetes > 0) {
            val plural = if (item.cantidadPaquetes == 1) unidad else "${unidad}s"
            "${item.cantidadPaquetes} $plural · $peso"
        } else {
            peso
        }
    }
}
