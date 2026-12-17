/**
 * @file RepositorioCopiaSeguridadRoom.kt
 * @brief Copia de seguridad local completa sobre Room.
 *
 * Exportar lee las 24 tablas de [BaseDeDatosGYM] y las mapea a la copia.
 * Restaurar vacía e inserta todas las tablas dentro de UNA transacción de
 * Room ([withTransaction]): si cualquier inserción falla, la transacción
 * se revierte y quedan exactamente los datos que había, nunca una mezcla
 * a medias. No hay claves foráneas entre tablas, pero aun así se borra de
 * hijos a padres y se inserta de padres a hijos por orden y claridad.
 *
 * Las fotos de evolución viajan solo como metadatos (ver la decisión en
 * CopiaSeguridad.kt): restaurar no toca los archivos de imagen, así que
 * en el mismo móvil las fotos se siguen viendo y en uno nuevo el resto de
 * datos entra igual aunque falten las imágenes.
 */
package com.gym.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.gym.app.data.local.dao.DaoCopiaSeguridad
import com.gym.app.data.local.BaseDeDatosGYM
import com.gym.app.data.local.entidad.EntidadPerfilUsuario
import com.gym.app.data.local.entidad.EntidadEjercicio
import com.gym.app.data.local.entidad.EntidadRutina
import com.gym.app.data.local.entidad.EntidadBloqueRutina
import com.gym.app.data.local.entidad.EntidadSesionEntrenamiento
import com.gym.app.data.local.entidad.EntidadSerieRealizada
import com.gym.app.data.local.entidad.EntidadEntrenamiento
import com.gym.app.data.local.entidad.EntidadComida
import com.gym.app.data.local.entidad.EntidadPlanComida
import com.gym.app.data.local.entidad.EntidadToma
import com.gym.app.data.local.entidad.EntidadIngredienteToma
import com.gym.app.data.local.entidad.EntidadIngestaRegistrada
import com.gym.app.data.local.entidad.EntidadRegistroAdherencia
import com.gym.app.data.local.entidad.EntidadRegistroAgua
import com.gym.app.data.local.entidad.EntidadRegistroPeso
import com.gym.app.data.local.entidad.EntidadRegistroMedidas
import com.gym.app.data.local.entidad.EntidadGimnasio
import com.gym.app.data.local.entidad.EntidadMaquina
import com.gym.app.data.local.entidad.EntidadMapeoAprendido
import com.gym.app.data.local.entidad.EntidadListaCompra
import com.gym.app.data.local.entidad.EntidadItemListaCompra
import com.gym.app.data.local.entidad.EntidadAnalisisTecnica
import com.gym.app.data.local.entidad.EntidadFotoEvolucion
import com.gym.app.data.local.entidad.EntidadResultadoTestTiempo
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
import com.gym.app.domain.model.ResultadoBorradoDatosLocales
import com.gym.app.domain.repository.RepositorioCopiaSeguridad
import java.io.File

/**
 * @brief Implementación Room de la copia de seguridad local.
 * @param context Contexto para obtener la base de datos.
 */
class RepositorioCopiaSeguridadRoom(context: Context) : RepositorioCopiaSeguridad {

    /** Contexto de aplicación, para borrar también las fotos internas. */
    private val contextoAplicacion: Context = context.applicationContext

    private val db = BaseDeDatosGYM.obtenerInstancia(context)

    override val versionBaseDatos: Int = BaseDeDatosGYM.VERSION_ACTUAL

