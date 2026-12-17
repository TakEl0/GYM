/**
 * @file FormatoCopiaSeguridad.kt
 * @brief Codificación, lectura, validación y resumen de la copia local.
 *
 * Lógica pura, sin Android ni Room, para poder probarla con tests
 * unitarios: convertir la copia a texto JSON, leer un texto y decidir si
 * es una copia válida de MMG Performance antes de tocar ningún dato, y contar lo que
 * contiene para enseñárselo al usuario antes de restaurar.
 *
 * Reglas de validación, en orden:
 * 1. El texto tiene que ser JSON con la estructura exacta de la copia
 *    (claves desconocidas o tablas ausentes = archivo no válido).
 * 2. La cabecera tiene que declarar el formato de MMG Performance.
 * 3. La versión del formato y la de la base de datos no pueden ser de una
 *    versión futura de la app: esta app no sabe restaurar lo que aún no
 *    conoce, y lo dice en claro en vez de intentarlo a medias.
 * 4. Ningún identificador puede venir vacío ni repetido dentro de su
 *    tabla, y se respetan las claves únicas de adherencia y medidas.
 *    Así la restauración no puede fallar por duplicados a mitad de camino.
 */
package com.gym.app.domain.usecase.copia

import com.gym.app.domain.model.CabeceraCopiaSeguridad
import com.gym.app.domain.model.ConteoCopiaSeguridad
import com.gym.app.domain.model.CopiaSeguridad
import com.gym.app.domain.model.FORMATO_COPIA_SEGURIDAD
import com.gym.app.domain.model.ResumenCopiaSeguridad
import com.gym.app.domain.model.VERSION_FORMATO_COPIA_SEGURIDAD
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * @brief Resultado de leer un archivo candidato a copia de seguridad.
 *
 * O es una copia válida con su resumen listo para enseñar, o es inválida
 * con el motivo en lenguaje llano. Nunca hay un estado intermedio que
 * permita restaurar «lo que se pueda»: o entra entera o no entra.
 */
sealed interface ResultadoLecturaCopia {

    /**
     * Copia válida.
     * @property copia Datos completos, listos para restaurar si el usuario confirma.
     * @property resumen Conteos y fecha para la confirmación.
     */
    data class Valida(
        val copia: CopiaSeguridad,
        val resumen: ResumenCopiaSeguridad
    ) : ResultadoLecturaCopia

    /**
     * Archivo rechazado sin tocar ningún dato.
     * @property motivo Explicación en lenguaje llano para la pantalla.
     */
    data class Invalida(val motivo: String) : ResultadoLecturaCopia
}

/**
 * @brief Formato JSON de la copia: escritura y lectura validadas.
 *
 * JSON con sangría para que el archivo se pueda abrir y leer a ojo si hace
 * falta; sin claves desconocidas al leer, para que un archivo de otra cosa
 * o de una versión futura se rechace en vez de interpretarse a medias.
 */
object FormatoCopiaSeguridad {

