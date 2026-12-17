/**
 * @file CopiaSeguridad.kt
 * @brief Modelo de la copia de seguridad local completa de GYM.
 *
 * La copia es un único archivo JSON versionado con TODAS las tablas de la
 * base de datos local (Room): perfil, ejercicios, rutinas y bloques,
 * sesiones y series, entrenamientos, comidas, planes con tomas e
 * ingredientes, ingestas, adherencia, agua, peso, medidas, gimnasios con
 * máquinas y mapeos aprendidos, lista de la compra, análisis de técnica y
 * fotos de evolución y resultados de tests de tiempo.
 *
 * Decisión sobre las fotos de evolución: van SOLO los metadatos (fecha,
 * vista y nombre de archivo), nunca la imagen. Las fotos se guardan a
 * máxima resolución en el almacenamiento interno; incrustarlas en base64
 * inflaría el archivo un tercio más sobre varios megas por foto y haría la
 * copia inmanejable para guardar o compartir. Al restaurar en el mismo
 * móvil, los archivos siguen ahí y las fotos se ven; en un móvil nuevo, el
 * resto de datos se restaura igual y esas fotos quedan como registro sin
 * imagen (la pantalla de evolución ya tolera el archivo ausente). La
 * pantalla de copia lo avisa en lenguaje llano antes de exportar.
 *
 * Sin cuenta, sin servidor y sin coste: el archivo es del usuario y no se
 * sube a ningún sitio. La sincronización con Supabase sigue siendo Fase 3.
 */
package com.gym.app.domain.model

import kotlinx.serialization.Serializable

/** Identificador de formato que lleva la cabecera de toda copia válida. */
const val FORMATO_COPIA_SEGURIDAD: String = "gym-copia-seguridad"

/** Versión actual del formato de copia. Sube solo si cambia la estructura. */
const val VERSION_FORMATO_COPIA_SEGURIDAD: Int = 1

/**
 * @brief Cabecera versionada de la copia.
 * @property formato Siempre [FORMATO_COPIA_SEGURIDAD]; si no, no es una copia de GYM.
 * @property versionFormato Versión de la estructura JSON.
 * @property fechaExportacionEpochMs Momento de la exportación (epoch millis).
 * @property versionBaseDatos Versión de Room de la que salieron los datos.
 * @property aplicacion Nombre de la app que creó la copia.
 */
@Serializable
data class CabeceraCopiaSeguridad(
    val formato: String = FORMATO_COPIA_SEGURIDAD,
    val versionFormato: Int = VERSION_FORMATO_COPIA_SEGURIDAD,
    val fechaExportacionEpochMs: Long,
    val versionBaseDatos: Int,
    val aplicacion: String = "GYM"
)

/**
 * @brief Copia completa: cabecera y una lista por cada tabla local.
 *
 * Las listas no tienen valor por defecto a propósito: si a un archivo le
 * falta una tabla, la lectura falla y no se restaura nada, en vez de
 * interpretar la tabla ausente como vacía y borrar datos al restaurar.
 * La única excepción es `resultadosTestTiempo`, tabla nacida después de
 * las primeras copias: en una copia antigua su ausencia significa que
 * aún no existían esos datos, no que el archivo esté dañado.
 */
