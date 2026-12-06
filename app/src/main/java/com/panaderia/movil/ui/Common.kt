@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.panaderia.movil.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.panaderia.movil.data.*

fun soles(v: Double) = "S/ %.2f".format(v)

@Composable
fun EstadoChip(estado: String) {
    val fondo = when (estado) {
        "ENTREGADO" -> Color(0xFFD7F0DC)
        "CANCELADO" -> Color(0xFFF6D5D2)
        "PENDIENTE_PAGO" -> Color(0xFFFFE9B8)
        else -> Color(0xFFF3DFC8)
    }
    Surface(color = fondo, shape = RoundedCornerShape(50)) {
        Text(Estados.nombre(estado), Modifier.padding(horizontal = 10.dp, vertical = 3.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Campo(valor: String, alCambiar: (String) -> Unit, etiqueta: String, teclado: KeyboardType = KeyboardType.Text, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = valor, onValueChange = alCambiar, label = { Text(etiqueta) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = teclado), modifier = modifier
    )
}

@Composable
fun Vacio(texto: String, cargando: Boolean = false) {
    Box(Modifier.fillMaxSize(), Alignment.Center) {
        if (cargando) CircularProgressIndicator() else Text(texto)
    }
}

@Composable
fun Foto(foto: String?, modifier: Modifier) {
    val url = Config.urlFoto(foto)
    if (url == null) {
        Box(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFF3DFC8)), Alignment.Center) { Text("🍞", fontSize = 22.sp) }
    } else {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.clip(RoundedCornerShape(10.dp)))
    }
}

@Composable
fun PedidoCard(p: PedidoResumen, alTocar: () -> Unit) {
    Card(
        onClick = alTocar, shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pedido #${p.id}", fontWeight = FontWeight.Bold)
                EstadoChip(p.estado)
            }
            Text(p.cliente, Modifier.padding(top = 2.dp))
            Text("Entrega: ${p.fechaEntrega} · ${p.tipoEntrega.replace('_', ' ')}", fontSize = 12.sp)
            Text(soles(p.total), Modifier.padding(top = 4.dp), fontWeight = FontWeight.Bold, color = Cafe)
        }
    }
}

@Composable
fun NuevoClienteDialog(vm: AppViewModel, alCerrar: () -> Unit, alCrear: (Cliente) -> Unit = {}) {
    var nombres by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Nuevo cliente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(nombres, { nombres = it }, "Nombres")
                Campo(apellidos, { apellidos = it }, "Apellidos")
                Campo(email, { email = it }, "Correo", KeyboardType.Email)
                Campo(telefono, { telefono = it }, "Teléfono", KeyboardType.Phone)
            }
        },
        confirmButton = {
            Button(onClick = { vm.crearCliente(nombres, apellidos, email, telefono) { c -> alCrear(c); alCerrar() } }, enabled = !vm.cargando) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } }
    )
}
