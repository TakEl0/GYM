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
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EstadoHealthConnect
import com.gym.app.domain.model.ResumenSalud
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
    val cargando: Boolean = false
) {
    /** True si el usuario ya concedió algún permiso de salud. */
    val conectado: Boolean get() = permisosConcedidos.isNotEmpty()
}

/**
 * @brief ViewModel de salud.
 * @param cliente Cliente de Health Connect.
 */
class SaludViewModel(
    private val cliente: ClienteHealthConnect
) : ViewModel() {

    /** Constructor desde el contenedor de dependencias. */
    constructor(contenedor: ContenedorDependencias) : this(contenedor.clienteHealthConnect)

    private val _estado = MutableStateFlow(EstadoSalud(totalPermisos = cliente.permisos.size))
    val estado: StateFlow<EstadoSalud> = _estado.asStateFlow()

    /** Permisos a pedir en la hoja del sistema. */
    val permisosAPedir: Set<String> get() = cliente.permisos

    init {
        refrescar()
    }

    /**
     * @brief Refresca estado, permisos y resumen desde Health Connect.
     */
    fun refrescar() {
        _estado.update { it.copy(cargando = true) }
        viewModelScope.launch {
            val estadoHc = cliente.estado()
            val concedidos = cliente.permisosConcedidos()
            val resumen = if (concedidos.isEmpty()) ResumenSalud() else cliente.leerResumen()
            _estado.update {
                it.copy(
                    estadoHealthConnect = estadoHc,
                    permisosConcedidos = concedidos,
                    resumen = resumen,
                    cargando = false
                )
            }
        }
    }
}