@Serializable
data class CopiaSeguridad(
    val cabecera: CabeceraCopiaSeguridad,
    /** Perfil. */
    val perfiles: List<CopiaPerfilUsuario>,
    /** Ejercicios del catálogo. */
    val ejercicios: List<CopiaEjercicio>,
    /** Rutinas. */
    val rutinas: List<CopiaRutina>,
    /** Bloques de rutina. */
    val bloquesRutina: List<CopiaBloqueRutina>,
    /** Sesiones de entrenamiento. */
    val sesiones: List<CopiaSesionEntrenamiento>,
    /** Series realizadas. */
    val series: List<CopiaSerieRealizada>,
    /** Entrenamientos (calendario). */
    val entrenamientos: List<CopiaEntrenamiento>,
    /** Comidas registradas. */
    val comidas: List<CopiaComida>,
    /** Planes de comida. */
    val planesComida: List<CopiaPlanComida>,
    /** Tomas del plan. */
    val tomas: List<CopiaToma>,
    /** Ingredientes de las tomas. */
    val ingredientesToma: List<CopiaIngredienteToma>,
    /** Ingestas reales. */
    val ingestas: List<CopiaIngestaRegistrada>,
    /** Adherencia (cumple/libre/no cumple). */
    val adherencia: List<CopiaRegistroAdherencia>,
    /** Registros de agua. */
    val agua: List<CopiaRegistroAgua>,
    /** Registros de peso. */
    val pesos: List<CopiaRegistroPeso>,
    /** Medidas corporales. */
    val medidas: List<CopiaRegistroMedidas>,
    /** Gimnasios. */
    val gimnasios: List<CopiaGimnasio>,
    /** Máquinas y material. */
    val maquinas: List<CopiaMaquina>,
    /** Mapeos aprendidos ejercicio-máquina. */
    val mapeosAprendidos: List<CopiaMapeoAprendido>,
    /** Listas de la compra. */
    val listasCompra: List<CopiaListaCompra>,
    /** Artículos de la lista de la compra. */
    val itemsListaCompra: List<CopiaItemListaCompra>,
    /** Análisis de técnica por vídeo. */
    val analisisTecnica: List<CopiaAnalisisTecnica>,
    /** Fotos de evolución (solo metadatos). */
    val fotosEvolucion: List<CopiaFotoEvolucion>,
    /**
     * Resultados de tests de tiempo. Es la única lista con valor por
     * defecto: las copias creadas antes de que existieran estos tests
     * (base de datos 13 o anterior) no traen la clave y deben seguir
     * pudiendo restaurarse; en ellas, simplemente no había resultados.
     */
    val resultadosTestTiempo: List<CopiaResultadoTestTiempo> = emptyList()
)

/** Fila de «Perfil» en la copia (tabla `perfil_usuario`). */
@Serializable
data class CopiaPerfilUsuario(
    val id: String,
    val email: String,
    val nombre: String,
    val alias: String? = null,
    val pesoObjetivoKg: Double? = null,
    val alturaCm: Double? = null,
    val edad: Int? = null,
    val sexo: String? = null,
    val factorActividad: String? = null,
    val objetivo: String? = null,
    val fechaNacimiento: Long? = null
)

/** Fila de «Ejercicios del catálogo» en la copia (tabla `ejercicio`). */
@Serializable
data class CopiaEjercicio(
    val id: String,
    val userId: String,
    val nombre: String,
    val grupoMuscularPrincipal: String,
    val grupoMuscularSecundario: String? = null,
    val maquinaId: String? = null,
    val equipamiento: String,
    val instrucciones: String? = null
)

/** Fila de «Rutinas» en la copia (tabla `rutina`). */
@Serializable
data class CopiaRutina(
    val id: String,
    val userId: String,
    val nombre: String,
    val descripcion: String? = null,
    val diasSemana: String
)

/** Fila de «Bloques de rutina» en la copia (tabla `bloque_rutina`). */
@Serializable
data class CopiaBloqueRutina(
    val id: String,
    val rutinaId: String,
    val ejercicioId: String,
    val serie: Int,
    val repeticiones: Int,
    val pesoKg: Double? = null,
    val descansoSegundos: Int,
    val orden: Int = 0
)

/** Fila de «Sesiones de entrenamiento» en la copia (tabla `sesion_entrenamiento`). */
@Serializable
data class CopiaSesionEntrenamiento(
    val id: String,
    val userId: String,
    val fecha: Long,
    val nombreRutina: String,
    val ejerciciosCompletados: String,
    val serieRealizadas: Int,
    val duracionMinutos: Int,
    val completo: Boolean,
    val sincronizado: Boolean
)

/** Fila de «Series realizadas» en la copia (tabla `serie_realizada`). */
@Serializable
data class CopiaSerieRealizada(
    val id: String,
    val sesionId: String,
    val ejercicioId: String,
    val numeroSerie: Int,
    val pesoKg: Double,
    val repeticiones: Int,
    val fecha: Long,
    val sincronizado: Boolean,
    val tipo: String = "EFECTIVA",
    val rpe: Double? = null
)

