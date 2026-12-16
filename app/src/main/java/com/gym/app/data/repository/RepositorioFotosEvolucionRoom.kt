/**
 * @file RepositorioFotosEvolucionRoom.kt
 * @brief Implementación local (Room + archivos internos) de las fotos
 * de evolución. Funciona sin cuenta y sin conexión; nada se sube.
 */
package com.gym.app.data.repository

import android.content.Context
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadFotoEvolucion
import com.gym.app.domain.model.FotoEvolucion
import com.gym.app.domain.model.VistaFoto
import com.gym.app.domain.repository.RepositorioFotosEvolucion
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioFotosEvolucionRoom(private val context: Context) :
    RepositorioFotosEvolucion {

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override fun observarTodas(): Flow<List<FotoEvolucion>> =
        db.daoFotoEvolucion().observarTodas("local_user").map { filas ->
            filas.mapNotNull { fila ->
                val vista = runCatching { VistaFoto.valueOf(fila.vista) }.getOrNull()
                    ?: return@mapNotNull null
                FotoEvolucion(
                    id = fila.id,
                    fecha = LocalDate.parse(fila.fechaDia),
                    vista = vista,
                    nombreArchivo = fila.nombreArchivo
                )
            }
        }

    override suspend fun guardar(foto: FotoEvolucion) {
        db.daoFotoEvolucion().insertar(
            EntidadFotoEvolucion(
                id = foto.id,
                userId = "local_user",
                fechaDia = foto.fecha.toString(),
                vista = foto.vista.name,
                nombreArchivo = foto.nombreArchivo,
                sincronizado = false
            )
        )
    }

    override suspend fun eliminar(foto: FotoEvolucion) {
        db.daoFotoEvolucion().eliminar(foto.id)
        val archivo = File(carpetaEvolucion(context), foto.nombreArchivo)
        if (archivo.exists()) archivo.delete()
    }

    companion object {
        /** Carpeta privada de fotos de evolución dentro del móvil. */
        fun carpetaEvolucion(context: Context): File =
            File(context.filesDir, "evolucion").apply { mkdirs() }
    }
}
