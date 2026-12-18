/**
 * @file SaludViewModel.kt
 * @brief ViewModel de la pantalla de salud (Health Connect).
 *
 * Expone el estado de Health Connect, los permisos concedidos y el resumen
 * leído. La petición de permisos la lanza la pantalla con el contrato del
 * sistema; aquí solo se refresca el estado después.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.data.salud.ClienteHealthConnect
import com.gym.app.data.salud.ClienteHuaweiSalud
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EstadoHealthConnect
import com.gym.app.domain.model.EstadoHuawei
import com.gym.app.domain.model.ResumenSalud
import com.gym.app.domain.usecase.salud.fusionarResumenesSalud
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @brief Estado de la pantalla de salud.
 * @property estadoHealthConnect Disponibilidad de Health Connect.
 * @property permisosConcedidos Permisos ya concedidos por el usuario.
 * @property totalPermisos Permisos que pide GYM en total.
 * @property resumen Resumen de salud leído (vacío sin permiso o sin datos).
 * @property cargando True mientras se lee.
 */
data class EstadoSalud(
    val estadoHealthConnect: EstadoHealthConnect = EstadoHealthConnect.NO_DISPONIBLE,
    val permisosConcedidos: Set<String> = emptySet(),
    val totalPermisos: Int = 0,
    val resumen: ResumenSalud = ResumenSalud(),
    val cargando: Boolean = false,
    val estadoHuawei: EstadoHuawei = EstadoHuawei.SIN_CREDENCIALES,
    /** Error de lectura visible (null si la última lectura fue bien). */
    val error: String? = null
) {
    /** True si hay alguna fuente de salud conectada (Health Connect o Huawei). */
    val conectado: Boolean
        get() = permisosConcedidos.isNotEmpty() || estadoHuawei == EstadoHuawei.CONECTADO
}

/**
 * @brief ViewModel de salud.
 * @param cliente Cliente de Health Connect.
 */
class SaludViewModel(
    private val cliente: ClienteHealthConnect,
    private val clienteHuawei: ClienteHuaweiSalud? = null
) : ViewModel() {

    /** Constructor desde el contenedor de dependencias. */
    constructor(contenedor: ContenedorDependencias) : this(
        contenedor.clienteHealthConnect,
        contenedor.clienteHuaweiSalud
    )

    private val _estado = MutableStateFlow(EstadoSalud(totalPermisos = cliente.permisos.size))
    val estado: StateFlow<EstadoSalud> = _estado.asStateFlow()

    /** Permisos a pedir en la hoja del sistema. */
    val permisosAPedir: Set<String> get() = cliente.permisos

    /** URL OAuth de HUAWEI ID para abrir en el navegador, o null sin credenciales. */
    fun urlConectarHuawei(): String? = clienteHuawei?.urlParaConectar()

    /** Desvincula la cuenta Huawei y refresca. */
    fun desconectarHuawei() {
        clienteHuawei?.desconectar()
        refrescar()
    }

    init {
        refrescar()
    }

    /**
     * @brief Refresca estado, permisos y resumen desde Health Connect.
     */
    fun refrescar() {
        if (_estado.value.cargando) return
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
            val estadoHc = cliente.estado()
            val concedidos = cliente.permisosConcedidos()
            val resumenHc = if (concedidos.isEmpty()) ResumenSalud() else cliente.leerResumen()
            val estadoHuawei = clienteHuawei?.estado() ?: EstadoHuawei.SIN_CREDENCIALES
            val resumenHuawei = if (estadoHuawei == EstadoHuawei.CONECTADO) {
                runCatching { clienteHuawei?.leerResumen() }.getOrNull() ?: ResumenSalud()
            } else {
                ResumenSalud()
            }
            _estado.update {
                it.copy(
                    estadoHealthConnect = estadoHc,
                    permisosConcedidos = concedidos,
                    resumen = fusionarResumenesSalud(resumenHc, resumenHuawei),
                    cargando = false,
                    estadoHuawei = estadoHuawei,
                    error = null
                )
            }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = "No se pudo leer tu salud. " +
                            "Pulsa Actualizar para reintentarlo."
                    )
                }
            }
        }
    }
}