/** Fila de «Entrenamientos (calendario)» en la copia (tabla `entrenamientos`). */
@Serializable
data class CopiaEntrenamiento(
    val id: String,
    val userId: String,
    val nombre: String,
    val grupoMuscular: List<String>,
    val seriesTotales: Int,
    val ejerciciosRealizados: Int,
    val totalEjercicios: Int,
    val duracionMinutos: Int,
    val completo: Boolean,
    val fecha: Long = 0L,
    val sincronizado: Boolean
)

/** Fila de «Comidas registradas» en la copia (tabla `comidas`). */
@Serializable
data class CopiaComida(
    val id: String,
    val userId: String,
    val nombre: String,
    val kcal: Int,
    val proteinasG: Double,
    val carbohidratosG: Double,
    val grasasG: Double,
    val tipoIngesta: String,
    val fecha: Long,
    val sincronizado: Boolean
)

/** Fila de «Planes de comida» en la copia (tabla `plan_comida`). */
@Serializable
data class CopiaPlanComida(
    val id: String,
    val userId: String,
    val nombre: String,
    val fecha: Long,
    val origenImportacion: Boolean
)

/** Fila de «Tomas del plan» en la copia (tabla `toma`). */
@Serializable
data class CopiaToma(
    val id: String,
    val planComidaId: String,
    val tipoIngesta: String,
    val orden: Int,
    val horaSugerida: String? = null
)

/** Fila de «Ingredientes de las tomas» en la copia (tabla `ingrediente_toma`). */
@Serializable
data class CopiaIngredienteToma(
    val id: String,
    val tomaId: String,
    val alimentoId: String? = null,
    val nombre: String,
    val cantidadGramos: Double,
    val pesaje: String,
    val origenPlan: Boolean
)

/** Fila de «Ingestas reales» en la copia (tabla `ingesta_registrada`). */
@Serializable
data class CopiaIngestaRegistrada(
    val id: String,
    val userId: String,
    val nombre: String,
    val kcal: Double,
    val proteinasG: Double,
    val carbohidratosG: Double,
    val grasasG: Double,
    val tipoIngesta: String,
    val fecha: Long,
    val momentoDia: String,
    val origen: String,
    val sincronizado: Boolean
)

/** Fila de «Adherencia (cumple/libre/no cumple)» en la copia (tabla `registros_adherencia`). */
@Serializable
data class CopiaRegistroAdherencia(
    val id: String,
    val userId: String,
    val fechaDia: String,
    val tipoIngesta: String,
    val estado: String,
    val nota: String? = null,
    val sincronizado: Boolean = false
)

/** Fila de «Registros de agua» en la copia (tabla `registros_agua`). */
@Serializable
data class CopiaRegistroAgua(
    val id: String,
    val userId: String,
    val mililitros: Int,
    val fecha: Long,
    val sincronizado: Boolean = false
)

/** Fila de «Registros de peso» en la copia (tabla `registros_peso`). */
@Serializable
data class CopiaRegistroPeso(
    val id: String,
    val userId: String,
    val pesoKg: Double,
    val grasaCorporal: Double?,
    val fecha: Long,
    val sincronizado: Boolean
)

/** Fila de «Medidas corporales» en la copia (tabla `registros_medidas`). */
@Serializable
data class CopiaRegistroMedidas(
    val id: String,
    val userId: String,
    val fechaDia: String,
    val cinturaCm: Double?,
    val pechoCm: Double?,
    val brazoCm: Double?,
    val musloCm: Double?,
    val caderaCm: Double?,
    val sincronizado: Boolean = false
)

/** Fila de «Gimnasios» en la copia (tabla `gimnasio`). */
@Serializable
data class CopiaGimnasio(
    val id: String,
    val userId: String,
    val nombre: String,
    val direccion: String? = null
)

/** Fila de «Máquinas y material» en la copia (tabla `maquina`). */
@Serializable
data class CopiaMaquina(
    val id: String,
    val gimnasioId: String,
    val nombre: String,
    val grupoMuscular: String,
    val tipoEquipamiento: String,
    val disponible: Boolean,
    val marca: String? = null,
    val modelo: String? = null,
    val ejerciciosPosibles: String = "",
    val sinonimos: String = ""
)

