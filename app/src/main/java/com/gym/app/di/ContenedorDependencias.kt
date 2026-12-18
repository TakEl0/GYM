/**
 * @file ContenedorDependencias.kt
 * @brief Contenedor manual de dependencias (manual DI) para la aplicación GYM.
 * Centraliza la creación de repositorios y casos de uso, resolviendo la
 * implementación concreta (Supabase real o Fake de desarrollo) según si las
 * credenciales de Supabase están configuradas.
 */
package com.gym.app.di

import android.content.Context
import com.gym.app.data.remote.ClienteSupabase
import com.gym.app.data.salud.ClienteHealthConnect
import com.gym.app.data.salud.ClienteHuaweiSalud
import com.gym.app.data.repository.RepositorioAdherenciaRoom
import com.gym.app.data.repository.RepositorioAguaRoom
import com.gym.app.data.repository.RepositorioAnalisisTecnicaRoom
import com.gym.app.data.repository.RepositorioFotosEvolucionRoom
import com.gym.app.data.repository.RepositorioTestsTiempoRoom
import com.gym.app.data.repository.RepositorioMedidasRoom
import com.gym.app.data.tecnica.DetectorPoseFotoMediaPipe
import com.gym.app.data.tecnica.DetectorPuntosMediaPipe
import com.gym.app.data.repository.RepositorioAutenticacionFake
import com.gym.app.data.repository.RepositorioCopiaSeguridadRoom
import com.gym.app.data.repository.RepositorioAutenticacionSupabase
import com.gym.app.data.repository.RepositorioComidaSupabase
import com.gym.app.data.repository.RepositorioEjercicioRoom
import com.gym.app.data.repository.RepositorioEntrenamientoSupabase
import com.gym.app.data.repository.RepositorioGimnasioRoom
import com.gym.app.data.repository.RepositorioIngestaRoom
import com.gym.app.data.repository.RepositorioListaCompraRoom
import com.gym.app.data.repository.RepositorioMapeoAprendidoRoom
import com.gym.app.data.repository.RepositorioPerfilRoom
import com.gym.app.data.repository.RepositorioBorradorSesionLocal
import com.gym.app.data.repository.RepositorioPreferenciasLocal
import com.gym.app.data.repository.RepositorioPesoSupabase
import com.gym.app.data.repository.RepositorioPlanComidaRoom
import com.gym.app.data.repository.RepositorioRutinaRoom
import com.gym.app.data.repository.RepositorioSerieRealizadaRoom
import com.gym.app.data.repository.RepositorioSesionEntrenamientoRoom
import com.gym.app.domain.repository.RegistroExternoEntrenador
import com.gym.app.domain.repository.RegistroExternoNoDisponible
import com.gym.app.domain.repository.RepositorioAdherencia
import com.gym.app.domain.repository.RepositorioAgua
import com.gym.app.domain.repository.DetectorPuntosCorporales
import com.gym.app.domain.repository.RepositorioAnalisisTecnica
import com.gym.app.domain.repository.RepositorioFotosEvolucion
import com.gym.app.domain.repository.RepositorioTestsTiempo
import com.gym.app.domain.repository.RepositorioMedidas
import com.gym.app.domain.repository.RepositorioAutenticacion
import com.gym.app.domain.repository.RepositorioComida
import com.gym.app.domain.repository.RepositorioCopiaSeguridad
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioEntrenamiento
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.domain.repository.RepositorioIngesta
import com.gym.app.domain.repository.RepositorioListaCompra
import com.gym.app.domain.repository.RepositorioMapeoAprendido
import com.gym.app.domain.repository.RepositorioPerfil
import com.gym.app.domain.repository.RepositorioBorradorSesion
import com.gym.app.domain.repository.RepositorioPreferencias
import com.gym.app.domain.repository.RepositorioPeso
import com.gym.app.domain.repository.RepositorioPlanComida
import com.gym.app.domain.repository.RepositorioRutina
import com.gym.app.domain.repository.RepositorioSerieRealizada
import com.gym.app.domain.repository.RepositorioSesionEntrenamiento
import com.gym.app.domain.usecase.autenticacion.CerrarSesionCasoUso
import com.gym.app.domain.usecase.autenticacion.IniciarSesionCasoUso
import com.gym.app.domain.usecase.autenticacion.ObservarEstadoSesionCasoUso
import com.gym.app.domain.usecase.autenticacion.ObtenerSesionActualCasoUso
import com.gym.app.domain.usecase.autenticacion.RegistrarUsuarioCasoUso
import com.gym.app.domain.usecase.autenticacion.SincronizarPerfilCasoUso
import com.gym.app.domain.usecase.compra.GenerarListaCompraSemanalCasoUso
import com.gym.app.domain.usecase.compra.MarcarItemCompradoCasoUso
import com.gym.app.domain.usecase.entrenamiento.CalcularCargaSugeridaCasoUso
import com.gym.app.domain.usecase.entrenamiento.CalcularResumenSesionCasoUso
import com.gym.app.domain.usecase.entrenamiento.CalcularUnRMCasoUso
import com.gym.app.domain.usecase.entrenamiento.ConstruirRutinaCasoUso
import com.gym.app.domain.usecase.entrenamiento.DuplicarRutinaCasoUso
import com.gym.app.domain.usecase.entrenamiento.EditarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.EliminarRutinaCasoUso
import com.gym.app.domain.usecase.entrenamiento.EliminarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.DescartarBorradorSesionCasoUso
import com.gym.app.domain.usecase.entrenamiento.FinalizarSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.GuardarRutinaCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObservarEntrenamientosCalendarioCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObservarEntrenamientosCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObservarSesionesEntrenamientoCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObtenerRutinaPorIdCasoUso
import com.gym.app.domain.usecase.entrenamiento.PrepararSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.RegistrarProgresoEntrenamientoCasoUso
import com.gym.app.domain.usecase.entrenamiento.RegistrarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.RegistrarSesionEntrenamientoCasoUso
import com.gym.app.domain.usecase.entrenamiento.SincronizarNutricionEntrenamientoCasoUso
import com.gym.app.domain.usecase.gimnasio.AlternativasMaquinaCasoUso
import com.gym.app.domain.usecase.gimnasio.SugerirSustitucionesCasoUso
import com.gym.app.domain.usecase.gimnasio.AprenderMapeoManualCasoUso
import com.gym.app.domain.usecase.gimnasio.GuardarGimnasioCasoUso
import com.gym.app.domain.usecase.gimnasio.MotorMapeoEjercicioAMaquina
import com.gym.app.domain.usecase.gimnasio.RegistrarMaquinaCasoUso
import com.gym.app.domain.usecase.gimnasio.ResolverEjercicioAMaquinaCasoUso
import com.gym.app.domain.usecase.importacion.ImportarDocumentosNaturvitiaCasoUso
import com.gym.app.domain.usecase.importacion.ImportarRutinaNaturvitiaCasoUso
import com.gym.app.domain.usecase.nutricion.CalcularObjetivosNutricionalesCasoUso
import com.gym.app.domain.usecase.nutricion.CalcularResumenNutricionalAvanzadoCasoUso
import com.gym.app.domain.usecase.nutricion.CalcularResumenNutricionalCasoUso
import com.gym.app.domain.usecase.nutricion.GenerarPlanComidasCasoUso
import com.gym.app.domain.usecase.nutricion.ObservarComidasDelDiaCasoUso
import com.gym.app.domain.usecase.nutricion.RebalancearComidasPendientesCasoUso
import com.gym.app.domain.usecase.nutricion.RegistrarComidaCasoUso
import com.gym.app.domain.usecase.nutricion.RegistrarIngestaCasoUso
import com.gym.app.domain.usecase.perfil.ActualizarObjetivosPerfilCasoUso
import com.gym.app.domain.usecase.perfil.GuardarPerfilCasoUso
import com.gym.app.domain.usecase.perfil.ObtenerPerfilCasoUso
import com.gym.app.domain.usecase.perfil.SincronizarPerfilConBackendCasoUso
import com.gym.app.domain.usecase.peso.ObservarPesosCasoUso
import com.gym.app.domain.usecase.peso.ObtenerUltimoPesoCasoUso
import com.gym.app.domain.usecase.peso.RegistrarPesoCasoUso