    override suspend fun exportar(ahoraEpochMs: Long): CopiaSeguridad {
        val dao = db.daoCopiaSeguridad()
        // Lectura dentro de una transacción para que la copia sea una foto
        // coherente de un instante, aunque algo escriba a la vez.
        return db.withTransaction {
            CopiaSeguridad(
                cabecera = CabeceraCopiaSeguridad(
                    fechaExportacionEpochMs = ahoraEpochMs,
                    versionBaseDatos = BaseDeDatosGYM.VERSION_ACTUAL
                ),
                perfiles = dao.obtenerPerfiles().map { it.aCopia() },
                ejercicios = dao.obtenerEjercicios().map { it.aCopia() },
                rutinas = dao.obtenerRutinas().map { it.aCopia() },
                bloquesRutina = dao.obtenerBloquesRutina().map { it.aCopia() },
                sesiones = dao.obtenerSesiones().map { it.aCopia() },
                series = dao.obtenerSeries().map { it.aCopia() },
                entrenamientos = dao.obtenerEntrenamientos().map { it.aCopia() },
                comidas = dao.obtenerComidas().map { it.aCopia() },
                planesComida = dao.obtenerPlanesComida().map { it.aCopia() },
                tomas = dao.obtenerTomas().map { it.aCopia() },
                ingredientesToma = dao.obtenerIngredientesToma().map { it.aCopia() },
                ingestas = dao.obtenerIngestas().map { it.aCopia() },
                adherencia = dao.obtenerAdherencia().map { it.aCopia() },
                agua = dao.obtenerAgua().map { it.aCopia() },
                pesos = dao.obtenerPesos().map { it.aCopia() },
                medidas = dao.obtenerMedidas().map { it.aCopia() },
                gimnasios = dao.obtenerGimnasios().map { it.aCopia() },
                maquinas = dao.obtenerMaquinas().map { it.aCopia() },
                mapeosAprendidos = dao.obtenerMapeosAprendidos().map { it.aCopia() },
                listasCompra = dao.obtenerListasCompra().map { it.aCopia() },
                itemsListaCompra = dao.obtenerItemsListaCompra().map { it.aCopia() },
                analisisTecnica = dao.obtenerAnalisisTecnica().map { it.aCopia() },
                fotosEvolucion = dao.obtenerFotosEvolucion().map { it.aCopia() },
                resultadosTestTiempo = dao.obtenerResultadosTestTiempo().map { it.aCopia() }
            )
        }
    }

    override suspend fun restaurar(copia: CopiaSeguridad) {
        val dao = db.daoCopiaSeguridad()
        db.withTransaction {
            vaciarTodasLasTablas(dao)
            // Insertar de padres a hijos. Si una inserción choca (p. ej.
            // un índice único), la transacción entera se revierte.
            dao.insertarPerfiles(copia.perfiles.map { it.aEntidad() })
            dao.insertarEjercicios(copia.ejercicios.map { it.aEntidad() })
            dao.insertarRutinas(copia.rutinas.map { it.aEntidad() })
            dao.insertarBloquesRutina(copia.bloquesRutina.map { it.aEntidad() })
            dao.insertarSesiones(copia.sesiones.map { it.aEntidad() })
            dao.insertarSeries(copia.series.map { it.aEntidad() })
            dao.insertarEntrenamientos(copia.entrenamientos.map { it.aEntidad() })
            dao.insertarComidas(copia.comidas.map { it.aEntidad() })
            dao.insertarPlanesComida(copia.planesComida.map { it.aEntidad() })
            dao.insertarTomas(copia.tomas.map { it.aEntidad() })
            dao.insertarIngredientesToma(copia.ingredientesToma.map { it.aEntidad() })
            dao.insertarIngestas(copia.ingestas.map { it.aEntidad() })
            dao.insertarAdherencia(copia.adherencia.map { it.aEntidad() })
            dao.insertarAgua(copia.agua.map { it.aEntidad() })
            dao.insertarPesos(copia.pesos.map { it.aEntidad() })
            dao.insertarMedidas(copia.medidas.map { it.aEntidad() })
            dao.insertarGimnasios(copia.gimnasios.map { it.aEntidad() })
            dao.insertarMaquinas(copia.maquinas.map { it.aEntidad() })
            dao.insertarMapeosAprendidos(copia.mapeosAprendidos.map { it.aEntidad() })
            dao.insertarListasCompra(copia.listasCompra.map { it.aEntidad() })
            dao.insertarItemsListaCompra(copia.itemsListaCompra.map { it.aEntidad() })
            dao.insertarAnalisisTecnica(copia.analisisTecnica.map { it.aEntidad() })
            dao.insertarFotosEvolucion(copia.fotosEvolucion.map { it.aEntidad() })
            dao.insertarResultadosTestTiempo(copia.resultadosTestTiempo.map { it.aEntidad() })
        }
    }