    /**
     * Configuración JSON de la copia (escritura completa y legible).
     *
     * El OptIn es imprescindible con el runtime que resuelve el proyecto
     * (kotlinx-serialization 1.6.3, transitivo de Supabase/Ktor; el 1.9.23
     * de Gradle es solo el plugin del compilador): en esa versión
     * `explicitNulls` todavía era API experimental y sin OptIn no compila.
     * Se estabilizó en la 1.7.0.
     */
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = true
        ignoreUnknownKeys = false
    }

    /**
     * Convierte la copia a texto JSON listo para guardar o compartir.
     * @param copia Copia completa con su cabecera.
     * @return Texto JSON del archivo de copia.
     */
    fun codificar(copia: CopiaSeguridad): String = json.encodeToString(copia)

    /**
     * Lee y valida un archivo de copia sin tocar ningún dato.
     *
     * @param texto Contenido del archivo elegido por el usuario.
     * @param versionBaseDatosActual Versión de Room de esta app: una copia
     * de una versión mayor viene de una app más nueva y se rechaza.
     * @return [ResultadoLecturaCopia.Valida] con resumen, o
     * [ResultadoLecturaCopia.Invalida] con el motivo en lenguaje llano.
     */
    fun decodificar(
        texto: String,
        versionBaseDatosActual: Int
    ): ResultadoLecturaCopia {
        if (texto.isBlank()) {
            return ResultadoLecturaCopia.Invalida(
                "El archivo está vacío: no es una copia de seguridad de MMG Performance."
            )
        }
        val copia = try {
            json.decodeFromString<CopiaSeguridad>(texto)
        } catch (error: SerializationException) {
            return ResultadoLecturaCopia.Invalida(
                "Este archivo no es una copia de seguridad de MMG Performance o está " +
                    "dañado. No se ha tocado ningún dato."
            )
        } catch (error: IllegalArgumentException) {
            return ResultadoLecturaCopia.Invalida(
                "Este archivo no es una copia de seguridad de MMG Performance o está " +
                    "dañado. No se ha tocado ningún dato."
            )
        }
        val motivo = validar(copia, versionBaseDatosActual)
        return if (motivo != null) {
            ResultadoLecturaCopia.Invalida(motivo)
        } else {
            ResultadoLecturaCopia.Valida(copia, resumenDe(copia))
        }
    }

    /**
     * Comprueba cabecera e identificadores de una copia ya leída.
     * @param copia Copia leída del archivo.
     * @param versionBaseDatosActual Versión de Room de esta app.
     * @return Motivo de rechazo en lenguaje llano, o null si es válida.
     */
    fun validar(copia: CopiaSeguridad, versionBaseDatosActual: Int): String? {
        val cabecera: CabeceraCopiaSeguridad = copia.cabecera
        if (cabecera.formato != FORMATO_COPIA_SEGURIDAD) {
            return "Este archivo no es una copia de seguridad de MMG Performance. " +
                "No se ha tocado ningún dato."
        }
        if (cabecera.versionFormato < 1 ||
            cabecera.versionFormato > VERSION_FORMATO_COPIA_SEGURIDAD
        ) {
            return "Esta copia se creó con una versión más nueva de MMG Performance " +
                "(formato ${cabecera.versionFormato}) y esta app todavía " +
                "no sabe restaurarla. Actualiza la app y vuelve a " +
                "intentarlo. No se ha tocado ningún dato."
        }
        if (cabecera.versionBaseDatos < 1 ||
            cabecera.versionBaseDatos > versionBaseDatosActual
        ) {
            return "Esta copia viene de una versión más nueva de los " +
                "datos de MMG Performance y esta app todavía no sabe restaurarla. " +
                "Actualiza la app y vuelve a intentarlo. No se ha tocado " +
                "ningún dato."
        }
        if (cabecera.fechaExportacionEpochMs <= 0L) {
            return "La copia no trae una fecha de creación válida: el " +
                "archivo parece dañado. No se ha tocado ningún dato."
        }

        // Identificadores: ninguno vacío ni repetido dentro de su tabla.
        val tablas: List<Pair<String, List<String>>> = listOf(
            "perfil" to copia.perfiles.map { it.id },
            "ejercicios" to copia.ejercicios.map { it.id },
            "rutinas" to copia.rutinas.map { it.id },
            "bloques de rutina" to copia.bloquesRutina.map { it.id },
            "sesiones" to copia.sesiones.map { it.id },
            "series" to copia.series.map { it.id },
            "entrenamientos" to copia.entrenamientos.map { it.id },
            "comidas" to copia.comidas.map { it.id },
            "planes de comida" to copia.planesComida.map { it.id },
            "tomas" to copia.tomas.map { it.id },
            "ingredientes" to copia.ingredientesToma.map { it.id },
            "ingestas" to copia.ingestas.map { it.id },
            "adherencia" to copia.adherencia.map { it.id },
            "agua" to copia.agua.map { it.id },
            "peso" to copia.pesos.map { it.id },
            "medidas" to copia.medidas.map { it.id },
            "gimnasios" to copia.gimnasios.map { it.id },
            "máquinas" to copia.maquinas.map { it.id },
            "mapeos aprendidos" to copia.mapeosAprendidos.map { it.nombreNormalizado },
            "listas de la compra" to copia.listasCompra.map { it.id },
            "artículos de la compra" to copia.itemsListaCompra.map { it.id },
            "análisis de técnica" to copia.analisisTecnica.map { it.id },
            "fotos de evolución" to copia.fotosEvolucion.map { it.id },
            "tests de tiempo" to copia.resultadosTestTiempo.map { it.id }
        )
        for ((nombre, ids) in tablas) {
            if (ids.any { it.isBlank() } || ids.size != ids.toSet().size) {
                return "La copia trae registros repetidos o sin " +
                    "identificador en «$nombre»: el archivo parece " +
                    "dañado. No se ha tocado ningún dato."
            }
        }

        // Claves únicas de la base de datos: adherencia por día y toma,
        // medidas por día. Si vinieran repetidas, la restauración
        // chocaría con el índice único; mejor rechazar antes.
        val clavesAdherencia = copia.adherencia.map {
            Triple(it.userId, it.fechaDia, it.tipoIngesta)
        }
        if (clavesAdherencia.size != clavesAdherencia.toSet().size) {
            return "La copia trae días de adherencia repetidos: el " +
                "archivo parece dañado. No se ha tocado ningún dato."
        }
        val clavesMedidas = copia.medidas.map { it.userId to it.fechaDia }
        if (clavesMedidas.size != clavesMedidas.toSet().size) {
            return "La copia trae días de medidas repetidos: el archivo " +
                "parece dañado. No se ha tocado ningún dato."
        }
        return null
    }

    /**
     * Cuenta lo que contiene la copia, por tipo de dato.
     * @param copia Copia ya validada.
     * @return Resumen para enseñar antes de confirmar la restauración.
     */
    fun resumenDe(copia: CopiaSeguridad): ResumenCopiaSeguridad {
        val conteos = listOf(
            ConteoCopiaSeguridad("Perfil", copia.perfiles.size),
            ConteoCopiaSeguridad("Ejercicios del catálogo", copia.ejercicios.size),
            ConteoCopiaSeguridad("Rutinas", copia.rutinas.size),
            ConteoCopiaSeguridad("Bloques de rutina", copia.bloquesRutina.size),
            ConteoCopiaSeguridad("Sesiones de entrenamiento", copia.sesiones.size),
            ConteoCopiaSeguridad("Series realizadas", copia.series.size),
            ConteoCopiaSeguridad("Entrenamientos (calendario)", copia.entrenamientos.size),
            ConteoCopiaSeguridad("Comidas registradas", copia.comidas.size),
            ConteoCopiaSeguridad("Planes de comida", copia.planesComida.size),
            ConteoCopiaSeguridad("Tomas del plan", copia.tomas.size),
            ConteoCopiaSeguridad("Ingredientes de las tomas", copia.ingredientesToma.size),
            ConteoCopiaSeguridad("Ingestas reales", copia.ingestas.size),
            ConteoCopiaSeguridad(
                "Adherencia (cumple/libre/no cumple)", copia.adherencia.size
            ),
            ConteoCopiaSeguridad("Registros de agua", copia.agua.size),
            ConteoCopiaSeguridad("Registros de peso", copia.pesos.size),
            ConteoCopiaSeguridad("Medidas corporales", copia.medidas.size),
            ConteoCopiaSeguridad("Gimnasios", copia.gimnasios.size),
            ConteoCopiaSeguridad("Máquinas y material", copia.maquinas.size),
            ConteoCopiaSeguridad(
                "Mapeos aprendidos ejercicio-máquina", copia.mapeosAprendidos.size
            ),
            ConteoCopiaSeguridad("Listas de la compra", copia.listasCompra.size),
            ConteoCopiaSeguridad(
                "Artículos de la lista de la compra", copia.itemsListaCompra.size
            ),
            ConteoCopiaSeguridad("Análisis de técnica por vídeo", copia.analisisTecnica.size),
            ConteoCopiaSeguridad(
                "Fotos de evolución (solo metadatos)", copia.fotosEvolucion.size
            ),
            ConteoCopiaSeguridad("Tests de tiempo", copia.resultadosTestTiempo.size)
        )
        return ResumenCopiaSeguridad(
            fechaExportacionEpochMs = copia.cabecera.fechaExportacionEpochMs,
            versionFormato = copia.cabecera.versionFormato,
            versionBaseDatos = copia.cabecera.versionBaseDatos,
            conteos = conteos,
            totalRegistros = conteos.sumOf { it.cantidad },
            fotosSoloMetadatos = copia.fotosEvolucion.size
        )
    }
}