/**
 * @class ContenedorDependencias
 * @brief Construye y expone todas las dependencias de la aplicación mediante
 * inyección manual, siguiendo los principios de Clean Architecture.
 *
 * Los datos viven siempre en local (Room): la app funciona sin cuenta y sin
 * conexión. Supabase, cuando está configurado, solo añade autenticación y
 * sincronización; sin configurar, la sesión es local y nada se pierde al
 * cerrar la app. Antes, sin Supabase se usaban repositorios Fake en memoria
 * y todos los datos desaparecían al cerrar.
 *
 * @param context Contexto de aplicación usado por los repositorios reales.
 */
class ContenedorDependencias(private val context: Context) {

    // ---------------------------------------------------------------------
    // Repositorios
    // ---------------------------------------------------------------------

    /**
     * Repositorio de autenticación (privado: la capa de presentación solo
     * consume los casos de uso de autenticación expuestos más abajo).
     */
    private val repositorioAutenticacion: RepositorioAutenticacion by lazy {
        if (ClienteSupabase.estaConfigurado) {
            RepositorioAutenticacionSupabase(context)
        } else {
            RepositorioAutenticacionFake()
        }
    }

    /**
     * Repositorio de peso corporal. Se expone públicamente para que los
     * ViewModels de presentación puedan inyectarlo mediante constructor
     * secundario cuando se dispone del contenedor.
     */
    val repositorioPeso: RepositorioPeso by lazy {
        RepositorioPesoSupabase(context)
    }

