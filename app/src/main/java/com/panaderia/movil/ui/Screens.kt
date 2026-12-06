@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.panaderia.movil.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.panaderia.movil.data.*
import java.time.LocalDate

// ---------------------------------------------------------------- Login
@Composable
fun LoginScreen(vm: AppViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🥖", fontSize = 64.sp)
        Text("Panadería Barrios", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = CafeOscuro)
        Text("Panel de administración", Modifier.padding(bottom = 24.dp))
        Campo(email, { email = it }, "Correo electrónico", KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it }, label = { Text("Contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = { vm.login(email, password) }, enabled = !vm.cargando, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            if (vm.cargando) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp) else Text("Ingresar")
        }
        if (Config.USE_MOCK) Text("Modo demo: cualquier correo y contraseña", Modifier.padding(top = 16.dp), fontSize = 12.sp)
    }
}

// ---------------------------------------------------------------- Inicio (dashboard)
@Composable
fun InicioScreen(vm: AppViewModel, irAPedidos: () -> Unit) {
    val d = vm.dashboard
    if (d == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            if (vm.cargando) CircularProgressIndicator() else Button(onClick = { vm.cargarTodo() }) { Text("Cargar datos") }
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Pedidos", d.totalPedidos, Modifier.weight(1f))
                Stat("En proceso", d.pedidosEnProceso, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Clientes", d.totalClientes, Modifier.weight(1f))
                Stat("Productos", d.totalProductos, Modifier.weight(1f))
                Stat("Stock bajo", d.stockBajo, Modifier.weight(1f), alerta = d.stockBajo > 0)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pedidos recientes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                TextButton(onClick = { vm.cargarTodo() }) { Text("Actualizar") }
            }
        }
        items(d.recientes.take(5), key = { "r${it.id}" }) { p -> PedidoCard(p) { vm.abrirDetalle(p.id); irAPedidos() } }
        if (d.productosStockBajo.isNotEmpty()) {
            item { Text("Stock bajo (producción)", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 6.dp)) }
            items(d.productosStockBajo, key = { "s${it.nombre}" }) { s ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1E0))) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${s.nombre} (${s.categoria})")
                        Text("Stock: ${s.stock}", fontWeight = FontWeight.Bold, color = Color(0xFFC0392B))
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(titulo: String, valor: Int, modifier: Modifier, alerta: Boolean = false) {
    Card(modifier, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(12.dp)) {
            Text("$valor", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = if (alerta) Color(0xFFC0392B) else Cafe)
            Text(titulo, fontSize = 12.sp)
        }
    }
}

// ---------------------------------------------------------------- Pedidos
@Composable
fun PedidosScreen(vm: AppViewModel) {
    val det = vm.detalle
    if (det != null) { DetallePedidoScreen(vm, det); return }
    Column(Modifier.fillMaxSize()) {
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selected = vm.filtroEstado == null, onClick = { vm.filtrar(null) }, label = { Text("Todos") }) }
            items(Estados.todos) { e -> FilterChip(selected = vm.filtroEstado == e, onClick = { vm.filtrar(e) }, label = { Text(Estados.nombre(e)) }) }
        }
        if (vm.pedidos.isEmpty()) Vacio("No hay pedidos con este filtro", vm.cargando)
        else LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(vm.pedidos, key = { it.id }) { p -> PedidoCard(p) { vm.abrirDetalle(p.id) } }
        }
    }
}

