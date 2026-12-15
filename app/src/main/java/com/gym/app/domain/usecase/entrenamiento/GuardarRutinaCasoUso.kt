/**
 * @file GuardarRutinaCasoUso.kt
 * @brief Caso de uso de creación y edición manual de rutinas de entrenamiento.
 * Valida y normaliza la rutina antes de persistirla en local, para que una
 * rutina creada o editada a mano nunca quede en un estado incoherente
 * (sin nombre, sin ejercicios o con prescripciones imposibles).
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.repository.RepositorioRutina
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * @class GuardarRutinaCasoUso
 * @brief Guarda una rutina creada o editada a mano por el usuario.
 *
 * Sirve tanto para crear (id vacío: se genera uno nuevo) como para editar
 * (id existente: se sustituye la rutina completa, bloques incluidos).
 *
 * # Validación y normalización
 * - El nombre es obligatorio y se guarda sin espacios sobrantes.
 * - La descripción vacía se guarda como `null`.
 * - Los días de la semana se deduplican y se ordenan; deben estar en 1..7
 *   (puede no haber ninguno: rutina libre, sin día fijo).
 * - Debe haber al menos un bloque de ejercicio.
 * - Cada bloque necesita ejercicio, series en 1..[SERIES_MAXIMAS],
 *   repeticiones en 1..[REPETICIONES_MAXIMAS], descanso en
 *   0..[DESCANSO_MAXIMO_SEGUNDOS] segundos y peso nulo (peso corporal)
 *   o mayor que 0.
 * - Los bloques sin id reciben uno nuevo; el orden de los bloques se
 *   conserva tal como lo dejó el usuario en el editor.
 *
 * @property repositorioRutina Puerto de persistencia de las rutinas.
 * @property dispatcher Dispatcher sobre el que se guarda (por defecto IO).
 */
class GuardarRutinaCasoUso(
    private val repositorioRutina: RepositorioRutina,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * @brief Valida, normaliza y persiste la rutina indicada.
     * @param rutina Rutina a crear o editar.
     * @return [Result] con la rutina ya normalizada y guardada, o el error
     * de validación o de persistencia.
     */
    suspend fun ejecutar(rutina: Rutina): Result<Rutina> = withContext(dispatcher) {
        val normalizada = try {
            normalizar(rutina)
        } catch (e: IllegalArgumentException) {
            return@withContext Result.failure(e)
        }
        try {
            repositorioRutina.guardarRutina(normalizada)
            Result.success(normalizada)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * @brief Aplica la validación y la normalización descritas en la clase.
     * @param rutina Rutina tal como llega del editor.
     * @return La rutina lista para persistir.
     * @throws IllegalArgumentException Si algún dato no es válido, con un
     * mensaje en castellano listo para mostrar al usuario.
     */
    private fun normalizar(rutina: Rutina): Rutina {
        val nombre = rutina.nombre.trim()
        require(nombre.isNotEmpty()) { MENSAJE_NOMBRE_VACIO }
        require(rutina.diasSemana.all { it in 1..7 }) { MENSAJE_DIA_INVALIDO }
        require(rutina.bloques.isNotEmpty()) { MENSAJE_SIN_BLOQUES }
        rutina.bloques.forEach { bloque -> validarBloque(bloque) }

        return rutina.copy(
            id = rutina.id.ifBlank { UUID.randomUUID().toString() },
            nombre = nombre,
            descripcion = rutina.descripcion?.trim()?.ifEmpty { null },
            diasSemana = rutina.diasSemana.distinct().sorted(),
            bloques = rutina.bloques.map { bloque ->
                bloque.copy(id = bloque.id.ifBlank { UUID.randomUUID().toString() })
            }
        )
    }

    /**
     * @brief Valida un bloque de ejercicio del editor.
     * @param bloque Bloque a validar.
     * @throws IllegalArgumentException Si la prescripción no es válida.
     */
    private fun validarBloque(bloque: BloqueRutina) {
        require(bloque.ejercicioId.isNotBlank()) { MENSAJE_BLOQUE_SIN_EJERCICIO }
        require(bloque.serie in 1..SERIES_MAXIMAS) { MENSAJE_SERIES_INVALIDAS }
        require(bloque.repeticiones in 1..REPETICIONES_MAXIMAS) {
            MENSAJE_REPETICIONES_INVALIDAS
        }
        require(bloque.descansoSegundos in 0..DESCANSO_MAXIMO_SEGUNDOS) {
            MENSAJE_DESCANSO_INVALIDO
        }
        require(bloque.pesoKg == null || bloque.pesoKg > 0.0) { MENSAJE_PESO_INVALIDO }
    }

    companion object {
        /** Series máximas por bloque en una rutina manual. */
        const val SERIES_MAXIMAS: Int = 10

        /** Repeticiones máximas por serie en una rutina manual. */
        const val REPETICIONES_MAXIMAS: Int = 100

        /** Descanso máximo entre series, en segundos (10 minutos). */
        const val DESCANSO_MAXIMO_SEGUNDOS: Int = 600

        /** Mensaje de error cuando la rutina no tiene nombre. */
        const val MENSAJE_NOMBRE_VACIO: String = "Ponle un nombre a la rutina."

        /** Mensaje de error cuando algún día de la semana no está en 1..7. */
        const val MENSAJE_DIA_INVALIDO: String =
            "Los días de la rutina deben estar entre el lunes y el domingo."

        /** Mensaje de error cuando la rutina no tiene ningún ejercicio. */
        const val MENSAJE_SIN_BLOQUES: String =
            "Añade al menos un ejercicio a la rutina."

        /** Mensaje de error cuando un bloque no tiene ejercicio elegido. */
        const val MENSAJE_BLOQUE_SIN_EJERCICIO: String =
            "Elige el ejercicio de cada bloque de la rutina."

        /** Mensaje de error cuando las series de un bloque están fuera de rango. */
        const val MENSAJE_SERIES_INVALIDAS: String =
            "Las series de cada ejercicio deben estar entre 1 y 10."

        /** Mensaje de error cuando las repeticiones están fuera de rango. */
        const val MENSAJE_REPETICIONES_INVALIDAS: String =
            "Las repeticiones de cada ejercicio deben estar entre 1 y 100."

        /** Mensaje de error cuando el descanso está fuera de rango. */
        const val MENSAJE_DESCANSO_INVALIDO: String =
            "El descanso debe estar entre 0 y 600 segundos."

        /** Mensaje de error cuando el peso de un bloque no es positivo. */
        const val MENSAJE_PESO_INVALIDO: String =
            "El peso de cada ejercicio debe ser mayor que 0 o dejarse vacío."
    }
}
