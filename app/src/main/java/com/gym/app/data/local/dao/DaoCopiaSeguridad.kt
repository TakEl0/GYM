/**
 * @file DaoCopiaSeguridad.kt
 * @brief Acceso a TODAS las tablas para la copia de seguridad local.
 *
 * Solo lo usa la copia de seguridad: leer cada tabla entera, vaciarla e
 * insertar en bloque. La restauración se hace dentro de una transacción de
 * Room en el repositorio, así que si algo falla a mitad no queda nada a
 * medias: o entra la copia entera o se quedan los datos que había.
 */
package com.gym.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

/** DAO de copia de seguridad: lectura, vaciado e inserción en bloque por tabla. */
@Dao
interface DaoCopiaSeguridad {

    /** Todas las filas de «Perfil». */
    @Query("SELECT * FROM perfil_usuario")
    suspend fun obtenerPerfiles(): List<EntidadPerfilUsuario>

    /** Vacía «Perfil» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM perfil_usuario")
    suspend fun borrarPerfiles()

    /** Inserta en bloque las filas restauradas de «Perfil». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarPerfiles(filas: List<EntidadPerfilUsuario>)

    /** Todas las filas de «Ejercicios del catálogo». */
    @Query("SELECT * FROM ejercicio")
    suspend fun obtenerEjercicios(): List<EntidadEjercicio>

    /** Vacía «Ejercicios del catálogo» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM ejercicio")
    suspend fun borrarEjercicios()

    /** Inserta en bloque las filas restauradas de «Ejercicios del catálogo». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarEjercicios(filas: List<EntidadEjercicio>)

    /** Todas las filas de «Rutinas». */
    @Query("SELECT * FROM rutina")
    suspend fun obtenerRutinas(): List<EntidadRutina>

    /** Vacía «Rutinas» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM rutina")
    suspend fun borrarRutinas()

    /** Inserta en bloque las filas restauradas de «Rutinas». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarRutinas(filas: List<EntidadRutina>)

    /** Todas las filas de «Bloques de rutina». */
    @Query("SELECT * FROM bloque_rutina")
    suspend fun obtenerBloquesRutina(): List<EntidadBloqueRutina>

    /** Vacía «Bloques de rutina» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM bloque_rutina")
    suspend fun borrarBloquesRutina()

    /** Inserta en bloque las filas restauradas de «Bloques de rutina». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarBloquesRutina(filas: List<EntidadBloqueRutina>)

    /** Todas las filas de «Sesiones de entrenamiento». */
    @Query("SELECT * FROM sesion_entrenamiento")
    suspend fun obtenerSesiones(): List<EntidadSesionEntrenamiento>

    /** Vacía «Sesiones de entrenamiento» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM sesion_entrenamiento")
    suspend fun borrarSesiones()

    /** Inserta en bloque las filas restauradas de «Sesiones de entrenamiento». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarSesiones(filas: List<EntidadSesionEntrenamiento>)

    /** Todas las filas de «Series realizadas». */
    @Query("SELECT * FROM serie_realizada")
    suspend fun obtenerSeries(): List<EntidadSerieRealizada>

    /** Vacía «Series realizadas» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM serie_realizada")
    suspend fun borrarSeries()

    /** Inserta en bloque las filas restauradas de «Series realizadas». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarSeries(filas: List<EntidadSerieRealizada>)

    /** Todas las filas de «Entrenamientos (calendario)». */
    @Query("SELECT * FROM entrenamientos")
    suspend fun obtenerEntrenamientos(): List<EntidadEntrenamiento>

    /** Vacía «Entrenamientos (calendario)» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM entrenamientos")
    suspend fun borrarEntrenamientos()

    /** Inserta en bloque las filas restauradas de «Entrenamientos (calendario)». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarEntrenamientos(filas: List<EntidadEntrenamiento>)

    /** Todas las filas de «Comidas registradas». */
    @Query("SELECT * FROM comidas")
    suspend fun obtenerComidas(): List<EntidadComida>