    /**
     * Cliente de Health Connect: lectura de sueño/pasos/pulsaciones/peso/
     * entrenamientos y escritura de las sesiones de GYM. Si Health Connect
     * no está disponible en el móvil, degrada con explicación en la interfaz.
     */
    val clienteHealthConnect: ClienteHealthConnect by lazy {
        ClienteHealthConnect(context)
    }

    /**
     * Conector Huawei Health Service Kit: lectura del reloj Huawei vía OAuth
     * HUAWEI ID. Sin credenciales en local.properties declara que falta la
     * aprobación de Huawei y no finge funcionar.
     */
    val clienteHuaweiSalud: ClienteHuaweiSalud by lazy {
        ClienteHuaweiSalud(context)
    }

    /**
     * Repositorio de entrenamientos. Se expone públicamente para que los
     * ViewModels de presentación puedan inyectarlo mediante constructor
     * secundario (p. ej. DashboardViewModel) cuando se dispone del contenedor.
     */
    val repositorioEntrenamiento: RepositorioEntrenamiento by lazy {
        RepositorioEntrenamientoSupabase(context)
    }

    private val repositorioComida: RepositorioComida by lazy {
        RepositorioComidaSupabase(context)
    }

    /** Repositorio del perfil y objetivos nutricionales del usuario. */
    val repositorioPerfil: RepositorioPerfil by lazy {
        RepositorioPerfilRoom(context)
    }

    /** Repositorio de planes de comidas diarios. */
    val repositorioPlanComida: RepositorioPlanComida by lazy {
        RepositorioPlanComidaRoom(context)
    }

    /** Repositorio de ingestas reales consumidas. */
    val repositorioIngesta: RepositorioIngesta by lazy {
        RepositorioIngestaRoom(context)
    }

    /** Repositorio de listas de la compra semanales. */
    val repositorioListaCompra: RepositorioListaCompra by lazy {
        RepositorioListaCompraRoom(context)
    }

    /** Repositorio del gimnasio y su maquinaria. */
    val repositorioGimnasio: RepositorioGimnasio by lazy {
        RepositorioGimnasioRoom(context)
    }

    /** Repositorio del catálogo de ejercicios. */
    val repositorioEjercicio: RepositorioEjercicio by lazy {
        RepositorioEjercicioRoom(context)
    }

