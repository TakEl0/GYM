/**
 * @file RepositorioBorradorSesionLocal.kt
 * @brief Borrador del entreno en vivo guardado en SharedPreferences.
 *
 * Es el hilo de la sesión (rutina, id de sesión, cronómetro), no las
 * series, que ya viven en Room. Se escribe con `commit()` síncrono a
 * propósito: si Android mata la app un instante después de registrar
 * una serie, el borrador tiene que estar ya en disco, no en una cola
 * asíncrona que se pierde con el proceso.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.domain.model.BorradorSesionActiva
import com.gym.app.domain.model.SustitucionSesionGuardada
import com.gym.app.domain.repository.RepositorioBorradorSesion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * @brief Implementación local de [RepositorioBorradorSesion].
 * @param context Contexto de aplicación para SharedPreferences.
 */
class RepositorioBorradorSesionLocal(context: Context) : RepositorioBorradorSesion {

    private val preferencias = context.getSharedPreferences(
        "borrador_sesion_gym",
        Context.MODE_PRIVATE
    )

    private val estado = MutableStateFlow(leerDeDisco())

    override fun observarBorrador(): Flow<BorradorSesionActiva?> =
        estado.asStateFlow()

    override suspend fun leerBorrador(): BorradorSesionActiva? = estado.value

    override suspend fun guardarBorrador(borrador: BorradorSesionActiva) {
        val editor = preferencias.edit()
            .putString(CLAVE_RUTINA, borrador.rutinaId)
            .putString(CLAVE_SESION, borrador.sesionId)
            .putString(CLAVE_NOMBRE, borrador.nombreRutina)
            .putLong(CLAVE_INICIO, borrador.inicioEpochMs)
            .putLong(CLAVE_ULTIMA_ACTIVIDAD, borrador.ultimaActividadEpochMs)
            .putString(CLAVE_EJERCICIO_ACTUAL, borrador.ejercicioActualId)
            .putString(
                CLAVE_SUSTITUCIONES,
                borrador.sustituciones.joinToString(SEPARADOR_SUSTITUCIONES) {
                    listOf(
                        it.ejercicioOriginalId,
                        it.ejercicioSustitutoId,
                        it.maquinaId.orEmpty()
                    ).joinToString(SEPARADOR_CAMPOS)
                }
            )
        // commit() y no apply(): el borrador debe sobrevivir a que el
        // proceso muera justo después, que es justo para lo que existe.
        if (!editor.commit()) {
            throw IllegalStateException(
                "No se pudo guardar el entreno en curso en el móvil."
            )
        }
        estado.value = borrador
    }

    override suspend fun limpiarBorrador() {
        if (!preferencias.edit().clear().commit()) {
            throw IllegalStateException(
                "No se pudo borrar el entreno sin terminar guardado."
            )
        }
        estado.value = null
    }

    /** Lee lo guardado; un borrador incompleto o raro se trata como ausente. */
    private fun leerDeDisco(): BorradorSesionActiva? {
        val rutinaId = preferencias.getString(CLAVE_RUTINA, null) ?: return null
        val sesionId = preferencias.getString(CLAVE_SESION, null) ?: return null
        val borrador = BorradorSesionActiva(
            rutinaId = rutinaId,
            sesionId = sesionId,
            nombreRutina = preferencias.getString(CLAVE_NOMBRE, null)
                ?.takeIf { it.isNotBlank() } ?: "Entreno",
            inicioEpochMs = preferencias.getLong(CLAVE_INICIO, 0L),
            ultimaActividadEpochMs = preferencias
                .getLong(CLAVE_ULTIMA_ACTIVIDAD, 0L),
            ejercicioActualId = preferencias
                .getString(CLAVE_EJERCICIO_ACTUAL, null)
                ?.takeIf { it.isNotBlank() },
            sustituciones = leerSustituciones(
                preferencias.getString(CLAVE_SUSTITUCIONES, null)
            )
        )
        return borrador.takeIf { it.esValido }
    }

    /** Decodifica las sustituciones guardadas, ignorando entradas rotas. */
    private fun leerSustituciones(texto: String?): List<SustitucionSesionGuardada> {
        if (texto.isNullOrBlank()) return emptyList()
        return texto.split(SEPARADOR_SUSTITUCIONES).mapNotNull { entrada ->
            val campos = entrada.split(SEPARADOR_CAMPOS)
            val original = campos.getOrNull(0)?.takeIf { it.isNotBlank() }
            val sustituto = campos.getOrNull(1)?.takeIf { it.isNotBlank() }
            if (original == null || sustituto == null) {
                null
            } else {
                SustitucionSesionGuardada(
                    ejercicioOriginalId = original,
                    ejercicioSustitutoId = sustituto,
                    maquinaId = campos.getOrNull(2)?.takeIf { it.isNotBlank() }
                )
            }
        }
    }

    private companion object {
        const val CLAVE_RUTINA = "rutina_id"
        const val CLAVE_SESION = "sesion_id"
        const val CLAVE_NOMBRE = "nombre_rutina"
        const val CLAVE_INICIO = "inicio_epoch_ms"
        const val CLAVE_ULTIMA_ACTIVIDAD = "ultima_actividad_epoch_ms"
        const val CLAVE_EJERCICIO_ACTUAL = "ejercicio_actual_id"
        const val CLAVE_SUSTITUCIONES = "sustituciones"

        /** Separador entre sustituciones; los ids no lo contienen. */
        const val SEPARADOR_SUSTITUCIONES = ";"

        /** Separador entre campos de una sustitución. */
        const val SEPARADOR_CAMPOS = "|"
    }
}
