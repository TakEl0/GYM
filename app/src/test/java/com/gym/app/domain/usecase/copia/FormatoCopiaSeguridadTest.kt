/**
 * @file FormatoCopiaSeguridadTest.kt
 * @brief Pruebas del formato de copia de seguridad local: ida y vuelta
 * JSON con todas las tablas, validación de archivos corruptos o de
 * versiones futuras y conteos del resumen previo a restaurar.
 */
package com.gym.app.domain.usecase.copia

import com.gym.app.domain.model.CabeceraCopiaSeguridad
import com.gym.app.domain.model.CopiaSeguridad
import com.gym.app.domain.model.CopiaPerfilUsuario
import com.gym.app.domain.model.CopiaEjercicio
import com.gym.app.domain.model.CopiaRutina
import com.gym.app.domain.model.CopiaBloqueRutina
import com.gym.app.domain.model.CopiaSesionEntrenamiento
import com.gym.app.domain.model.CopiaSerieRealizada
import com.gym.app.domain.model.CopiaEntrenamiento
import com.gym.app.domain.model.CopiaComida
import com.gym.app.domain.model.CopiaPlanComida
import com.gym.app.domain.model.CopiaToma
import com.gym.app.domain.model.CopiaIngredienteToma
import com.gym.app.domain.model.CopiaIngestaRegistrada
import com.gym.app.domain.model.CopiaRegistroAdherencia
import com.gym.app.domain.model.CopiaRegistroAgua
import com.gym.app.domain.model.CopiaRegistroPeso
import com.gym.app.domain.model.CopiaRegistroMedidas
import com.gym.app.domain.model.CopiaGimnasio
import com.gym.app.domain.model.CopiaMaquina
import com.gym.app.domain.model.CopiaMapeoAprendido
import com.gym.app.domain.model.CopiaListaCompra
import com.gym.app.domain.model.CopiaItemListaCompra
import com.gym.app.domain.model.CopiaAnalisisTecnica
import com.gym.app.domain.model.CopiaFotoEvolucion
import com.gym.app.domain.model.CopiaResultadoTestTiempo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de codificación, validación y resumen de la copia local. */
class FormatoCopiaSeguridadTest {

