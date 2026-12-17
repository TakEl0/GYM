/**
 * @file DatosE2ETest.kt
 * @brief Pruebas instrumentadas de datos de punta a punta en emulador:
 * importar una dieta desde un PDF real generado en el propio test,
 * exportar e importar la copia de seguridad completa, y registrar agua
 * y adherencia comprobando que persisten en Room.
 */
package com.gym.app.e2e

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.Toma
import com.gym.app.domain.usecase.copia.FormatoCopiaSeguridad
import com.gym.app.domain.usecase.copia.ResultadoLecturaCopia
import com.gym.app.presentation.viewmodel.NutricionViewModel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class DatosE2ETest
 * @brief Los datos que Manu registra tienen que sobrevivir al ciclo
 * completo: PDF dentro, copia fuera y dentro, y registros en local.
 */
class DatosE2ETest {

    private val contexto
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    /** Genera un PDF de dieta de ejemplo con texto real, como el de un nutricionista. */
    private fun crearPdfDietaEjemplo(): File {
        PDFBoxResourceLoader.init(contexto)
        val lineas = listOf(
            "Pauta nutricional",
            "Desayuno (7:00)",
            "40 g de proteina whey",
            "Almuerzo",
            "80 g pan integral",
            "100 g fiambre de pavo",
            "Comida",
            "200 g pechuga de pollo",
            "25 g arroz en seco",
            "Merienda: 250 g queso fresco batido; 2 tortitas de arroz",
            "Cena",
            "Merluza 250 g"
        )
        val archivo = File(contexto.cacheDir, "dieta-ejemplo-e2e.pdf")
        PDDocument().use { documento ->
            val pagina = PDPage()
            documento.addPage(pagina)
            PDPageContentStream(documento, pagina).use { contenido ->
                contenido.beginText()
                contenido.setFont(PDType1Font.HELVETICA, 12f)
                contenido.newLineAtOffset(50f, 750f)
                lineas.forEach { linea ->
                    contenido.showText(linea)
                    contenido.newLineAtOffset(0f, -18f)
                }
                contenido.endText()
            }
            documento.save(archivo)
        }
        return archivo
    }

    @Test
    fun `importar dieta PDF de ejemplo revisar y guardar`() = runBlocking {
        val contenedor = ContenedorDependencias(contexto)
        val viewModel = NutricionViewModel(contenedor)
        val pdf = crearPdfDietaEjemplo()

        viewModel.importarPdfDieta(contexto, Uri.fromFile(pdf))

        // El borrador llega tras leer el PDF en segundo plano.
        withTimeout(20_000) {
            while (viewModel.estado.value.borradoresDietaImportada.isEmpty() &&
                viewModel.estado.value.error == null
            ) {
                delay(200)
            }
        }
        assertTrue(
            "Importación PDF falló: ${viewModel.estado.value.error}",
            viewModel.estado.value.error == null
        )
        val borrador = viewModel.estado.value.borradoresDietaImportada.first()
        assertEquals(5, borrador.tomas.size)

        viewModel.confirmarDietaImportada()
        withTimeout(20_000) {
            while (viewModel.estado.value.mensajeDieta == null) {
                delay(200)
            }
        }
        assertTrue(
            viewModel.estado.value.mensajeDieta!!.contains("Dieta importada")
        )
    }

    @Test
    fun `copia de seguridad exportar importar y volver a exportar sin perder`() =
        runBlocking {
            val contenedor = ContenedorDependencias(contexto)
            // Algo que copiar: agua de hoy.
            contenedor.repositorioAgua.registrar(250)

            val copia = contenedor.repositorioCopiaSeguridad
                .exportar(System.currentTimeMillis())
            val texto = FormatoCopiaSeguridad.codificar(copia)
            val decodificada = FormatoCopiaSeguridad.decodificar(
                texto,
                contenedor.repositorioCopiaSeguridad.versionBaseDatos
            )
            assertTrue(decodificada is ResultadoLecturaCopia.Valida)
            val copiaValida = (decodificada as ResultadoLecturaCopia.Valida).copia

            contenedor.repositorioCopiaSeguridad.restaurar(copiaValida)

            val copiaTrasRestaurar = contenedor.repositorioCopiaSeguridad
                .exportar(System.currentTimeMillis())
            assertEquals(
                FormatoCopiaSeguridad.resumenDe(copia).totalRegistros,
                FormatoCopiaSeguridad.resumenDe(copiaTrasRestaurar).totalRegistros
            )
            assertTrue(
                contenedor.repositorioAgua.observarTotalHoy().first() >= 250
            )
        }

    @Test
    fun `agua y adherencia persisten en local`() = runBlocking {
        val contenedor = ContenedorDependencias(contexto)
        val aguaAntes = contenedor.repositorioAgua.observarTotalHoy().first()
        contenedor.repositorioAgua.registrar(500)
        val aguaDespues = contenedor.repositorioAgua.observarTotalHoy().first()
        assertEquals(aguaAntes + 500, aguaDespues)

        contenedor.repositorioAdherencia.marcar(
            fechaDia = LocalDate.now(),
            tipoIngesta = Toma.TIPO_DESAYUNO,
            estado = EstadoAdherencia.CUMPLE
        )
        val adherenciaHoy = contenedor.repositorioAdherencia
            .observarDia(LocalDate.now()).first()
        assertEquals(
            EstadoAdherencia.CUMPLE,
            adherenciaHoy.first { it.tipoIngesta == Toma.TIPO_DESAYUNO }.estado
        )
    }

    @Test
    fun `borrar todos los datos locales deja la app vacia y sin fotos`() =
        runBlocking {
            val contenedor = ContenedorDependencias(contexto)
            // Algo que borrar: agua registrada y una foto de evolución.
            contenedor.repositorioAgua.registrar(250)
            val carpetaFotos = File(contexto.filesDir, "evolucion")
                .apply { mkdirs() }
            val foto = File(carpetaFotos, "foto-e2e-borrado.jpg")
            foto.writeBytes(byteArrayOf(1, 2, 3))
            assertTrue(foto.exists())

            val resultado = contenedor.repositorioCopiaSeguridad
                .borrarTodosLosDatosLocales()

            assertTrue(resultado.registrosBorrados >= 1)
            assertTrue(resultado.fotosBorradas >= 1)
            assertFalse(foto.exists())
            val copiaTrasBorrar = contenedor.repositorioCopiaSeguridad
                .exportar(System.currentTimeMillis())
            assertEquals(
                0,
                FormatoCopiaSeguridad.resumenDe(copiaTrasBorrar).totalRegistros
            )
            assertEquals(
                0,
                contenedor.repositorioAgua.observarTotalHoy().first()
            )
        }
}