    /** Repositorio de rutinas de entrenamiento. */
    val repositorioRutina: RepositorioRutina by lazy {
        RepositorioRutinaRoom(context)
    }

    /** Repositorio de sesiones de entrenamiento realizadas. */
    val repositorioSesionEntrenamiento: RepositorioSesionEntrenamiento by lazy {
        RepositorioSesionEntrenamientoRoom(context)
    }

    /** Repositorio de series realizadas durante los entrenamientos en vivo. */
    val repositorioSerieRealizada: RepositorioSerieRealizada by lazy {
        RepositorioSerieRealizadaRoom(context)
    }

    /**
     * Repositorio de mapeos aprendidos (correcciones manuales de ejercicios → máquinas).
     * El aprendizaje es un dato 100 % local que funciona sin conexión: se persiste siempre
     * en Room, ya que no existe contraparte remota ni Fake de desarrollo para este puerto.
     */
    val repositorioMapeoAprendido: RepositorioMapeoAprendido by lazy {
        RepositorioMapeoAprendidoRoom(context)
    }

    /** Repositorio de agua diaria (local). */
    val repositorioAgua: RepositorioAgua by lazy {
        RepositorioAguaRoom(context)
    }

    /** Repositorio de medidas corporales (local). */
    val repositorioMedidas: RepositorioMedidas by lazy {
        RepositorioMedidasRoom(context)
    }

    /** Repositorio de fotos de evolución (solo en el móvil, nunca se suben). */
    val repositorioFotosEvolucion: RepositorioFotosEvolucion by lazy {
        RepositorioFotosEvolucionRoom(context)
    }

    /** Repositorio de tests de tiempo (local, con cronómetro en la app). */
    val repositorioTestsTiempo: RepositorioTestsTiempo by lazy {
        RepositorioTestsTiempoRoom(context)
    }

    /** Repositorio de análisis de técnica por vídeo (local, sin el vídeo). */
    val repositorioAnalisisTecnica: RepositorioAnalisisTecnica by lazy {
        RepositorioAnalisisTecnicaRoom(context)
    }

    /** Detector de pose MediaPipe en el móvil (el vídeo no sale del dispositivo). */
    val detectorPuntosCorporales: DetectorPuntosCorporales by lazy {
        DetectorPuntosMediaPipe(context)
    }

    /** Detector de pose en fotos de evolución (la foto no sale del móvil). */
    val detectorPoseFoto: DetectorPoseFotoMediaPipe by lazy {
        DetectorPoseFotoMediaPipe(context)
    }

    /** Preferencias locales del dispositivo: tema y onboarding. */
    val repositorioPreferencias: RepositorioPreferencias by lazy {
        RepositorioPreferenciasLocal(context)
    }

    /**
     * Borrador local del entreno en vivo sin finalizar: permite retomarlo
     * si la app se cierra a mitad de sesión, sin cuenta ni servidor.
     */
    val repositorioBorradorSesion: RepositorioBorradorSesion by lazy {
        RepositorioBorradorSesionLocal(context)
    }

    /** Descarte del entreno sin terminar: borra sus series y el borrador. */
    val descartarBorradorSesionCasoUso: DescartarBorradorSesionCasoUso by lazy {
        DescartarBorradorSesionCasoUso(
            repositorioBorradorSesion,
            repositorioSerieRealizada
        )
    }

    /** Repositorio de adherencia nutricional por comida (local). */
    val repositorioAdherencia: RepositorioAdherencia by lazy {
        RepositorioAdherenciaRoom(context)
    }

    /**
     * Copia de seguridad local completa: exportar e importar todos los
     * datos de Room en un archivo JSON del usuario, sin cuenta ni
     * servidor. La sincronización con Supabase sigue siendo Fase 3.
     */
    val repositorioCopiaSeguridad: RepositorioCopiaSeguridad by lazy {
        RepositorioCopiaSeguridadRoom(context)
    }