/** Fila de «Mapeos aprendidos ejercicio-máquina» en la copia (tabla `mapeos_aprendidos`). */
@Serializable
data class CopiaMapeoAprendido(
    val nombreNormalizado: String,
    val maquinaId: String,
    val fecha: Long
)

/** Fila de «Listas de la compra» en la copia (tabla `lista_compra`). */
@Serializable
data class CopiaListaCompra(
    val id: String,
    val userId: String,
    val semanaInicio: Long
)

/** Fila de «Artículos de la lista de la compra» en la copia (tabla `item_lista_compra`). */
@Serializable
data class CopiaItemListaCompra(
    val id: String,
    val listaId: String,
    val nombreAlimento: String,
    val cantidadGramos: Double,
    val unidadComercial: String? = null,
    val cantidadPaquetes: Int,
    val supermercado: String? = null,
    val tipoIngestaOrigen: String,
    val comprado: Boolean
)

/** Fila de «Análisis de técnica por vídeo» en la copia (tabla `analisis_tecnica`). */
@Serializable
data class CopiaAnalisisTecnica(
    val id: String,
    val userId: String,
    val ejercicioNombre: String,
    val patron: String,
    val fechaHoraEpochMs: Long,
    val totalRepeticiones: Int,
    val totalAvisos: Int,
    val fotogramasAnalizados: Int,
    val versionReglas: Int,
    val notaGeneral: String,
    val detalleCodificado: String,
    val sincronizado: Boolean = false
)

/** Fila de «Tests de tiempo» en la copia (tabla `resultados_test_tiempo`). */
@Serializable
data class CopiaResultadoTestTiempo(
    val id: String,
    val userId: String,
    val tipo: String,
    val nombrePersonalizado: String? = null,
    val segundos: Double,
    val fechaDia: String,
    val creadoEpochMs: Long,
    val pesoKg: Double? = null,
    val notas: String? = null,
    val sincronizado: Boolean = false
)

/** Fila de «Fotos de evolución (solo metadatos)» en la copia (tabla `fotos_evolucion`). */
@Serializable
data class CopiaFotoEvolucion(
    val id: String,
    val userId: String,
    val fechaDia: String,
    val vista: String,
    val nombreArchivo: String,
    val sincronizado: Boolean = false
)

/**
 * @brief Conteo de registros de un tipo dentro de una copia, para el resumen
 * que se enseña antes de restaurar.
 * @property etiqueta Nombre en lenguaje llano del tipo de dato.
 * @property cantidad Registros de ese tipo en la copia.
 */
data class ConteoCopiaSeguridad(
    val etiqueta: String,
    val cantidad: Int
)

/**
 * @brief Resumen de una copia ya validada, para pedir confirmación con los
 * datos delante antes de reemplazar nada.
 * @property fechaExportacionEpochMs Cuándo se creó la copia.
 * @property versionFormato Versión del formato de la copia.
 * @property versionBaseDatos Versión de Room de origen.
 * @property conteos Registros por tipo de dato, en orden de lectura.
 * @property totalRegistros Suma de todos los registros.
 * @property fotosSoloMetadatos Fotos de evolución de las que solo van los
 * metadatos, sin la imagen (ver la decisión al principio del archivo).
 */
data class ResumenCopiaSeguridad(
    val fechaExportacionEpochMs: Long,
    val versionFormato: Int,
    val versionBaseDatos: Int,
    val conteos: List<ConteoCopiaSeguridad>,
    val totalRegistros: Int,
    val fotosSoloMetadatos: Int
)

/**
 * @brief Resultado de borrar todos los datos locales de GYM.
 * @property registrosBorrados Filas borradas de todas las tablas.
 * @property fotosBorradas Archivos de foto de evolución borrados del
 * almacenamiento interno (la imagen, no solo el registro).
 */
data class ResultadoBorradoDatosLocales(
    val registrosBorrados: Int,
    val fotosBorradas: Int
)
