/**
 * @file SugerirSustitucionesCasoUso.kt
 * @brief Caso de uso de sustitución rápida cuando una máquina está ocupada o
 * no existe en el gimnasio: ofrece la misma máquina de otra marca o
 * ejercicios similares con el mismo patrón y grupo muscular.
 */
package com.gym.app.domain.usecase.gimnasio

import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.OpcionSustitucion

/**
 * @class SugerirSustitucionesCasoUso
 * @brief Calcula, sin tocar persistencia, las opciones para seguir entrenando
 * cuando la máquina de un ejercicio está ocupada o no está en el gimnasio.
 *
 * # Orden de las opciones
 *
 * 1. **Misma máquina de otra marca**: máquinas **disponibles** del parque del
 *    gimnasio que resuelven el mismo ejercicio (coincidencia exacta del motor
 *    de mapeo contra nombre, ejercicios posibles o sinónimos). Primero las de
 *    marca distinta a la ocupada. Solo se ofrecen máquinas reales del
 *    gimnasio: nunca marcas inventadas fuera del catálogo.
 * 2. **Ejercicios similares**: ejercicios del catálogo con el mismo grupo
 *    muscular principal (o el de la máquina ocupada) que se puedan hacer ya:
 *    su máquina está disponible en el gimnasio o son de peso libre /
 *    calistenia. Se excluyen los que necesitan la máquina ocupada, una
 *    máquina no disponible o una que no está en el gimnasio, y los que ya
 *    forman parte de la sesión. La tabla de sustitución Naturvitia (prensa →
 *    sentadilla, jalón → dominada/remo, extensión → zancada/sissy) puntúa
 *    primero dentro de este grupo.
 *
 * La clase es pura y directamente testeable.
 */
class SugerirSustitucionesCasoUso {

    /**
     * @brief Sugiere sustituciones para un ejercicio cuya máquina no se puede usar.
     * @param ejercicioActual Ejercicio que se iba a ejecutar.
     * @param maquinaActual Máquina ocupada o ausente, o `null` si el ejercicio
     * no tenía máquina resuelta en este gimnasio.
     * @param maquinasGimnasio Parque de máquinas del gimnasio del usuario.
     * @param catalogoEjercicios Catálogo completo de ejercicios.
     * @param ejerciciosEnSesionIds Ids de ejercicios ya presentes en la sesión
     * (se excluyen como sustitutos para no duplicar bloques).
     * @return Opciones ordenadas: primero misma máquina de otra marca
     * (máximo [MAX_MISMAS_MAQUINAS]) y después ejercicios similares
     * (máximo [MAX_SIMILARES]).
     */
    fun ejecutar(
        ejercicioActual: Ejercicio,
        maquinaActual: Maquina?,
        maquinasGimnasio: List<Maquina>,
        catalogoEjercicios: List<Ejercicio>,
        ejerciciosEnSesionIds: Set<String> = emptySet()
    ): List<OpcionSustitucion> {
        val disponibles = maquinasGimnasio.filter {
            it.disponible && it.id != maquinaActual?.id
        }
        val disponiblesPorId = disponibles.associateBy { it.id }

        val mismas = disponibles
            .filter { resuelveElMismoEjercicio(it, ejercicioActual) }
            .sortedWith(
                compareByDescending<Maquina> {
                    maquinaActual?.marca == null || it.marca != maquinaActual.marca
                }.thenBy { it.nombre }
            )
            .take(MAX_MISMAS_MAQUINAS)
            .map { maquina ->
                OpcionSustitucion.MismaMaquinaOtraMarca(
                    maquina = maquina,
                    motivo = motivoMismaMaquina(maquina, maquinaActual)
                )
            }

        val idsMismas = mismas.map { it.maquina.id }.toSet()
        val similares = catalogoEjercicios
            .asSequence()
            .filter { it.id != ejercicioActual.id && it.id !in ejerciciosEnSesionIds }
            .filter { comparteMusculo(it, ejercicioActual, maquinaActual) }
            .mapNotNull { candidato ->
                val maquina = when (
                    val resultado = resolverEjecutable(
                        candidato, maquinaActual, disponiblesPorId
                    )
                ) {
                    is ResultadoMaquina.ConMaquina -> resultado.maquina
                    ResultadoMaquina.PesoLibre -> null
                    ResultadoMaquina.NoEjecutable -> return@mapNotNull null
                }
                // Si el sustituto usa una máquina ya ofrecida como «misma
                // máquina», no se duplica la opción.
                if (maquina != null && maquina.id in idsMismas &&
                    normalizar(candidato.nombre) == normalizar(ejercicioActual.nombre)
                ) {
                    return@mapNotNull null
                }
                candidato to maquina
            }
            .sortedWith(
                compareByDescending<Pair<Ejercicio, Maquina?>> {
                    puntuacion(it.first, ejercicioActual, maquinaActual, it.second)
                }.thenBy { it.first.nombre }
            )
            .take(MAX_SIMILARES)
            .map { (ejercicio, maquina) ->
                OpcionSustitucion.EjercicioSimilar(
                    ejercicio = ejercicio,
                    maquina = maquina,
                    motivo = motivoSimilar(ejercicio, ejercicioActual, maquina)
                )
            }
            .toList()

        return mismas + similares
    }