@Composable
private fun DetallePedidoScreen(vm: AppViewModel, d: PedidoDetalle) {
    var confirmarBorrado by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { TextButton(onClick = { vm.cerrarDetalle() }) { Text("← Volver a pedidos") } }
        item {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pedido #${d.id}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        EstadoChip(d.estado)
                    }
                    Text(d.cliente, fontWeight = FontWeight.SemiBold)
                    if (d.email.isNotBlank()) Text(d.email, fontSize = 12.sp)
                    if (d.telefono.isNotBlank()) Text("Tel: ${d.telefono}", fontSize = 12.sp)
                    Text("Registrado: ${d.fechaRegistro.take(10)}", fontSize = 12.sp)
                    Text("Entrega: ${d.fechaEntrega} · ${d.tipoEntrega.replace('_', ' ')}", fontSize = 12.sp)
                    if (!d.direccion.isNullOrBlank()) Text("Dirección: ${d.direccion}", fontSize = 12.sp)
                }
            }
        }
        item { Text("Productos", fontWeight = FontWeight.Bold) }
        items(d.items, key = { it.productoId }) { it ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${it.cantidad} × ${it.nombre}", Modifier.weight(1f))
                Text(soles(it.subtotal))
            }
        }
        item {
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(soles(d.total), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Cafe)
            }
        }
        item { Text("Cambiar estado", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Estados.todos) { e ->
                    FilterChip(selected = d.estado == e, onClick = { if (d.estado != e) vm.cambiarEstado(e) }, enabled = !vm.cargando, label = { Text(Estados.nombre(e)) })
                }
            }
        }
        item {
            OutlinedButton(onClick = { confirmarBorrado = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Eliminar pedido", color = Color(0xFFC0392B))
            }
        }
    }
    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Eliminar pedido #${d.id}?") },
            text = { Text("Esta acción no se puede deshacer.") },
            confirmButton = { TextButton(onClick = { confirmarBorrado = false; vm.eliminarPedido() }) { Text("Eliminar", color = Color(0xFFC0392B)) } },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } }
        )
    }
}

// ---------------------------------------------------------------- Nuevo pedido (en el local)
@Composable
fun NuevoPedidoScreen(vm: AppViewModel, irAPedidos: () -> Unit) {
    var elegirCliente by remember { mutableStateOf(false) }
    val dias = remember { (0L..3L).map { LocalDate.now().plusDays(it) } }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("1. Cliente", fontWeight = FontWeight.Bold) }
            item {
                OutlinedButton(onClick = { elegirCliente = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(vm.clienteSel?.let { "${it.completo} · ${it.email}" } ?: "Seleccionar cliente")
                }
            }
            item { Text("2. Entrega y comprobante", fontWeight = FontWeight.Bold) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = vm.tipoEntrega == "RECOJO_TIENDA", onClick = { vm.tipoEntrega = "RECOJO_TIENDA" }, label = { Text("Recojo en tienda") })
                    FilterChip(selected = vm.tipoEntrega == "DOMICILIO", onClick = { vm.tipoEntrega = "DOMICILIO" }, label = { Text("Delivery") })
                }
            }
            if (vm.tipoEntrega == "DOMICILIO") {
                item {
                    if (vm.clienteSel == null) Text("Elige un cliente para ver sus direcciones", fontSize = 12.sp)
                    else if (vm.direcciones.isEmpty()) Text("Este cliente no tiene direcciones registradas", fontSize = 12.sp)
                    else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        vm.direcciones.forEach { dir ->
                            FilterChip(selected = vm.direccionSel == dir.id, onClick = { vm.direccionSel = dir.id }, label = { Text(dir.texto) })
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = vm.comprobante == "BOLETA", onClick = { vm.comprobante = "BOLETA" }, label = { Text("Boleta") })
                    FilterChip(selected = vm.comprobante == "FACTURA", onClick = { vm.comprobante = "FACTURA" }, label = { Text("Factura") })
                }
            }
            item { Text("Fecha de entrega", fontSize = 12.sp) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    dias.forEach { f ->
                        FilterChip(selected = vm.fechaEntrega == f, onClick = { vm.fechaEntrega = f },
                            label = { Text(if (f == LocalDate.now()) "Hoy" else "${f.dayOfMonth}/${f.monthValue}") })
                    }
                }
            }
            item { Text("3. Productos", fontWeight = FontWeight.Bold) }
            items(vm.productos.filter { it.disponible }, key = { it.id }) { p ->
                val cant = vm.cantidades[p.id] ?: 0
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Foto(p.foto, Modifier.size(48.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(p.nombre, fontWeight = FontWeight.SemiBold)
                            Text(soles(p.precio) + if (p.compraMinima > 1) " · mín. ${p.compraMinima}" else "", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { vm.cambiarCantidad(p, -1) }, enabled = cant > 0, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(36.dp)) { Text("−") }
                        Text("$cant", Modifier.padding(horizontal = 10.dp), fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { vm.cambiarCantidad(p, 1) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(36.dp)) { Text("+") }
                    }
                }
            }
        }
        Surface(shadowElevation = 8.dp) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(soles(vm.totalNuevo), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Cafe)
                }
                Button(onClick = { vm.registrarPedido(irAPedidos) }, enabled = !vm.cargando, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(50.dp)) {
                    if (vm.cargando) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp) else Text("Registrar pedido")
                }
            }
        }
    }
    if (elegirCliente) SeleccionClienteDialog(vm) { elegirCliente = false }
}