    override suspend fun borrarTodosLosDatosLocales(): ResultadoBorradoDatosLocales {
        val dao = db.daoCopiaSeguridad()
        // Contar y vaciar dentro de la misma transacción: el número que
        // se enseña al usuario es el que de verdad se borró, y si algo
        // falla a mitad no queda nada a medias.
        val registros = db.withTransaction {
            val total = dao.obtenerPerfiles().size + dao.obtenerEjercicios().size +
                dao.obtenerRutinas().size + dao.obtenerBloquesRutina().size +
                dao.obtenerSesiones().size + dao.obtenerSeries().size +
                dao.obtenerEntrenamientos().size + dao.obtenerComidas().size +
                dao.obtenerPlanesComida().size + dao.obtenerTomas().size +
                dao.obtenerIngredientesToma().size + dao.obtenerIngestas().size +
                dao.obtenerAdherencia().size + dao.obtenerAgua().size +
                dao.obtenerPesos().size + dao.obtenerMedidas().size +
                dao.obtenerGimnasios().size + dao.obtenerMaquinas().size +
                dao.obtenerMapeosAprendidos().size + dao.obtenerListasCompra().size +
                dao.obtenerItemsListaCompra().size + dao.obtenerAnalisisTecnica().size +
                dao.obtenerFotosEvolucion().size + dao.obtenerResultadosTestTiempo().size
            vaciarTodasLasTablas(dao)
            total
        }
        // Las fotos viven como archivos internos (carpeta «evolucion»):
        // borrar el registro sin la imagen no sería borrar de verdad.
        val carpetaFotos = File(contextoAplicacion.filesDir, "evolucion")
        var fotos = 0
        if (carpetaFotos.exists()) {
            carpetaFotos.walkBottomUp().forEach { archivo ->
                val eraArchivo = archivo.isFile
                if (archivo.delete() && eraArchivo) fotos++
            }
        }
        return ResultadoBorradoDatosLocales(
            registrosBorrados = registros,
            fotosBorradas = fotos
        )
    }

    /** Vacía las 24 tablas de hijos a padres (dentro de transacción). */
    private suspend fun vaciarTodasLasTablas(dao: DaoCopiaSeguridad) {
        dao.borrarResultadosTestTiempo()
        dao.borrarFotosEvolucion()
        dao.borrarAnalisisTecnica()
        dao.borrarItemsListaCompra()
        dao.borrarListasCompra()
        dao.borrarMapeosAprendidos()
        dao.borrarMaquinas()
        dao.borrarGimnasios()
        dao.borrarMedidas()
        dao.borrarPesos()
        dao.borrarAgua()
        dao.borrarAdherencia()
        dao.borrarIngestas()
        dao.borrarIngredientesToma()
        dao.borrarTomas()
        dao.borrarPlanesComida()
        dao.borrarComidas()
        dao.borrarEntrenamientos()
        dao.borrarSeries()
        dao.borrarSesiones()
        dao.borrarBloquesRutina()
        dao.borrarRutinas()
        dao.borrarEjercicios()
        dao.borrarPerfiles()
    }
}

/** Fila de «Perfil» a su forma en la copia. */
private fun EntidadPerfilUsuario.aCopia(): CopiaPerfilUsuario = CopiaPerfilUsuario(id = id, email = email, nombre = nombre, alias = alias, pesoObjetivoKg = pesoObjetivoKg, alturaCm = alturaCm, edad = edad, sexo = sexo, factorActividad = factorActividad, objetivo = objetivo, fechaNacimiento = fechaNacimiento)

/** Fila de «Perfil» de la copia a entidad Room. */
private fun CopiaPerfilUsuario.aEntidad(): EntidadPerfilUsuario = EntidadPerfilUsuario(id = id, email = email, nombre = nombre, alias = alias, pesoObjetivoKg = pesoObjetivoKg, alturaCm = alturaCm, edad = edad, sexo = sexo, factorActividad = factorActividad, objetivo = objetivo, fechaNacimiento = fechaNacimiento)

/** Fila de «Ejercicios del catálogo» a su forma en la copia. */
private fun EntidadEjercicio.aCopia(): CopiaEjercicio = CopiaEjercicio(id = id, userId = userId, nombre = nombre, grupoMuscularPrincipal = grupoMuscularPrincipal, grupoMuscularSecundario = grupoMuscularSecundario, maquinaId = maquinaId, equipamiento = equipamiento, instrucciones = instrucciones)

