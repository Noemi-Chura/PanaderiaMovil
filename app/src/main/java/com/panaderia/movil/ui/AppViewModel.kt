package com.panaderia.movil.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panaderia.movil.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel : ViewModel() {
    private val repo: PanaderiaRepository = if (Config.USE_MOCK) MockRepository() else ApiRepository()

    var sesion by mutableStateOf<Sesion?>(null); private set
    var cargando by mutableStateOf(false); private set
    var mensaje by mutableStateOf<String?>(null)

    var dashboard by mutableStateOf<Dashboard?>(null); private set
    var pedidos by mutableStateOf<List<PedidoResumen>>(emptyList()); private set
    var filtroEstado by mutableStateOf<String?>(null); private set
    var detalle by mutableStateOf<PedidoDetalle?>(null); private set
    var productos by mutableStateOf<List<Producto>>(emptyList()); private set
    var clientes by mutableStateOf<List<Cliente>>(emptyList()); private set

    // ---- Borrador de "Nuevo pedido"
    var clienteSel by mutableStateOf<Cliente?>(null); private set
    val cantidades = mutableStateMapOf<Long, Int>()
    var tipoEntrega by mutableStateOf("RECOJO_TIENDA")
    var comprobante by mutableStateOf("BOLETA")
    var fechaEntrega by mutableStateOf(LocalDate.now().plusDays(1))
    var direcciones by mutableStateOf<List<Direccion>>(emptyList()); private set
    var direccionSel by mutableStateOf<Long?>(null)

    val totalNuevo: Double
        get() = productos.sumOf { p -> p.precio * (cantidades[p.id] ?: 0) }

    private val token: String get() = sesion?.token ?: ""

    private fun lanzar(bloque: suspend () -> Unit) = viewModelScope.launch {
        cargando = true
        try { bloque() }
        catch (e: ApiException) { mensaje = e.message }
        catch (e: Exception) { mensaje = "Ocurrió un error inesperado" }
        finally { cargando = false }
    }

    // ---------------------------------------------------------------- Sesión
    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) { mensaje = "Completa tu correo y contraseña"; return }
        lanzar {
            val s = repo.login(email.trim(), password)
            if (s.rol != "ADMIN") throw ApiException("Esta aplicación es solo para administradores")
            sesion = s
            cargarTodoInterno()
        }
    }

    fun logout() {
        sesion = null; dashboard = null; pedidos = emptyList(); detalle = null
        productos = emptyList(); clientes = emptyList(); limpiarBorrador()
    }

    private suspend fun cargarTodoInterno() {
        dashboard = repo.dashboard(token)
        pedidos = repo.pedidos(token, filtroEstado, null)
        productos = repo.productos(token)
        clientes = repo.clientes(token)
    }

    fun cargarTodo() { lanzar { cargarTodoInterno() } }

    // ---------------------------------------------------------------- Pedidos
    fun filtrar(estado: String?) {
        filtroEstado = estado
        lanzar { pedidos = repo.pedidos(token, estado, null) }
    }

    fun abrirDetalle(id: Long) { lanzar { detalle = repo.detallePedido(token, id) } }
    fun cerrarDetalle() { detalle = null }

    fun cambiarEstado(estado: String) {
        val d = detalle ?: return
        lanzar {
            repo.cambiarEstado(token, d.id, estado)
            detalle = repo.detallePedido(token, d.id)
            cargarTodoInterno()
            mensaje = "Estado actualizado"
        }
    }

    fun eliminarPedido() {
        val d = detalle ?: return
        lanzar {
            repo.eliminarPedido(token, d.id)
            detalle = null
            cargarTodoInterno()
            mensaje = "Pedido #${d.id} eliminado"
        }
    }

    // ---------------------------------------------------------------- Nuevo pedido
    fun seleccionarCliente(c: Cliente) {
        clienteSel = c
        direccionSel = null
        direcciones = emptyList()
        lanzar { direcciones = repo.direcciones(token, c.id) }
    }

    fun cambiarCantidad(p: Producto, delta: Int) {
        val actual = cantidades[p.id] ?: 0
        val nueva = if (actual == 0 && delta > 0) maxOf(p.compraMinima, 1) else actual + delta
        // Misma regla de la web: no se puede pedir menos de la compra mínima.
        if (nueva < p.compraMinima || nueva <= 0) cantidades.remove(p.id) else cantidades[p.id] = nueva
    }

    private fun limpiarBorrador() {
        clienteSel = null; cantidades.clear(); direcciones = emptyList(); direccionSel = null
        tipoEntrega = "RECOJO_TIENDA"; comprobante = "BOLETA"; fechaEntrega = LocalDate.now().plusDays(1)
    }

    fun registrarPedido(alTerminar: () -> Unit) {
        val c = clienteSel
        if (c == null) { mensaje = "Selecciona un cliente"; return }
        if (cantidades.isEmpty()) { mensaje = "Agrega al menos un producto"; return }
        if (tipoEntrega == "DOMICILIO" && direccionSel == null) { mensaje = "Selecciona la dirección de entrega"; return }
        lanzar {
            val id = repo.crearPedido(
                token, c.id, comprobante, tipoEntrega,
                if (tipoEntrega == "DOMICILIO") direccionSel else null,
                fechaEntrega.toString(),
                cantidades.map { LineaPedido(it.key, it.value) }
            )
            limpiarBorrador()
            cargarTodoInterno()
            mensaje = "Pedido #$id registrado"
            alTerminar()
        }
    }

    // ---------------------------------------------------------------- Productos y clientes
    fun actualizarProducto(p: Producto, precio: Double, stock: Int, disponible: Boolean) {
        lanzar {
            repo.actualizarProducto(token, p.id, precio, stock, disponible)
            productos = repo.productos(token)
            dashboard = repo.dashboard(token)
            mensaje = "${p.nombre} actualizado"
        }
    }

    fun crearCliente(nombres: String, apellidos: String, email: String, telefono: String, alTerminar: (Cliente) -> Unit) {
        if (nombres.isBlank() || apellidos.isBlank() || email.isBlank()) { mensaje = "Nombres, apellidos y correo son obligatorios"; return }
        lanzar {
            val c = repo.crearCliente(token, nombres.trim(), apellidos.trim(), email.trim(), telefono.trim())
            clientes = repo.clientes(token)
            mensaje = "Cliente ${c.completo} creado"
            alTerminar(c)
        }
    }
}
