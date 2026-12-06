package com.panaderia.movil.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

object Config {
    /** true = datos de prueba sin servidor (para probar la app y sacar capturas). false = usa la API real. */
    const val USE_MOCK = true

    /** 10.0.2.2 = el PC visto desde el emulador. En una tablet/celular real: http://IP-DEL-PC:8080 */
    const val BASE_URL = "http://10.0.2.2:8080"

    fun urlFoto(foto: String?): String? = when {
        foto.isNullOrBlank() -> null
        foto.startsWith("http") -> foto
        foto.startsWith("/") -> BASE_URL + foto
        else -> "$BASE_URL/images/productos/$foto"
    }
}

interface PanaderiaRepository {
    suspend fun login(email: String, password: String): Sesion
    suspend fun dashboard(token: String): Dashboard
    suspend fun pedidos(token: String, estado: String?, fecha: String?): List<PedidoResumen>
    suspend fun detallePedido(token: String, id: Long): PedidoDetalle
    suspend fun cambiarEstado(token: String, id: Long, estado: String)
    suspend fun eliminarPedido(token: String, id: Long)
    suspend fun crearPedido(
        token: String, clienteId: Long, tipoComprobante: String, tipoEntrega: String,
        idDireccion: Long?, fechaEntrega: String, items: List<LineaPedido>
    ): Long
    suspend fun productos(token: String): List<Producto>
    suspend fun actualizarProducto(token: String, id: Long, precio: Double, stock: Int, disponible: Boolean)
    suspend fun clientes(token: String): List<Cliente>
    suspend fun crearCliente(token: String, nombres: String, apellidos: String, email: String, telefono: String): Cliente
    suspend fun direcciones(token: String, clienteId: Long): List<Direccion>
}

private fun JSONObject.str(k: String, d: String = ""): String = if (isNull(k)) d else optString(k, d)
private fun <T> JSONArray.mapObj(f: (JSONObject) -> T): List<T> = (0 until length()).map { f(getJSONObject(it)) }

private fun JSONObject.toResumen() = PedidoResumen(
    getLong("id"), str("cliente", "-"), str("estado", "-"), str("fechaEntrega", "-"), str("tipoEntrega", "-"), optDouble("total", 0.0)
)

private fun JSONObject.toProducto() = Producto(
    getLong("id"), getString("nombre"), if (isNull("categoria")) null else optString("categoria"),
    getDouble("precio"), optInt("stock", 0), optBoolean("disponible", true),
    if (isNull("foto")) null else optString("foto"), optInt("compraMinima", 1)
)

private fun JSONObject.toCliente() = Cliente(getLong("id"), str("nombre"), str("apellidos"), str("email"), str("telefono"))

/** Implementación real: consume la API REST de la parte 5 (ver API_CONTRATO.md). */
class ApiRepository : PanaderiaRepository {