    /** Copia de ejemplo con un registro en cada una de las 24 tablas. */
    private fun copiaCompleta(): CopiaSeguridad = CopiaSeguridad(
        cabecera = CabeceraCopiaSeguridad(
            fechaExportacionEpochMs = 1700000000000L,
            versionBaseDatos = 14
        ),
        perfiles = listOf(CopiaPerfilUsuario(id = "id-1", email = "email-1", nombre = "nombre-1", alias = "alias-1", pesoObjetivoKg = 82.5, alturaCm = 82.5, edad = 3, sexo = "sexo-1", factorActividad = "factorActividad-1", objetivo = "objetivo-1", fechaNacimiento = 1700000000000L)),
        ejercicios = listOf(CopiaEjercicio(id = "id-1", userId = "userId-1", nombre = "nombre-1", grupoMuscularPrincipal = "grupoMuscularPrincipal-1", grupoMuscularSecundario = "grupoMuscularSecundario-1", maquinaId = "maquinaId-1", equipamiento = "equipamiento-1", instrucciones = "instrucciones-1")),
        rutinas = listOf(CopiaRutina(id = "id-1", userId = "userId-1", nombre = "nombre-1", descripcion = "descripcion-1", diasSemana = "diasSemana-1")),
        bloquesRutina = listOf(CopiaBloqueRutina(id = "id-1", rutinaId = "rutinaId-1", ejercicioId = "ejercicioId-1", serie = 3, repeticiones = 3, pesoKg = 82.5, descansoSegundos = 3, orden = 3)),
        sesiones = listOf(CopiaSesionEntrenamiento(id = "id-1", userId = "userId-1", fecha = 1700000000000L, nombreRutina = "nombreRutina-1", ejerciciosCompletados = "ejerciciosCompletados-1", serieRealizadas = 3, duracionMinutos = 3, completo = true, sincronizado = true)),
        series = listOf(CopiaSerieRealizada(id = "id-1", sesionId = "sesionId-1", ejercicioId = "ejercicioId-1", numeroSerie = 3, pesoKg = 82.5, repeticiones = 3, fecha = 1700000000000L, sincronizado = true, tipo = "tipo-1", rpe = 82.5)),
        entrenamientos = listOf(CopiaEntrenamiento(id = "id-1", userId = "userId-1", nombre = "nombre-1", grupoMuscular = listOf("Pecho", "Tríceps"), seriesTotales = 3, ejerciciosRealizados = 3, totalEjercicios = 3, duracionMinutos = 3, completo = true, fecha = 1700000000000L, sincronizado = true)),
        comidas = listOf(CopiaComida(id = "id-1", userId = "userId-1", nombre = "nombre-1", kcal = 3, proteinasG = 82.5, carbohidratosG = 82.5, grasasG = 82.5, tipoIngesta = "tipoIngesta-1", fecha = 1700000000000L, sincronizado = true)),
        planesComida = listOf(CopiaPlanComida(id = "id-1", userId = "userId-1", nombre = "nombre-1", fecha = 1700000000000L, origenImportacion = true)),
        tomas = listOf(CopiaToma(id = "id-1", planComidaId = "planComidaId-1", tipoIngesta = "tipoIngesta-1", orden = 3, horaSugerida = "horaSugerida-1")),
        ingredientesToma = listOf(CopiaIngredienteToma(id = "id-1", tomaId = "tomaId-1", alimentoId = "alimentoId-1", nombre = "nombre-1", cantidadGramos = 82.5, pesaje = "pesaje-1", origenPlan = true)),
        ingestas = listOf(CopiaIngestaRegistrada(id = "id-1", userId = "userId-1", nombre = "nombre-1", kcal = 82.5, proteinasG = 82.5, carbohidratosG = 82.5, grasasG = 82.5, tipoIngesta = "tipoIngesta-1", fecha = 1700000000000L, momentoDia = "momentoDia-1", origen = "origen-1", sincronizado = true)),
        adherencia = listOf(CopiaRegistroAdherencia(id = "id-1", userId = "userId-1", fechaDia = "fechaDia-1", tipoIngesta = "tipoIngesta-1", estado = "estado-1", nota = "nota-1", sincronizado = true)),
        agua = listOf(CopiaRegistroAgua(id = "id-1", userId = "userId-1", mililitros = 3, fecha = 1700000000000L, sincronizado = true)),
        pesos = listOf(CopiaRegistroPeso(id = "id-1", userId = "userId-1", pesoKg = 82.5, grasaCorporal = 82.5, fecha = 1700000000000L, sincronizado = true)),
        medidas = listOf(CopiaRegistroMedidas(id = "id-1", userId = "userId-1", fechaDia = "fechaDia-1", cinturaCm = 82.5, pechoCm = 82.5, brazoCm = 82.5, musloCm = 82.5, caderaCm = 82.5, sincronizado = true)),
        gimnasios = listOf(CopiaGimnasio(id = "id-1", userId = "userId-1", nombre = "nombre-1", direccion = "direccion-1")),
        maquinas = listOf(CopiaMaquina(id = "id-1", gimnasioId = "gimnasioId-1", nombre = "nombre-1", grupoMuscular = "grupoMuscular-1", tipoEquipamiento = "tipoEquipamiento-1", disponible = true, marca = "marca-1", modelo = "modelo-1", ejerciciosPosibles = "ejerciciosPosibles-1", sinonimos = "sinonimos-1")),
        mapeosAprendidos = listOf(CopiaMapeoAprendido(nombreNormalizado = "nombreNormalizado-1", maquinaId = "maquinaId-1", fecha = 1700000000000L)),
        listasCompra = listOf(CopiaListaCompra(id = "id-1", userId = "userId-1", semanaInicio = 1700000000000L)),
        itemsListaCompra = listOf(CopiaItemListaCompra(id = "id-1", listaId = "listaId-1", nombreAlimento = "nombreAlimento-1", cantidadGramos = 82.5, unidadComercial = "unidadComercial-1", cantidadPaquetes = 3, supermercado = "supermercado-1", tipoIngestaOrigen = "tipoIngestaOrigen-1", comprado = true)),
        analisisTecnica = listOf(CopiaAnalisisTecnica(id = "id-1", userId = "userId-1", ejercicioNombre = "ejercicioNombre-1", patron = "patron-1", fechaHoraEpochMs = 1700000000000L, totalRepeticiones = 3, totalAvisos = 3, fotogramasAnalizados = 3, versionReglas = 3, notaGeneral = "notaGeneral-1", detalleCodificado = "detalleCodificado-1", sincronizado = true)),
        fotosEvolucion = listOf(CopiaFotoEvolucion(id = "id-1", userId = "userId-1", fechaDia = "fechaDia-1", vista = "vista-1", nombreArchivo = "nombreArchivo-1", sincronizado = true)),
        resultadosTestTiempo = listOf(CopiaResultadoTestTiempo(id = "id-1", userId = "userId-1", tipo = "PLANCHA", nombrePersonalizado = null, segundos = 82.5, fechaDia = "2026-12-21", creadoEpochMs = 1700000000000L, pesoKg = null, notas = "notas-1", sincronizado = true))
    )