/** Fila de «Ejercicios del catálogo» de la copia a entidad Room. */
private fun CopiaEjercicio.aEntidad(): EntidadEjercicio = EntidadEjercicio(id = id, userId = userId, nombre = nombre, grupoMuscularPrincipal = grupoMuscularPrincipal, grupoMuscularSecundario = grupoMuscularSecundario, maquinaId = maquinaId, equipamiento = equipamiento, instrucciones = instrucciones)

/** Fila de «Rutinas» a su forma en la copia. */
private fun EntidadRutina.aCopia(): CopiaRutina = CopiaRutina(id = id, userId = userId, nombre = nombre, descripcion = descripcion, diasSemana = diasSemana)

/** Fila de «Rutinas» de la copia a entidad Room. */
private fun CopiaRutina.aEntidad(): EntidadRutina = EntidadRutina(id = id, userId = userId, nombre = nombre, descripcion = descripcion, diasSemana = diasSemana)

/** Fila de «Bloques de rutina» a su forma en la copia. */
private fun EntidadBloqueRutina.aCopia(): CopiaBloqueRutina = CopiaBloqueRutina(id = id, rutinaId = rutinaId, ejercicioId = ejercicioId, serie = serie, repeticiones = repeticiones, pesoKg = pesoKg, descansoSegundos = descansoSegundos, orden = orden)

/** Fila de «Bloques de rutina» de la copia a entidad Room. */
private fun CopiaBloqueRutina.aEntidad(): EntidadBloqueRutina = EntidadBloqueRutina(id = id, rutinaId = rutinaId, ejercicioId = ejercicioId, serie = serie, repeticiones = repeticiones, pesoKg = pesoKg, descansoSegundos = descansoSegundos, orden = orden)

/** Fila de «Sesiones de entrenamiento» a su forma en la copia. */
private fun EntidadSesionEntrenamiento.aCopia(): CopiaSesionEntrenamiento = CopiaSesionEntrenamiento(id = id, userId = userId, fecha = fecha, nombreRutina = nombreRutina, ejerciciosCompletados = ejerciciosCompletados, serieRealizadas = serieRealizadas, duracionMinutos = duracionMinutos, completo = completo, sincronizado = sincronizado)

/** Fila de «Sesiones de entrenamiento» de la copia a entidad Room. */
private fun CopiaSesionEntrenamiento.aEntidad(): EntidadSesionEntrenamiento = EntidadSesionEntrenamiento(id = id, userId = userId, fecha = fecha, nombreRutina = nombreRutina, ejerciciosCompletados = ejerciciosCompletados, serieRealizadas = serieRealizadas, duracionMinutos = duracionMinutos, completo = completo, sincronizado = sincronizado)

/** Fila de «Series realizadas» a su forma en la copia. */
private fun EntidadSerieRealizada.aCopia(): CopiaSerieRealizada = CopiaSerieRealizada(id = id, sesionId = sesionId, ejercicioId = ejercicioId, numeroSerie = numeroSerie, pesoKg = pesoKg, repeticiones = repeticiones, fecha = fecha, sincronizado = sincronizado, tipo = tipo, rpe = rpe)

/** Fila de «Series realizadas» de la copia a entidad Room. */
private fun CopiaSerieRealizada.aEntidad(): EntidadSerieRealizada = EntidadSerieRealizada(id = id, sesionId = sesionId, ejercicioId = ejercicioId, numeroSerie = numeroSerie, pesoKg = pesoKg, repeticiones = repeticiones, fecha = fecha, sincronizado = sincronizado, tipo = tipo, rpe = rpe)