    /**
     * @brief Indica si una máquina resuelve el mismo ejercicio: coincidencia
     * exacta normalizada contra su nombre, ejercicios posibles o sinónimos, o
     * resolución exacta del [MotorMapeoEjercicioAMaquina].
     */
    private fun resuelveElMismoEjercicio(maquina: Maquina, ejercicio: Ejercicio): Boolean {
        val nombre = normalizar(ejercicio.nombre)
        val id = normalizar(ejercicio.id)
        val candidatos = listOf(maquina.nombre) + maquina.ejerciciosPosibles + maquina.sinonimos
        if (candidatos.any { normalizar(it) == nombre || normalizar(it) == id }) return true
        val resolucion = MotorMapeoEjercicioAMaquina.resolver(ejercicio.nombre, listOf(maquina))
        return resolucion?.origen == OrigenMapeo.EXACTO
    }

    /**
     * @brief Indica si el candidato trabaja el mismo músculo que el ejercicio
     * actual o que la máquina ocupada.
     */
    private fun comparteMusculo(
        candidato: Ejercicio,
        actual: Ejercicio,
        maquinaActual: Maquina?
    ): Boolean {
        val gruposActuales = buildSet {
            if (actual.grupoMuscularPrincipal.isNotBlank()) add(actual.grupoMuscularPrincipal)
            actual.grupoMuscularSecundario?.let { add(it) }
            maquinaActual?.grupoMuscular?.let { addAll(it) }
        }
        if (gruposActuales.isEmpty()) return false
        return gruposActuales.any { grupo ->
            candidato.grupoMuscularPrincipal.equals(grupo, ignoreCase = true) ||
                candidato.grupoMuscularSecundario?.equals(grupo, ignoreCase = true) == true
        }
    }

    /** Resultado interno de la comprobación de ejecutabilidad. */
    private sealed interface ResultadoMaquina {
        data class ConMaquina(val maquina: Maquina) : ResultadoMaquina
        data object PesoLibre : ResultadoMaquina
        data object NoEjecutable : ResultadoMaquina
    }

