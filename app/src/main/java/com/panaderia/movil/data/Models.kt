package com.panaderia.movil.data

data class Sesion(val token: String, val nombre: String, val email: String, val rol: String)

data class Producto(
    val id: Long,
    val nombre: String,
    val categoria: String?,
    val precio: Double,
    val stock: Int,
    val disponible: Boolean,
    val foto: String?,
    val compraMinima: Int
)

data class Cliente(val id: Long, val nombre: String, val apellidos: String, val email: String, val telefono: String) {
    val completo: String get() = "$nombre $apellidos".trim()
}

data class Direccion(val id: Long, val texto: String)

data class PedidoResumen(
    val id: Long,
    val cliente: String,
    val estado: String,
    val fechaEntrega: String,
    val tipoEntrega: String,
    val total: Double
)

data class ItemPedido(val productoId: Long, val nombre: String, val cantidad: Int, val precioUnitario: Double, val subtotal: Double)

data class PedidoDetalle(
    val id: Long,
    val cliente: String,
    val email: String,
    val telefono: String,
    val fechaRegistro: String,
    val fechaEntrega: String,
    val tipoEntrega: String,
    val estado: String,
    val subtotal: Double,
    val costoEnvio: Double,
    val total: Double,
    val direccion: String?,
    val items: List<ItemPedido>
)

data class StockBajo(val nombre: String, val stock: Int, val stockMinimo: Int, val categoria: String)

data class Dashboard(
    val totalClientes: Int,
    val totalProductos: Int,
    val totalPedidos: Int,
    val pedidosEnProceso: Int,
    val stockBajo: Int,
    val recientes: List<PedidoResumen>,
    val productosStockBajo: List<StockBajo>
)

data class LineaPedido(val productoId: Long, val cantidad: Int)

object Estados {
    val todos = listOf("PENDIENTE_PAGO", "PAGADO", "EN_PREPARACION", "LISTO_PARA_RECOJO", "EN_CAMINO", "ENTREGADO", "CANCELADO")
    fun nombre(e: String) = when (e) {
        "PENDIENTE_PAGO" -> "Pendiente de pago"
        "PAGADO" -> "Pagado"
        "EN_PREPARACION" -> "En producción"
        "LISTO_PARA_RECOJO" -> "Listo para recojo"
        "EN_CAMINO" -> "En camino"
        "ENTREGADO" -> "Entregado"
        "CANCELADO" -> "Cancelado"
        else -> e
    }
}

class ApiException(message: String) : Exception(message)