    /** Vacía «Comidas registradas» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM comidas")
    suspend fun borrarComidas()

    /** Inserta en bloque las filas restauradas de «Comidas registradas». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarComidas(filas: List<EntidadComida>)

    /** Todas las filas de «Planes de comida». */
    @Query("SELECT * FROM plan_comida")
    suspend fun obtenerPlanesComida(): List<EntidadPlanComida>

    /** Vacía «Planes de comida» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM plan_comida")
    suspend fun borrarPlanesComida()

    /** Inserta en bloque las filas restauradas de «Planes de comida». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarPlanesComida(filas: List<EntidadPlanComida>)

    /** Todas las filas de «Tomas del plan». */
    @Query("SELECT * FROM toma")
    suspend fun obtenerTomas(): List<EntidadToma>

    /** Vacía «Tomas del plan» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM toma")
    suspend fun borrarTomas()

    /** Inserta en bloque las filas restauradas de «Tomas del plan». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarTomas(filas: List<EntidadToma>)

    /** Todas las filas de «Ingredientes de las tomas». */
    @Query("SELECT * FROM ingrediente_toma")
    suspend fun obtenerIngredientesToma(): List<EntidadIngredienteToma>

    /** Vacía «Ingredientes de las tomas» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM ingrediente_toma")
    suspend fun borrarIngredientesToma()

    /** Inserta en bloque las filas restauradas de «Ingredientes de las tomas». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarIngredientesToma(filas: List<EntidadIngredienteToma>)

    /** Todas las filas de «Ingestas reales». */
    @Query("SELECT * FROM ingesta_registrada")
    suspend fun obtenerIngestas(): List<EntidadIngestaRegistrada>

    /** Vacía «Ingestas reales» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM ingesta_registrada")
    suspend fun borrarIngestas()

    /** Inserta en bloque las filas restauradas de «Ingestas reales». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarIngestas(filas: List<EntidadIngestaRegistrada>)

    /** Todas las filas de «Adherencia (cumple/libre/no cumple)». */
    @Query("SELECT * FROM registros_adherencia")
    suspend fun obtenerAdherencia(): List<EntidadRegistroAdherencia>

    /** Vacía «Adherencia (cumple/libre/no cumple)» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM registros_adherencia")
    suspend fun borrarAdherencia()

    /** Inserta en bloque las filas restauradas de «Adherencia (cumple/libre/no cumple)». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarAdherencia(filas: List<EntidadRegistroAdherencia>)

    /** Todas las filas de «Registros de agua». */
    @Query("SELECT * FROM registros_agua")
    suspend fun obtenerAgua(): List<EntidadRegistroAgua>

    /** Vacía «Registros de agua» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM registros_agua")
    suspend fun borrarAgua()

    /** Inserta en bloque las filas restauradas de «Registros de agua». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarAgua(filas: List<EntidadRegistroAgua>)

    /** Todas las filas de «Registros de peso». */
    @Query("SELECT * FROM registros_peso")
    suspend fun obtenerPesos(): List<EntidadRegistroPeso>

    /** Vacía «Registros de peso» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM registros_peso")
    suspend fun borrarPesos()

    /** Inserta en bloque las filas restauradas de «Registros de peso». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarPesos(filas: List<EntidadRegistroPeso>)

    /** Todas las filas de «Medidas corporales». */
    @Query("SELECT * FROM registros_medidas")
    suspend fun obtenerMedidas(): List<EntidadRegistroMedidas>

    /** Vacía «Medidas corporales» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM registros_medidas")
    suspend fun borrarMedidas()

    /** Inserta en bloque las filas restauradas de «Medidas corporales». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarMedidas(filas: List<EntidadRegistroMedidas>)

    /** Todas las filas de «Gimnasios». */
    @Query("SELECT * FROM gimnasio")
    suspend fun obtenerGimnasios(): List<EntidadGimnasio>