    /** Copia vacía válida: cabecera correcta y todas las tablas vacías. */
    private fun copiaVacia(): CopiaSeguridad = CopiaSeguridad(
        cabecera = CabeceraCopiaSeguridad(
            fechaExportacionEpochMs = 1700000000000L,
            versionBaseDatos = 14
        ),
        perfiles = emptyList(),
        ejercicios = emptyList(),
        rutinas = emptyList(),
        bloquesRutina = emptyList(),
        sesiones = emptyList(),
        series = emptyList(),
        entrenamientos = emptyList(),
        comidas = emptyList(),
        planesComida = emptyList(),
        tomas = emptyList(),
        ingredientesToma = emptyList(),
        ingestas = emptyList(),
        adherencia = emptyList(),
        agua = emptyList(),
        pesos = emptyList(),
        medidas = emptyList(),
        gimnasios = emptyList(),
        maquinas = emptyList(),
        mapeosAprendidos = emptyList(),
        listasCompra = emptyList(),
        itemsListaCompra = emptyList(),
        analisisTecnica = emptyList(),
        fotosEvolucion = emptyList(),
        resultadosTestTiempo = emptyList()
    )

    @Test
    fun `ida y vuelta JSON conserva todas las tablas`() {
        val original = copiaCompleta()
        val texto = FormatoCopiaSeguridad.codificar(original)
        val resultado = FormatoCopiaSeguridad.decodificar(texto, 14)
        assertTrue(resultado is ResultadoLecturaCopia.Valida)
        val valida = resultado as ResultadoLecturaCopia.Valida
        assertEquals(original, valida.copia)
        // La cabecera versionada viaja en el archivo.
        assertTrue(texto.contains("\"formato\": \"gym-copia-seguridad\""))
        assertTrue(texto.contains("\"versionFormato\": 1"))
        assertTrue(texto.contains("\"versionBaseDatos\": 14"))
    }

    @Test
    fun `el resumen cuenta por tipo y en total`() {
        val resumen = FormatoCopiaSeguridad.resumenDe(copiaCompleta())
        assertEquals(24, resumen.conteos.size)
        assertTrue(resumen.conteos.all { it.cantidad == 1 })
        assertEquals(24, resumen.totalRegistros)
        assertEquals(1, resumen.fotosSoloMetadatos)
        assertEquals(1700000000000L, resumen.fechaExportacionEpochMs)

        val vacio = FormatoCopiaSeguridad.resumenDe(copiaVacia())
        assertEquals(0, vacio.totalRegistros)
        assertTrue(vacio.conteos.all { it.cantidad == 0 })
    }

    @Test
    fun `una copia vacia valida tambien se lee`() {
        val texto = FormatoCopiaSeguridad.codificar(copiaVacia())
        val resultado = FormatoCopiaSeguridad.decodificar(texto, 14)
        assertTrue(resultado is ResultadoLecturaCopia.Valida)
    }

    @Test
    fun `archivo vacio o que no es JSON se rechaza sin tocar nada`() {
        assertTrue(
            FormatoCopiaSeguridad.decodificar("", 14)
                is ResultadoLecturaCopia.Invalida
        )
        assertTrue(
            FormatoCopiaSeguridad.decodificar("esto no es una copia", 14)
                is ResultadoLecturaCopia.Invalida
        )
        assertTrue(
            FormatoCopiaSeguridad.decodificar("{\"otra\": \"cosa\"}", 14)
                is ResultadoLecturaCopia.Invalida
        )
    }