/** Fila de «Entrenamientos (calendario)» a su forma en la copia. */
private fun EntidadEntrenamiento.aCopia(): CopiaEntrenamiento = CopiaEntrenamiento(id = id, userId = userId, nombre = nombre, grupoMuscular = grupoMuscular, seriesTotales = seriesTotales, ejerciciosRealizados = ejerciciosRealizados, totalEjercicios = totalEjercicios, duracionMinutos = duracionMinutos, completo = completo, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Entrenamientos (calendario)» de la copia a entidad Room. */
private fun CopiaEntrenamiento.aEntidad(): EntidadEntrenamiento = EntidadEntrenamiento(id = id, userId = userId, nombre = nombre, grupoMuscular = grupoMuscular, seriesTotales = seriesTotales, ejerciciosRealizados = ejerciciosRealizados, totalEjercicios = totalEjercicios, duracionMinutos = duracionMinutos, completo = completo, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Comidas registradas» a su forma en la copia. */
private fun EntidadComida.aCopia(): CopiaComida = CopiaComida(id = id, userId = userId, nombre = nombre, kcal = kcal, proteinasG = proteinasG, carbohidratosG = carbohidratosG, grasasG = grasasG, tipoIngesta = tipoIngesta, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Comidas registradas» de la copia a entidad Room. */
private fun CopiaComida.aEntidad(): EntidadComida = EntidadComida(id = id, userId = userId, nombre = nombre, kcal = kcal, proteinasG = proteinasG, carbohidratosG = carbohidratosG, grasasG = grasasG, tipoIngesta = tipoIngesta, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Planes de comida» a su forma en la copia. */
private fun EntidadPlanComida.aCopia(): CopiaPlanComida = CopiaPlanComida(id = id, userId = userId, nombre = nombre, fecha = fecha, origenImportacion = origenImportacion)

/** Fila de «Planes de comida» de la copia a entidad Room. */
private fun CopiaPlanComida.aEntidad(): EntidadPlanComida = EntidadPlanComida(id = id, userId = userId, nombre = nombre, fecha = fecha, origenImportacion = origenImportacion)

/** Fila de «Tomas del plan» a su forma en la copia. */
private fun EntidadToma.aCopia(): CopiaToma = CopiaToma(id = id, planComidaId = planComidaId, tipoIngesta = tipoIngesta, orden = orden, horaSugerida = horaSugerida)

/** Fila de «Tomas del plan» de la copia a entidad Room. */
private fun CopiaToma.aEntidad(): EntidadToma = EntidadToma(id = id, planComidaId = planComidaId, tipoIngesta = tipoIngesta, orden = orden, horaSugerida = horaSugerida)

/** Fila de «Ingredientes de las tomas» a su forma en la copia. */
private fun EntidadIngredienteToma.aCopia(): CopiaIngredienteToma = CopiaIngredienteToma(id = id, tomaId = tomaId, alimentoId = alimentoId, nombre = nombre, cantidadGramos = cantidadGramos, pesaje = pesaje, origenPlan = origenPlan)

/** Fila de «Ingredientes de las tomas» de la copia a entidad Room. */
private fun CopiaIngredienteToma.aEntidad(): EntidadIngredienteToma = EntidadIngredienteToma(id = id, tomaId = tomaId, alimentoId = alimentoId, nombre = nombre, cantidadGramos = cantidadGramos, pesaje = pesaje, origenPlan = origenPlan)

/** Fila de «Ingestas reales» a su forma en la copia. */
private fun EntidadIngestaRegistrada.aCopia(): CopiaIngestaRegistrada = CopiaIngestaRegistrada(id = id, userId = userId, nombre = nombre, kcal = kcal, proteinasG = proteinasG, carbohidratosG = carbohidratosG, grasasG = grasasG, tipoIngesta = tipoIngesta, fecha = fecha, momentoDia = momentoDia, origen = origen, sincronizado = sincronizado)

/** Fila de «Ingestas reales» de la copia a entidad Room. */
private fun CopiaIngestaRegistrada.aEntidad(): EntidadIngestaRegistrada = EntidadIngestaRegistrada(id = id, userId = userId, nombre = nombre, kcal = kcal, proteinasG = proteinasG, carbohidratosG = carbohidratosG, grasasG = grasasG, tipoIngesta = tipoIngesta, fecha = fecha, momentoDia = momentoDia, origen = origen, sincronizado = sincronizado)

/** Fila de «Adherencia (cumple/libre/no cumple)» a su forma en la copia. */
private fun EntidadRegistroAdherencia.aCopia(): CopiaRegistroAdherencia = CopiaRegistroAdherencia(id = id, userId = userId, fechaDia = fechaDia, tipoIngesta = tipoIngesta, estado = estado, nota = nota, sincronizado = sincronizado)

/** Fila de «Adherencia (cumple/libre/no cumple)» de la copia a entidad Room. */
private fun CopiaRegistroAdherencia.aEntidad(): EntidadRegistroAdherencia = EntidadRegistroAdherencia(id = id, userId = userId, fechaDia = fechaDia, tipoIngesta = tipoIngesta, estado = estado, nota = nota, sincronizado = sincronizado)

/** Fila de «Registros de agua» a su forma en la copia. */
private fun EntidadRegistroAgua.aCopia(): CopiaRegistroAgua = CopiaRegistroAgua(id = id, userId = userId, mililitros = mililitros, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Registros de agua» de la copia a entidad Room. */
private fun CopiaRegistroAgua.aEntidad(): EntidadRegistroAgua = EntidadRegistroAgua(id = id, userId = userId, mililitros = mililitros, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Registros de peso» a su forma en la copia. */
private fun EntidadRegistroPeso.aCopia(): CopiaRegistroPeso = CopiaRegistroPeso(id = id, userId = userId, pesoKg = pesoKg, grasaCorporal = grasaCorporal, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Registros de peso» de la copia a entidad Room. */
private fun CopiaRegistroPeso.aEntidad(): EntidadRegistroPeso = EntidadRegistroPeso(id = id, userId = userId, pesoKg = pesoKg, grasaCorporal = grasaCorporal, fecha = fecha, sincronizado = sincronizado)

/** Fila de «Medidas corporales» a su forma en la copia. */
private fun EntidadRegistroMedidas.aCopia(): CopiaRegistroMedidas = CopiaRegistroMedidas(id = id, userId = userId, fechaDia = fechaDia, cinturaCm = cinturaCm, pechoCm = pechoCm, brazoCm = brazoCm, musloCm = musloCm, caderaCm = caderaCm, sincronizado = sincronizado)

/** Fila de «Medidas corporales» de la copia a entidad Room. */
private fun CopiaRegistroMedidas.aEntidad(): EntidadRegistroMedidas = EntidadRegistroMedidas(id = id, userId = userId, fechaDia = fechaDia, cinturaCm = cinturaCm, pechoCm = pechoCm, brazoCm = brazoCm, musloCm = musloCm, caderaCm = caderaCm, sincronizado = sincronizado)

/** Fila de «Gimnasios» a su forma en la copia. */
private fun EntidadGimnasio.aCopia(): CopiaGimnasio = CopiaGimnasio(id = id, userId = userId, nombre = nombre, direccion = direccion)

/** Fila de «Gimnasios» de la copia a entidad Room. */
private fun CopiaGimnasio.aEntidad(): EntidadGimnasio = EntidadGimnasio(id = id, userId = userId, nombre = nombre, direccion = direccion)

/** Fila de «Máquinas y material» a su forma en la copia. */
private fun EntidadMaquina.aCopia(): CopiaMaquina = CopiaMaquina(id = id, gimnasioId = gimnasioId, nombre = nombre, grupoMuscular = grupoMuscular, tipoEquipamiento = tipoEquipamiento, disponible = disponible, marca = marca, modelo = modelo, ejerciciosPosibles = ejerciciosPosibles, sinonimos = sinonimos)

/** Fila de «Máquinas y material» de la copia a entidad Room. */
private fun CopiaMaquina.aEntidad(): EntidadMaquina = EntidadMaquina(id = id, gimnasioId = gimnasioId, nombre = nombre, grupoMuscular = grupoMuscular, tipoEquipamiento = tipoEquipamiento, disponible = disponible, marca = marca, modelo = modelo, ejerciciosPosibles = ejerciciosPosibles, sinonimos = sinonimos)

/** Fila de «Mapeos aprendidos ejercicio-máquina» a su forma en la copia. */
private fun EntidadMapeoAprendido.aCopia(): CopiaMapeoAprendido = CopiaMapeoAprendido(nombreNormalizado = nombreNormalizado, maquinaId = maquinaId, fecha = fecha)

/** Fila de «Mapeos aprendidos ejercicio-máquina» de la copia a entidad Room. */
private fun CopiaMapeoAprendido.aEntidad(): EntidadMapeoAprendido = EntidadMapeoAprendido(nombreNormalizado = nombreNormalizado, maquinaId = maquinaId, fecha = fecha)

/** Fila de «Listas de la compra» a su forma en la copia. */
private fun EntidadListaCompra.aCopia(): CopiaListaCompra = CopiaListaCompra(id = id, userId = userId, semanaInicio = semanaInicio)

/** Fila de «Listas de la compra» de la copia a entidad Room. */
private fun CopiaListaCompra.aEntidad(): EntidadListaCompra = EntidadListaCompra(id = id, userId = userId, semanaInicio = semanaInicio)

/** Fila de «Artículos de la lista de la compra» a su forma en la copia. */
private fun EntidadItemListaCompra.aCopia(): CopiaItemListaCompra = CopiaItemListaCompra(id = id, listaId = listaId, nombreAlimento = nombreAlimento, cantidadGramos = cantidadGramos, unidadComercial = unidadComercial, cantidadPaquetes = cantidadPaquetes, supermercado = supermercado, tipoIngestaOrigen = tipoIngestaOrigen, comprado = comprado)

/** Fila de «Artículos de la lista de la compra» de la copia a entidad Room. */
private fun CopiaItemListaCompra.aEntidad(): EntidadItemListaCompra = EntidadItemListaCompra(id = id, listaId = listaId, nombreAlimento = nombreAlimento, cantidadGramos = cantidadGramos, unidadComercial = unidadComercial, cantidadPaquetes = cantidadPaquetes, supermercado = supermercado, tipoIngestaOrigen = tipoIngestaOrigen, comprado = comprado)

/** Fila de «Análisis de técnica por vídeo» a su forma en la copia. */
private fun EntidadAnalisisTecnica.aCopia(): CopiaAnalisisTecnica = CopiaAnalisisTecnica(id = id, userId = userId, ejercicioNombre = ejercicioNombre, patron = patron, fechaHoraEpochMs = fechaHoraEpochMs, totalRepeticiones = totalRepeticiones, totalAvisos = totalAvisos, fotogramasAnalizados = fotogramasAnalizados, versionReglas = versionReglas, notaGeneral = notaGeneral, detalleCodificado = detalleCodificado, sincronizado = sincronizado)

/** Fila de «Análisis de técnica por vídeo» de la copia a entidad Room. */
private fun CopiaAnalisisTecnica.aEntidad(): EntidadAnalisisTecnica = EntidadAnalisisTecnica(id = id, userId = userId, ejercicioNombre = ejercicioNombre, patron = patron, fechaHoraEpochMs = fechaHoraEpochMs, totalRepeticiones = totalRepeticiones, totalAvisos = totalAvisos, fotogramasAnalizados = fotogramasAnalizados, versionReglas = versionReglas, notaGeneral = notaGeneral, detalleCodificado = detalleCodificado, sincronizado = sincronizado)

/** Fila de «Fotos de evolución (solo metadatos)» a su forma en la copia. */
private fun EntidadFotoEvolucion.aCopia(): CopiaFotoEvolucion = CopiaFotoEvolucion(id = id, userId = userId, fechaDia = fechaDia, vista = vista, nombreArchivo = nombreArchivo, sincronizado = sincronizado)

/** Fila de «Fotos de evolución (solo metadatos)» de la copia a entidad Room. */
private fun CopiaFotoEvolucion.aEntidad(): EntidadFotoEvolucion = EntidadFotoEvolucion(id = id, userId = userId, fechaDia = fechaDia, vista = vista, nombreArchivo = nombreArchivo, sincronizado = sincronizado)


/** Fila de «Tests de tiempo» a su forma en la copia. */
private fun EntidadResultadoTestTiempo.aCopia(): CopiaResultadoTestTiempo = CopiaResultadoTestTiempo(id = id, userId = userId, tipo = tipo, nombrePersonalizado = nombrePersonalizado, segundos = segundos, fechaDia = fechaDia, creadoEpochMs = creadoEpochMs, pesoKg = pesoKg, notas = notas, sincronizado = sincronizado)

/** Fila de «Tests de tiempo» de la copia a entidad Room. */
private fun CopiaResultadoTestTiempo.aEntidad(): EntidadResultadoTestTiempo = EntidadResultadoTestTiempo(id = id, userId = userId, tipo = tipo, nombrePersonalizado = nombrePersonalizado, segundos = segundos, fechaDia = fechaDia, creadoEpochMs = creadoEpochMs, pesoKg = pesoKg, notas = notas, sincronizado = sincronizado)