    /**
     * Registro externo del entrenador (Muse vía Supabase, Fase 3).
     * Hoy no disponible y así se declara; la Fase 3 enchufa aquí la
     * implementación real con permisos por usuario.
     */
    val registroExternoEntrenador: RegistroExternoEntrenador by lazy {
        RegistroExternoNoDisponible()
    }

    // ---------------------------------------------------------------------
    // Casos de uso de autenticación
    // ---------------------------------------------------------------------

    val iniciarSesionCasoUso: IniciarSesionCasoUso by lazy {
        IniciarSesionCasoUso(repositorioAutenticacion)
    }

    val registrarUsuarioCasoUso: RegistrarUsuarioCasoUso by lazy {
        RegistrarUsuarioCasoUso(repositorioAutenticacion)
    }

    val cerrarSesionCasoUso: CerrarSesionCasoUso by lazy {
        CerrarSesionCasoUso(repositorioAutenticacion)
    }

    val observarEstadoSesionCasoUso: ObservarEstadoSesionCasoUso by lazy {
        ObservarEstadoSesionCasoUso(repositorioAutenticacion)
    }

    val obtenerSesionActualCasoUso: ObtenerSesionActualCasoUso by lazy {
        ObtenerSesionActualCasoUso(repositorioAutenticacion)
    }

    val sincronizarPerfilCasoUso: SincronizarPerfilCasoUso by lazy {
        SincronizarPerfilCasoUso(repositorioAutenticacion)
    }

    // ---------------------------------------------------------------------
    // Casos de uso de perfil
    // ---------------------------------------------------------------------

    val obtenerPerfilCasoUso: ObtenerPerfilCasoUso by lazy {
        ObtenerPerfilCasoUso(repositorioPerfil)
    }

    val actualizarObjetivosPerfilCasoUso: ActualizarObjetivosPerfilCasoUso by lazy {
        ActualizarObjetivosPerfilCasoUso(repositorioPerfil)
    }

    val guardarPerfilCasoUso: GuardarPerfilCasoUso by lazy {
        GuardarPerfilCasoUso(repositorioPerfil)
    }

    val sincronizarPerfilConBackendCasoUso: SincronizarPerfilConBackendCasoUso by lazy {
        SincronizarPerfilConBackendCasoUso(repositorioAutenticacion, repositorioPerfil)
    }

    // ---------------------------------------------------------------------
    // Casos de uso de peso
    // ---------------------------------------------------------------------

    val registrarPesoCasoUso: RegistrarPesoCasoUso by lazy {
        RegistrarPesoCasoUso(repositorioPeso)
    }

    val observarPesosCasoUso: ObservarPesosCasoUso by lazy {
        ObservarPesosCasoUso(repositorioPeso)
    }

    val obtenerUltimoPesoCasoUso: ObtenerUltimoPesoCasoUso by lazy {
        ObtenerUltimoPesoCasoUso(repositorioPeso)
    }

    // ---------------------------------------------------------------------
    // Casos de uso de entrenamiento
    // ---------------------------------------------------------------------

    val observarEntrenamientosCasoUso: ObservarEntrenamientosCasoUso by lazy {
        ObservarEntrenamientosCasoUso(repositorioEntrenamiento)
    }

    val observarEntrenamientosCalendarioCasoUso: ObservarEntrenamientosCalendarioCasoUso by lazy {
        ObservarEntrenamientosCalendarioCasoUso(repositorioEntrenamiento)
    }

    val registrarProgresoEntrenamientoCasoUso: RegistrarProgresoEntrenamientoCasoUso by lazy {
        RegistrarProgresoEntrenamientoCasoUso(repositorioEntrenamiento)
    }

    val registrarSesionEntrenamientoCasoUso: RegistrarSesionEntrenamientoCasoUso by lazy {
        RegistrarSesionEntrenamientoCasoUso(repositorioSesionEntrenamiento)
    }

    val observarSesionesEntrenamientoCasoUso: ObservarSesionesEntrenamientoCasoUso by lazy {
        ObservarSesionesEntrenamientoCasoUso(repositorioSesionEntrenamiento)
    }

    val alternativasMaquinaCasoUso: AlternativasMaquinaCasoUso by lazy {
        AlternativasMaquinaCasoUso(repositorioGimnasio)
    }