    @Test
    fun `JSON truncado o con una tabla ausente se rechaza`() {
        val texto = FormatoCopiaSeguridad.codificar(copiaCompleta())
        val truncado = texto.dropLast(80)
        assertTrue(
            FormatoCopiaSeguridad.decodificar(truncado, 14)
                is ResultadoLecturaCopia.Invalida
        )
        // Quitar una tabla entera no se interpreta como tabla vacía.
        val sinPesos = texto.replace(
            Regex("""(?s)"pesos": \[.*?\],"""), ""
        )
        assertTrue(sinPesos != texto)
        assertTrue(
            FormatoCopiaSeguridad.decodificar(sinPesos, 14)
                is ResultadoLecturaCopia.Invalida
        )
    }

    @Test
    fun `formato ajeno y versiones futuras se rechazan en claro`() {
        val texto = FormatoCopiaSeguridad.codificar(copiaCompleta())

        val ajeno = texto.replace("gym-copia-seguridad", "otra-app")
        val resultadoAjeno = FormatoCopiaSeguridad.decodificar(ajeno, 14)
        assertTrue(resultadoAjeno is ResultadoLecturaCopia.Invalida)
        assertTrue(
            (resultadoAjeno as ResultadoLecturaCopia.Invalida)
                .motivo.contains("no es una copia")
        )

        val formatoFuturo = texto.replace(
            "\"versionFormato\": 1", "\"versionFormato\": 99"
        )
        val resultadoFormato =
            FormatoCopiaSeguridad.decodificar(formatoFuturo, 14)
        assertTrue(resultadoFormato is ResultadoLecturaCopia.Invalida)
        assertTrue(
            (resultadoFormato as ResultadoLecturaCopia.Invalida)
                .motivo.contains("versión más nueva")
        )

        val bdFutura = texto.replace(
            "\"versionBaseDatos\": 14", "\"versionBaseDatos\": 15"
        )
        assertTrue(
            FormatoCopiaSeguridad.decodificar(bdFutura, 14)
                is ResultadoLecturaCopia.Invalida
        )
        // La misma copia sí vale en una app con esa versión de datos.
        assertTrue(
            FormatoCopiaSeguridad.decodificar(bdFutura, 15)
                is ResultadoLecturaCopia.Valida
        )
    }

    @Test
    fun `identificadores repetidos o dias unicos repetidos se rechazan`() {
        val completa = copiaCompleta()
        val pesoRepetido = completa.copy(
            pesos = completa.pesos + completa.pesos
        )
        assertTrue(
            FormatoCopiaSeguridad.decodificar(
                FormatoCopiaSeguridad.codificar(pesoRepetido), 14
            ) is ResultadoLecturaCopia.Invalida
        )

        // Mismo día de medidas con otro id: choca con el índice único.
        val medida = completa.medidas.single()
        val diaRepetido = completa.copy(
            medidas = completa.medidas + medida.copy(id = "otra-medida")
        )
        assertTrue(
            FormatoCopiaSeguridad.decodificar(
                FormatoCopiaSeguridad.codificar(diaRepetido), 14
            ) is ResultadoLecturaCopia.Invalida
        )

        val idVacio = completa.copy(
            rutinas = completa.rutinas.map { it.copy(id = " ") }
        )
        assertTrue(
            FormatoCopiaSeguridad.decodificar(
                FormatoCopiaSeguridad.codificar(idVacio), 14
            ) is ResultadoLecturaCopia.Invalida
        )
    }

    @Test
    fun `una copia antigua sin tests de tiempo se sigue pudiendo restaurar`() {
        // Copia creada antes de que existieran los tests de tiempo:
        // base de datos 13 y sin la clave resultadosTestTiempo.
        val textoActual = FormatoCopiaSeguridad.codificar(copiaVacia())
        val textoAntiguo = textoActual
            .replace("\"versionBaseDatos\": 14", "\"versionBaseDatos\": 13")
            .replace(
                Regex(",\\s*\"resultadosTestTiempo\": \\[\\s*\\]"), ""
            )
        assertTrue(
            "la clave debe desaparecer del texto antiguo",
            !textoAntiguo.contains("resultadosTestTiempo")
        )
        val resultado = FormatoCopiaSeguridad.decodificar(textoAntiguo, 14)
        assertTrue(
            "una copia antigua sin tests de tiempo debe ser válida: " +
                "$resultado",
            resultado is ResultadoLecturaCopia.Valida
        )
        val valida = resultado as ResultadoLecturaCopia.Valida
        assertTrue(valida.copia.resultadosTestTiempo.isEmpty())
        assertEquals(13, valida.copia.cabecera.versionBaseDatos)
    }
}