    private fun resolverEjecutable(
        candidato: Ejercicio,
        maquinaActual: Maquina?,
        disponiblesPorId: Map<String, Maquina>
    ): ResultadoMaquina {
        candidato.maquinaId?.let { maquinaId ->
            if (maquinaId == maquinaActual?.id) return ResultadoMaquina.NoEjecutable
            val maquina = disponiblesPorId[maquinaId]
                ?: return ResultadoMaquina.NoEjecutable
            return ResultadoMaquina.ConMaquina(maquina)
        }
        return when (candidato.equipamiento) {
            Ejercicio.EQUIPAMIENTO_BARRA,
            Ejercicio.EQUIPAMIENTO_MANCUERNAS,
            Ejercicio.EQUIPAMIENTO_CALISTENIA -> ResultadoMaquina.PesoLibre

            else -> {
                val resolucion = MotorMapeoEjercicioAMaquina.resolver(
                    candidato.nombre,
                    disponiblesPorId.values.toList()
                ) ?: return ResultadoMaquina.NoEjecutable
                val maquina = disponiblesPorId[resolucion.maquinaId]
                    ?: return ResultadoMaquina.NoEjecutable
                ResultadoMaquina.ConMaquina(maquina)
            }
        }
    }

    /**
     * @brief Puntuación de ordenación de un ejercicio similar: tabla
     * Naturvitia primero, después mismo músculo principal y ejecutable ya.
     */
    private fun puntuacion(
        candidato: Ejercicio,
        actual: Ejercicio,
        maquinaActual: Maquina?,
        maquina: Maquina?
    ): Int {
        var puntos = 0
        if (esSustitutoTabla(maquinaActual, candidato)) puntos += 3
        if (actual.grupoMuscularPrincipal.isNotBlank() &&
            candidato.grupoMuscularPrincipal.equals(actual.grupoMuscularPrincipal, ignoreCase = true)
        ) {
            puntos += 2
        }
        if (maquina != null) puntos += 1
        return puntos
    }

    /** Tabla de sustitución Naturvitia según el nombre de la máquina ocupada. */
    private fun esSustitutoTabla(maquinaActual: Maquina?, candidato: Ejercicio): Boolean {
        val nombreMaquina = maquinaActual?.nombre ?: return false
        val nombre = candidato.nombre
        return when {
            nombreMaquina.contains("PRENSA", ignoreCase = true) ->
                nombre.contains("sentadilla", ignoreCase = true)

            nombreMaquina.contains("JALÓN", ignoreCase = true) ||
                nombreMaquina.contains("JALON", ignoreCase = true) ->
                nombre.contains("dominada", ignoreCase = true) ||
                    nombre.contains("remo", ignoreCase = true)

            nombreMaquina.contains("EXTENSIÓN", ignoreCase = true) ||
                nombreMaquina.contains("EXTENSION", ignoreCase = true) ->
                nombre.contains("zancada", ignoreCase = true) ||
                    nombre.contains("sentadilla sissy", ignoreCase = true)

            else -> false
        }
    }

    private fun motivoMismaMaquina(maquina: Maquina, maquinaActual: Maquina?): String {
        val marca = maquina.marca
        return when {
            marca != null && maquinaActual?.marca != null && marca != maquinaActual.marca ->
                "Mismo ejercicio en la máquina de $marca, libre ahora"

            marca != null -> "Mismo ejercicio en otra máquina $marca libre"
            else -> "Mismo ejercicio en otra máquina libre"
        }
    }

    private fun motivoSimilar(
        ejercicio: Ejercicio,
        actual: Ejercicio,
        maquina: Maquina?
    ): String {
        val musculo = ejercicio.grupoMuscularPrincipal.lowercase()
        return if (maquina != null) {
            "Mismo músculo ($musculo) en ${maquina.nombre}"
        } else {
            "Mismo músculo ($musculo) con peso libre, sin esperar"
        }
    }

    private fun normalizar(texto: String): String =
        MotorMapeoEjercicioAMaquina.normalizar(texto)

    companion object {
        /** Máximo de opciones de misma máquina de otra marca. */
        const val MAX_MISMAS_MAQUINAS: Int = 3

        /** Máximo de ejercicios similares ofrecidos. */
        const val MAX_SIMILARES: Int = 5
    }
}
