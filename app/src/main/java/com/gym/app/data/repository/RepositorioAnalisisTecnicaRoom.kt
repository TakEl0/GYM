/**
 * @file RepositorioAnalisisTecnicaRoom.kt
 * @brief Persistencia local (Room) de los resúmenes de técnica por vídeo.
 *
 * El detalle por repetición se codifica en una columna de texto con un
 * formato propio y estable, para no añadir dependencias de serialización
 * solo para esto. El vídeo en sí no se guarda nunca.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadAnalisisTecnica
import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.RepeticionTecnica
import com.gym.app.domain.model.ResultadoReglaTecnica
import com.gym.app.domain.model.ResumenTecnicaSerie
import com.gym.app.domain.repository.RepositorioAnalisisTecnica
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * @class RepositorioAnalisisTecnicaRoom
 * @brief Implementación Room de [RepositorioAnalisisTecnica], usuario local.
 */
class RepositorioAnalisisTecnicaRoom(private val context: Context) :
    RepositorioAnalisisTecnica {

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override suspend fun guardar(resumen: ResumenTecnicaSerie) {
        db.daoAnalisisTecnica().insertar(
            EntidadAnalisisTecnica(
                id = resumen.id,
                userId = USUARIO_LOCAL,
                ejercicioNombre = resumen.ejercicioNombre,
                patron = resumen.patron.name,
                fechaHoraEpochMs = resumen.fechaHoraEpochMs,
                totalRepeticiones = resumen.totalRepeticiones,
                totalAvisos = resumen.totalAvisos,
                fotogramasAnalizados = resumen.fotogramasAnalizados,
                versionReglas = resumen.versionReglas,
                notaGeneral = resumen.notaGeneral,
                detalleCodificado = codificarDetalle(resumen.repeticiones)
            )
        )
    }

    override fun observarHistorial(): Flow<List<ResumenTecnicaSerie>> =
        db.daoAnalisisTecnica().observarHistorial(USUARIO_LOCAL).map { filas ->
            filas.map { fila ->
                ResumenTecnicaSerie(
                    id = fila.id,
                    ejercicioNombre = fila.ejercicioNombre,
                    patron = runCatching { PatronMovimiento.valueOf(fila.patron) }
                        .getOrDefault(PatronMovimiento.GENERAL),
                    fechaHoraEpochMs = fila.fechaHoraEpochMs,
                    repeticiones = decodificarDetalle(fila.detalleCodificado),
                    fotogramasAnalizados = fila.fotogramasAnalizados,
                    versionReglas = fila.versionReglas,
                    notaGeneral = fila.notaGeneral
                )
            }
        }

    override suspend fun eliminar(id: String) {
        db.daoAnalisisTecnica().eliminar(id)
    }

    /**
     * Codifica repeticiones: una por línea, campos separados por «|» y
     * resultados por «;» como reglaId:estado:valor:mensaje (mensaje sin «|»
     * ni saltos de línea, se sanean al codificar).
     */
    private fun codificarDetalle(repeticiones: List<RepeticionTecnica>): String =
        repeticiones.joinToString("\n") { rep ->
            val resultados = rep.resultados.joinToString(";") { resultado ->
                listOf(
                    resultado.reglaId,
                    resultado.estado.name,
                    resultado.valorMedido?.toString().orEmpty(),
                    resultado.mensaje.replace("|", "/").replace(";", ",")
                        .replace("\n", " ")
                ).joinToString(":")
            }
            listOf(
                rep.numero.toString(),
                rep.instanteInicioMs.toString(),
                rep.instanteFinMs.toString(),
                rep.anguloPrincipalMinimoGrados?.toString().orEmpty(),
                rep.anguloPrincipalMaximoGrados?.toString().orEmpty(),
                rep.inclinacionTroncoMaximaGrados?.toString().orEmpty(),
                rep.duracionMs.toString(),
                resultados
            ).joinToString("|")
        }

    /** Decodifica el detalle; filas dañadas se descartan sin romper el historial. */
    private fun decodificarDetalle(detalle: String): List<RepeticionTecnica> {
        if (detalle.isBlank()) return emptyList()
        return detalle.lines().mapNotNull { linea ->
            val campos = linea.split("|")
            if (campos.size < 8) return@mapNotNull null
            val resultados = campos[7].split(";").filter { it.isNotBlank() }
                .mapNotNull { texto ->
                    val partes = texto.split(":", limit = 4)
                    if (partes.size < 4) return@mapNotNull null
                    ResultadoReglaTecnica(
                        reglaId = partes[0],
                        estado = runCatching { EstadoReglaTecnica.valueOf(partes[1]) }
                            .getOrDefault(EstadoReglaTecnica.SIN_DATOS),
                        valorMedido = partes[2].toDoubleOrNull(),
                        mensaje = partes[3]
                    )
                }
            RepeticionTecnica(
                numero = campos[0].toIntOrNull() ?: return@mapNotNull null,
                instanteInicioMs = campos[1].toLongOrNull() ?: 0L,
                instanteFinMs = campos[2].toLongOrNull() ?: 0L,
                anguloPrincipalMinimoGrados = campos[3].toDoubleOrNull(),
                anguloPrincipalMaximoGrados = campos[4].toDoubleOrNull(),
                inclinacionTroncoMaximaGrados = campos[5].toDoubleOrNull(),
                duracionMs = campos[6].toLongOrNull() ?: 0L,
                resultados = resultados
            )
        }
    }

    companion object {
        /** Usuario local único, como el resto de repositorios Room. */
        const val USUARIO_LOCAL: String = "local_user"
    }
}