@Composable
private fun SeleccionClienteDialog(vm: AppViewModel, alCerrar: () -> Unit) {
    var busqueda by remember { mutableStateOf("") }
    var nuevo by remember { mutableStateOf(false) }
    val lista = vm.clientes.filter { busqueda.isBlank() || it.completo.contains(busqueda, true) || it.email.contains(busqueda, true) }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Seleccionar cliente") },
        text = {
            Column {
                Campo(busqueda, { busqueda = it }, "Buscar por nombre o correo")
                LazyColumn(Modifier.heightIn(max = 280.dp).padding(top = 8.dp)) {
                    items(lista, key = { it.id }) { c ->
                        TextButton(onClick = { vm.seleccionarCliente(c); alCerrar() }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth()) { Text(c.completo, fontWeight = FontWeight.SemiBold); Text(c.email, fontSize = 12.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { nuevo = true }) { Text("+ Nuevo cliente") } },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } }
    )
    if (nuevo) NuevoClienteDialog(vm, alCerrar = { nuevo = false }, alCrear = { c -> vm.seleccionarCliente(c); alCerrar() })
}

// ---------------------------------------------------------------- Productos
@Composable
fun ProductosScreen(vm: AppViewModel) {
    var editando by remember { mutableStateOf<Producto?>(null) }
    if (vm.productos.isEmpty()) { Vacio("No hay productos", vm.cargando); return }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(vm.productos, key = { it.id }) { p ->
            Card(onClick = { editando = p }, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Foto(p.foto, Modifier.size(56.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(p.nombre, fontWeight = FontWeight.Bold)
                        Text("${p.categoria ?: "-"} · ${soles(p.precio)}", fontSize = 12.sp)
                        Text("Stock: ${p.stock}", fontSize = 12.sp, color = if (p.stock <= 5) Color(0xFFC0392B) else Texto)
                    }
                    Switch(checked = p.disponible, onCheckedChange = { vm.actualizarProducto(p, p.precio, p.stock, it) })
                }
            }
        }
    }
    editando?.let { p ->
        var precio by remember(p.id) { mutableStateOf(p.precio.toString()) }
        var stock by remember(p.id) { mutableStateOf(p.stock.toString()) }
        AlertDialog(
            onDismissRequest = { editando = null },
            title = { Text(p.nombre) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(precio, { precio = it }, "Precio (S/)", KeyboardType.Decimal)
                    Campo(stock, { stock = it }, "Stock", KeyboardType.Number)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val pr = precio.replace(',', '.').toDoubleOrNull()
                    val st = stock.toIntOrNull()
                    if (pr == null || pr < 0 || st == null || st < 0) vm.mensaje = "Revisa el precio y el stock"
                    else { vm.actualizarProducto(p, pr, st, p.disponible); editando = null }
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { editando = null }) { Text("Cancelar") } }
        )
    }
}

// ---------------------------------------------------------------- Clientes
@Composable
fun ClientesScreen(vm: AppViewModel) {
    var busqueda by remember { mutableStateOf("") }
    var nuevo by remember { mutableStateOf(false) }
    val lista = vm.clientes.filter { busqueda.isBlank() || it.completo.contains(busqueda, true) || it.email.contains(busqueda, true) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Campo(busqueda, { busqueda = it }, "Buscar cliente", modifier = Modifier.weight(1f))
            Button(onClick = { nuevo = true }) { Text("+ Nuevo") }
        }
        if (lista.isEmpty()) Vacio("No hay clientes", vm.cargando)
        else LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lista, key = { it.id }) { c ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(c.completo, fontWeight = FontWeight.Bold)
                        Text(c.email, fontSize = 12.sp)
                        if (c.telefono.isNotBlank()) Text("Tel: ${c.telefono}", fontSize = 12.sp)
                    }
                }
            }
        }
    }
    if (nuevo) NuevoClienteDialog(vm, alCerrar = { nuevo = false })
}