    /** Vacía «Gimnasios» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM gimnasio")
    suspend fun borrarGimnasios()

    /** Inserta en bloque las filas restauradas de «Gimnasios». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarGimnasios(filas: List<EntidadGimnasio>)

    /** Todas las filas de «Máquinas y material». */
    @Query("SELECT * FROM maquina")
    suspend fun obtenerMaquinas(): List<EntidadMaquina>

    /** Vacía «Máquinas y material» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM maquina")
    suspend fun borrarMaquinas()

    /** Inserta en bloque las filas restauradas de «Máquinas y material». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarMaquinas(filas: List<EntidadMaquina>)

    /** Todas las filas de «Mapeos aprendidos ejercicio-máquina». */
    @Query("SELECT * FROM mapeos_aprendidos")
    suspend fun obtenerMapeosAprendidos(): List<EntidadMapeoAprendido>

    /** Vacía «Mapeos aprendidos ejercicio-máquina» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM mapeos_aprendidos")
    suspend fun borrarMapeosAprendidos()

    /** Inserta en bloque las filas restauradas de «Mapeos aprendidos ejercicio-máquina». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarMapeosAprendidos(filas: List<EntidadMapeoAprendido>)

    /** Todas las filas de «Listas de la compra». */
    @Query("SELECT * FROM lista_compra")
    suspend fun obtenerListasCompra(): List<EntidadListaCompra>

    /** Vacía «Listas de la compra» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM lista_compra")
    suspend fun borrarListasCompra()

    /** Inserta en bloque las filas restauradas de «Listas de la compra». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarListasCompra(filas: List<EntidadListaCompra>)

    /** Todas las filas de «Artículos de la lista de la compra». */
    @Query("SELECT * FROM item_lista_compra")
    suspend fun obtenerItemsListaCompra(): List<EntidadItemListaCompra>

    /** Vacía «Artículos de la lista de la compra» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM item_lista_compra")
    suspend fun borrarItemsListaCompra()

    /** Inserta en bloque las filas restauradas de «Artículos de la lista de la compra». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarItemsListaCompra(filas: List<EntidadItemListaCompra>)

    /** Todas las filas de «Análisis de técnica por vídeo». */
    @Query("SELECT * FROM analisis_tecnica")
    suspend fun obtenerAnalisisTecnica(): List<EntidadAnalisisTecnica>

    /** Vacía «Análisis de técnica por vídeo» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM analisis_tecnica")
    suspend fun borrarAnalisisTecnica()

    /** Inserta en bloque las filas restauradas de «Análisis de técnica por vídeo». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarAnalisisTecnica(filas: List<EntidadAnalisisTecnica>)

    /** Todas las filas de «Fotos de evolución (solo metadatos)». */
    @Query("SELECT * FROM fotos_evolucion")
    suspend fun obtenerFotosEvolucion(): List<EntidadFotoEvolucion>

    /** Vacía «Fotos de evolución (solo metadatos)» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM fotos_evolucion")
    suspend fun borrarFotosEvolucion()

    /** Inserta en bloque las filas restauradas de «Fotos de evolución (solo metadatos)». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarFotosEvolucion(filas: List<EntidadFotoEvolucion>)

    /** Todas las filas de «Tests de tiempo». */
    @Query("SELECT * FROM resultados_test_tiempo")
    suspend fun obtenerResultadosTestTiempo(): List<EntidadResultadoTestTiempo>

    /** Vacía «Tests de tiempo» (solo dentro de la transacción de restauración). */
    @Query("DELETE FROM resultados_test_tiempo")
    suspend fun borrarResultadosTestTiempo()

    /** Inserta en bloque las filas restauradas de «Tests de tiempo». */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarResultadosTestTiempo(filas: List<EntidadResultadoTestTiempo>)
}