    private suspend fun request(method: String, path: String, body: JSONObject? = null, token: String? = null): String =
        withContext(Dispatchers.IO) {
            val conn = URL(Config.BASE_URL + path).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("Accept", "application/json")
                if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                if (code !in 200..299) {
                    val msg = try { JSONObject(text).optString("mensaje", "") } catch (e: Exception) { "" }
                    throw ApiException(
                        when {
                            msg.isNotBlank() -> msg
                            code == 401 -> "Correo o contraseña incorrectos"
                            code == 403 -> "No tienes permiso para esta acción"
                            else -> "Error del servidor ($code)"
                        }
                    )
                }
                text
            } catch (e: ApiException) {
                throw e
            } catch (e: Exception) {
                throw ApiException("No se pudo conectar con el servidor")
            } finally {
                conn.disconnect()
            }
        }

    override suspend fun login(email: String, password: String): Sesion {
        val json = JSONObject(request("POST", "/api/login", JSONObject().put("email", email).put("password", password)))
        return Sesion(json.getString("token"), json.str("nombre", email), json.str("email", email), json.str("rol", "CLIENTE"))
    }

    override suspend fun dashboard(token: String): Dashboard {
        val j = JSONObject(request("GET", "/api/admin/dashboard", token = token))
        return Dashboard(
            j.optInt("totalClientes"), j.optInt("totalProductos"), j.optInt("totalPedidos"),
            j.optInt("pedidosEnProceso"), j.optInt("stockBajo"),
            (j.optJSONArray("pedidosRecientes") ?: JSONArray()).mapObj { it.toResumen() },
            (j.optJSONArray("productosStockBajo") ?: JSONArray()).mapObj {
                StockBajo(it.str("nombre"), it.optInt("stock"), it.optInt("stockMinimo"), it.str("categoria", "-"))
            }
        )
    }

    override suspend fun pedidos(token: String, estado: String?, fecha: String?): List<PedidoResumen> {
        val q = buildList {
            if (!estado.isNullOrBlank()) add("estado=" + URLEncoder.encode(estado, "UTF-8"))
            if (!fecha.isNullOrBlank()) add("fecha=" + URLEncoder.encode(fecha, "UTF-8"))
        }.joinToString("&")
        return JSONArray(request("GET", "/api/admin/pedidos" + if (q.isEmpty()) "" else "?$q", token = token)).mapObj { it.toResumen() }
    }

    override suspend fun detallePedido(token: String, id: Long): PedidoDetalle {
        val j = JSONObject(request("GET", "/api/admin/pedidos/$id", token = token))
        return PedidoDetalle(
            j.getLong("id"), j.str("cliente", "-"), j.str("email"), j.str("telefono"), j.str("fechaRegistro", "-"),
            j.str("fechaEntrega", "-"), j.str("tipoEntrega", "-"), j.str("estado", "-"),
            j.optDouble("subtotal", 0.0), j.optDouble("costoEnvio", 0.0), j.optDouble("total", 0.0),
            if (j.isNull("direccion")) null else j.optString("direccion"),
            (j.optJSONArray("items") ?: JSONArray()).mapObj {
                ItemPedido(it.getLong("productoId"), it.str("nombre"), it.optInt("cantidad"), it.optDouble("precioUnitario"), it.optDouble("subtotal"))
            }
        )
    }

    override suspend fun cambiarEstado(token: String, id: Long, estado: String) {
        request("PUT", "/api/admin/pedidos/$id/estado", JSONObject().put("estado", estado), token)
    }

    override suspend fun eliminarPedido(token: String, id: Long) {
        request("DELETE", "/api/admin/pedidos/$id", token = token)
    }

    override suspend fun crearPedido(
        token: String, clienteId: Long, tipoComprobante: String, tipoEntrega: String,
        idDireccion: Long?, fechaEntrega: String, items: List<LineaPedido>
    ): Long {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("productoId", it.productoId).put("cantidad", it.cantidad)) }
        val body = JSONObject()
            .put("clienteId", clienteId).put("tipoComprobante", tipoComprobante)
            .put("tipoEntrega", tipoEntrega).put("fechaEntrega", fechaEntrega).put("items", arr)
        if (idDireccion != null) body.put("idDireccion", idDireccion)
        return JSONObject(request("POST", "/api/admin/pedidos", body, token)).getLong("id")
    }

    override suspend fun productos(token: String): List<Producto> =
        JSONArray(request("GET", "/api/admin/productos", token = token)).mapObj { it.toProducto() }

    override suspend fun actualizarProducto(token: String, id: Long, precio: Double, stock: Int, disponible: Boolean) {
        request("PUT", "/api/admin/productos/$id", JSONObject().put("precio", precio).put("stock", stock).put("disponible", disponible), token)
    }

    override suspend fun clientes(token: String): List<Cliente> =
        JSONArray(request("GET", "/api/admin/clientes", token = token)).mapObj { it.toCliente() }

    override suspend fun crearCliente(token: String, nombres: String, apellidos: String, email: String, telefono: String): Cliente {
        val body = JSONObject().put("nombres", nombres).put("apellidos", apellidos).put("email", email).put("telefono", telefono)
        return JSONObject(request("POST", "/api/admin/clientes", body, token)).toCliente()
    }

    override suspend fun direcciones(token: String, clienteId: Long): List<Direccion> =
        JSONArray(request("GET", "/api/admin/clientes/$clienteId/direcciones", token = token)).mapObj { Direccion(it.getLong("id"), it.str("texto")) }
}

/** Datos de prueba (nombres y precios inventados) para usar la app sin servidor. */
class MockRepository : PanaderiaRepository {
    private val productos = mutableListOf(
        Producto(1, "Pan francés", "Panes", 0.50, 120, true, null, 10),
        Producto(2, "Marraqueta", "Panes", 0.60, 90, true, null, 10),
        Producto(3, "Pan ciabatta", "Panes", 1.50, 0, true, null, 1),
        Producto(4, "Croissant de mantequilla", "Pastelería", 3.50, 25, true, null, 1),
        Producto(5, "Empanada de pollo", "Salados", 4.00, 3, true, null, 1),
        Producto(6, "Torta tres leches", "Tortas", 7.50, 8, true, null, 1),
        Producto(7, "Café americano", "Bebidas", 4.50, 50, false, null, 1)
    )
    private val clientes = mutableListOf(
        Cliente(1, "Ana", "Torres", "ana@correo.com", "952111222"),
        Cliente(2, "Luis", "Ramos", "luis@correo.com", "952333444"),
        Cliente(3, "Café", "El Sol SAC", "contacto@elsol.pe", "052123456")
    )
    private val direcciones = mapOf(
        1L to listOf(Direccion(1, "Av. Bolognesi 123 – Tacna"), Direccion(2, "Calle Zela 45 – Tacna")),
        2L to listOf(Direccion(3, "Av. Cusco 800 – Tacna")),
        3L to listOf(Direccion(4, "Av. Industrial 20 – Tacna"))
    )
    private val pedidos = mutableListOf<PedidoDetalle>()
    private var siguienteId = 104L

