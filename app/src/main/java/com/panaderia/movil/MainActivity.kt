package com.panaderia.movil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.panaderia.movil.ui.*

private enum class Tab(val titulo: String, val corto: String, val icono: ImageVector) {
    INICIO("Inicio", "Inicio", Icons.Filled.Home),
    PEDIDOS("Pedidos", "Pedidos", Icons.Filled.DateRange),
    NUEVO("Nuevo pedido", "Nuevo", Icons.Filled.Add),
    PRODUCTOS("Productos", "Productos", Icons.Filled.ShoppingCart),
    CLIENTES("Clientes", "Clientes", Icons.Filled.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PanaderiaTheme { App() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun App(vm: AppViewModel = viewModel()) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.mensaje) {
        vm.mensaje?.let { snackbar.showSnackbar(it); vm.mensaje = null }
    }

    if (vm.sesion == null) {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
            Box(Modifier.padding(pad)) { LoginScreen(vm) }
        }
        return
    }

    var tab by remember { mutableStateOf(Tab.INICIO) }
    BackHandler(enabled = vm.detalle != null) { vm.cerrarDetalle() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(tab.titulo) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                actions = { TextButton(onClick = { vm.logout() }) { Text("Salir", color = Color.White) } }
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.values().forEach { t ->
                    NavigationBarItem(selected = tab == t, onClick = { tab = t }, icon = { Icon(t.icono, null) }, label = { Text(t.corto) })
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                Tab.INICIO -> InicioScreen(vm, irAPedidos = { tab = Tab.PEDIDOS })
                Tab.PEDIDOS -> PedidosScreen(vm)
                Tab.NUEVO -> NuevoPedidoScreen(vm, irAPedidos = { tab = Tab.PEDIDOS })
                Tab.PRODUCTOS -> ProductosScreen(vm)
                Tab.CLIENTES -> ClientesScreen(vm)
            }
        }
    }
}