    /** Sustitución rápida en vivo: misma máquina de otra marca o ejercicio similar. */
    val sugerirSustitucionesCasoUso: SugerirSustitucionesCasoUso by lazy {
        SugerirSustitucionesCasoUso()
    }

    val construirRutinaCasoUso: ConstruirRutinaCasoUso by lazy {
        ConstruirRutinaCasoUso(alternativasMaquinaCasoUso)
    }

    val calcularUnRMCasoUso: CalcularUnRMCasoUso by lazy {
        CalcularUnRMCasoUso()
    }

    /** Crea o edita una rutina a mano, con validación previa. */
    val guardarRutinaCasoUso: GuardarRutinaCasoUso by lazy {
        GuardarRutinaCasoUso(repositorioRutina)
    }

    /** Elimina una rutina y sus bloques del almacenamiento local. */
    val eliminarRutinaCasoUso: EliminarRutinaCasoUso by lazy {
        EliminarRutinaCasoUso(repositorioRutina)
    }

    /** Duplica una rutina como copia independiente editable. */
    val duplicarRutinaCasoUso: DuplicarRutinaCasoUso by lazy {
        DuplicarRutinaCasoUso(repositorioRutina)
    }

    // ---------------------------------------------------------------------
    // Casos de uso de la sesión de entrenamiento en vivo
    // ---------------------------------------------------------------------

    /** Recupera la rutina por su identificador para iniciar la sesión en vivo. */
    val obtenerRutinaPorIdCasoUso: ObtenerRutinaPorIdCasoUso by lazy {
        ObtenerRutinaPorIdCasoUso(repositorioRutina)
    }

    /** Prepara los ejercicios de la sesión activa resolviendo cada bloque a su máquina real. */
    val prepararSesionActivaCasoUso: PrepararSesionActivaCasoUso by lazy {
        PrepararSesionActivaCasoUso(repositorioEjercicio, repositorioGimnasio, repositorioMapeoAprendido)
    }

    /** Registra una serie realizada en la sesión en vivo (numeración automática). */
    val registrarSerieCasoUso: RegistrarSerieCasoUso by lazy {
        RegistrarSerieCasoUso(repositorioSerieRealizada)
    }

    /** Actualiza los kg y las repeticiones de una serie registrada. */
    val editarSerieCasoUso: EditarSerieCasoUso by lazy {
        EditarSerieCasoUso(repositorioSerieRealizada)
    }

    /** Elimina una serie y renumera las restantes de la sesión. */
    val eliminarSerieCasoUso: EliminarSerieCasoUso by lazy {
        EliminarSerieCasoUso(repositorioSerieRealizada)
    }

    /** Finaliza la sesión activa persistiendo el resumen en el historial. */
    val finalizarSesionActivaCasoUso: FinalizarSesionActivaCasoUso by lazy {
        FinalizarSesionActivaCasoUso(repositorioSerieRealizada, repositorioSesionEntrenamiento)
    }

    /** Consulta la carga sugerida (último kg) para el diálogo de registro de serie. */
    val calcularCargaSugeridaCasoUso: CalcularCargaSugeridaCasoUso by lazy {
        CalcularCargaSugeridaCasoUso(repositorioSerieRealizada)
    }

    /** Calcula el resumen estadístico (volumen total y 1RM) de una sesión finalizada. */
    val calcularResumenSesionCasoUso: CalcularResumenSesionCasoUso by lazy {
        CalcularResumenSesionCasoUso(repositorioSerieRealizada, repositorioEjercicio)
    }

    val sincronizarNutricionEntrenamientoCasoUso: SincronizarNutricionEntrenamientoCasoUso by lazy {
        SincronizarNutricionEntrenamientoCasoUso()
    }

    // ---------------------------------------------------------------------
    // Casos de uso de gimnasio
    // ---------------------------------------------------------------------

    val guardarGimnasioCasoUso: GuardarGimnasioCasoUso by lazy {
        GuardarGimnasioCasoUso(repositorioGimnasio)
    }