    init {
        val hoy = LocalDate.now()
        fun p(id: Long, c: Cliente, estado: String, entrega: String, items: List<LineaPedido>, tipo: String) {
            val its = items.map { l -> val pr = productos.first { it.id == l.productoId }; ItemPedido(pr.id, pr.nombre, l.cantidad, pr.precio, pr.precio * l.cantidad) }
            val total = its.sumOf { it.subtotal }
            pedidos.add(PedidoDetalle(id, c.completo, c.email, c.telefono, hoy.toString(), entrega, tipo, estado,
                total / 1.18, 0.0, total, if (tipo == "DOMICILIO") direcciones[c.id]?.first()?.texto else null, its))
        }
        p(103, clientes[2], "EN_PREPARACION", hoy.plusDays(1).toString(), listOf(LineaPedido(1, 50), LineaPedido(4, 6)), "DOMICILIO")
        p(102, clientes[1], "PAGADO", hoy.plusDays(1).toString(), listOf(LineaPedido(6, 1)), "RECOJO_TIENDA")
        p(101, clientes[0], "PENDIENTE_PAGO", hoy.plusDays(2).toString(), listOf(LineaPedido(2, 20), LineaPedido(5, 4)), "RECOJO_TIENDA")
        p(100, clientes[0], "ENTREGADO", hoy.toString(), listOf(LineaPedido(4, 2)), "RECOJO_TIENDA")
    }

    private fun PedidoDetalle.resumen() = PedidoResumen(id, cliente, estado, fechaEntrega, tipoEntrega, total)

    override suspend fun login(email: String, password: String): Sesion {
        delay(400)
        if (email.isBlank() || password.isBlank()) throw ApiException("Correo o contraseña incorrectos")
        return Sesion("token-demo", "Administrador", email, "ADMIN")
    }

    override suspend fun dashboard(token: String): Dashboard {
        delay(300)
        val bajos = productos.filter { it.stock <= 5 }
        return Dashboard(
            clientes.size, productos.size, pedidos.size,
            pedidos.count { it.estado in listOf("PENDIENTE_PAGO", "PAGADO", "EN_PREPARACION", "EN_CAMINO") },
            bajos.size, pedidos.map { it.resumen() },
            bajos.map { StockBajo(it.nombre, it.stock, 5, it.categoria ?: "-") }
        )
    }

    override suspend fun pedidos(token: String, estado: String?, fecha: String?): List<PedidoResumen> {
        delay(250)
        return pedidos.filter { (estado.isNullOrBlank() || it.estado == estado) && (fecha.isNullOrBlank() || it.fechaEntrega == fecha) }.map { it.resumen() }
    }

    override suspend fun detallePedido(token: String, id: Long): PedidoDetalle {
        delay(150)
        return pedidos.firstOrNull { it.id == id } ?: throw ApiException("Pedido no encontrado")
    }

    override suspend fun cambiarEstado(token: String, id: Long, estado: String) {
        delay(200)
        val i = pedidos.indexOfFirst { it.id == id }
        if (i < 0) throw ApiException("No se encontró el pedido")
        pedidos[i] = pedidos[i].copy(estado = estado)
    }

    override suspend fun eliminarPedido(token: String, id: Long) {
        delay(200)
        pedidos.removeAll { it.id == id }
    }

    override suspend fun crearPedido(
        token: String, clienteId: Long, tipoComprobante: String, tipoEntrega: String,
        idDireccion: Long?, fechaEntrega: String, items: List<LineaPedido>
    ): Long {
        delay(400)
        val c = clientes.first { it.id == clienteId }
        val its = items.map { l ->
            val pr = productos.first { it.id == l.productoId }
            if (l.cantidad < pr.compraMinima) throw ApiException("La compra mínima de ${pr.nombre} es ${pr.compraMinima} unidades")
            ItemPedido(pr.id, pr.nombre, l.cantidad, pr.precio, pr.precio * l.cantidad)
        }
        val total = its.sumOf { it.subtotal }
        val dir = direcciones[clienteId]?.firstOrNull { it.id == idDireccion }?.texto
        val id = siguienteId++
        pedidos.add(0, PedidoDetalle(id, c.completo, c.email, c.telefono, LocalDate.now().toString(), fechaEntrega,
            tipoEntrega, "PENDIENTE_PAGO", total / 1.18, 0.0, total, dir, its))
        return id
    }

    override suspend fun productos(token: String): List<Producto> { delay(250); return productos.toList() }

    override suspend fun actualizarProducto(token: String, id: Long, precio: Double, stock: Int, disponible: Boolean) {
        delay(200)
        val i = productos.indexOfFirst { it.id == id }
        if (i >= 0) productos[i] = productos[i].copy(precio = precio, stock = stock, disponible = disponible)
    }

    override suspend fun clientes(token: String): List<Cliente> { delay(250); return clientes.toList() }

    override suspend fun crearCliente(token: String, nombres: String, apellidos: String, email: String, telefono: String): Cliente {
        delay(300)
        if (clientes.any { it.email.equals(email, true) }) throw ApiException("Ya existe un cliente con ese correo")
        val c = Cliente((clientes.maxOfOrNull { it.id } ?: 0) + 1, nombres, apellidos, email, telefono)
        clientes.add(c)
        return c
    }

    override suspend fun direcciones(token: String, clienteId: Long): List<Direccion> { delay(150); return direcciones[clienteId] ?: emptyList() }
}