    val registrarMaquinaCasoUso: RegistrarMaquinaCasoUso by lazy {
        RegistrarMaquinaCasoUso(repositorioGimnasio)
    }

    /** Motor local de mapeo de ejercicios del plan PDF a máquinas del gimnasio. */
    val motorMapeoEjercicioAMaquina: MotorMapeoEjercicioAMaquina by lazy {
        MotorMapeoEjercicioAMaquina
    }

    /** Resuelve un ejercicio contra una máquina usando aprendizaje + motor local. */
    val resolverEjercicioAMaquinaCasoUso: ResolverEjercicioAMaquinaCasoUso by lazy {
        ResolverEjercicioAMaquinaCasoUso(motorMapeoEjercicioAMaquina, repositorioMapeoAprendido)
    }

    /** Persiste una corrección manual del usuario como mapeo aprendido. */
    val aprenderMapeoManualCasoUso: AprenderMapeoManualCasoUso by lazy {
        AprenderMapeoManualCasoUso(repositorioMapeoAprendido)
    }

    // ---------------------------------------------------------------------
    // Casos de uso de nutrición
    // ---------------------------------------------------------------------

    val observarComidasDelDiaCasoUso: ObservarComidasDelDiaCasoUso by lazy {
        ObservarComidasDelDiaCasoUso(repositorioComida)
    }

    val registrarComidaCasoUso: RegistrarComidaCasoUso by lazy {
        RegistrarComidaCasoUso(repositorioComida)
    }

    val registrarIngestaCasoUso: RegistrarIngestaCasoUso by lazy {
        RegistrarIngestaCasoUso(repositorioIngesta)
    }

    val calcularResumenNutricionalCasoUso: CalcularResumenNutricionalCasoUso by lazy {
        CalcularResumenNutricionalCasoUso()
    }

    val calcularResumenNutricionalAvanzadoCasoUso: CalcularResumenNutricionalAvanzadoCasoUso by lazy {
        CalcularResumenNutricionalAvanzadoCasoUso()
    }

    val calcularObjetivosNutricionalesCasoUso: CalcularObjetivosNutricionalesCasoUso by lazy {
        CalcularObjetivosNutricionalesCasoUso()
    }

    val generarPlanComidasCasoUso: GenerarPlanComidasCasoUso by lazy {
        GenerarPlanComidasCasoUso()
    }

    val rebalancearComidasPendientesCasoUso: RebalancearComidasPendientesCasoUso by lazy {
        RebalancearComidasPendientesCasoUso()
    }

    val importarDocumentosNaturvitiaCasoUso: ImportarDocumentosNaturvitiaCasoUso by lazy {
        ImportarDocumentosNaturvitiaCasoUso(
            repositorioPeso = repositorioPeso,
            repositorioComida = repositorioComida,
            repositorioEntrenamiento = repositorioEntrenamiento
        )
    }

    /**
     * Convierte el plan de entrenamiento Naturvitia (texto del PDF) en rutinas diarias
     * persistentes, resolviendo cada ejercicio contra la maquinaria real del gimnasio
     * mediante el motor local de mapeo (aprendizaje + reglas del ADR 0004).
     */
    val importarRutinaNaturvitiaCasoUso: ImportarRutinaNaturvitiaCasoUso by lazy {
        ImportarRutinaNaturvitiaCasoUso(
            repositorioRutina = repositorioRutina,
            repositorioEjercicio = repositorioEjercicio,
            repositorioGimnasio = repositorioGimnasio,
            resolverEjercicioAMaquina = resolverEjercicioAMaquinaCasoUso
        )
    }

    // ---------------------------------------------------------------------
    // Casos de uso de lista de la compra
    // ---------------------------------------------------------------------

    val generarListaCompraSemanalCasoUso: GenerarListaCompraSemanalCasoUso by lazy {
        GenerarListaCompraSemanalCasoUso()
    }

    val marcarItemCompradoCasoUso: MarcarItemCompradoCasoUso by lazy {
        MarcarItemCompradoCasoUso(repositorioListaCompra)
    }
}