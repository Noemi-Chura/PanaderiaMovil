# Panadería Barrios – App móvil de administración (parte 4)

App Android (Kotlin + Jetpack Compose) pensada para el **administrador dentro de la panadería** (celular o tablet fija en el local).
Equivale al panel `/admin` de la versión de escritorio.

## Pantallas
1. **Inicio**: contadores (pedidos, en proceso, clientes, productos, stock bajo), pedidos recientes y productos con stock bajo.
2. **Pedidos**: lista con filtro por estado, detalle, **cambio de estado** y eliminación.
3. **Nuevo pedido**: elegir o crear cliente, recojo/delivery (con dirección), boleta/factura, fecha y productos con cantidades (respeta la compra mínima).
4. **Productos**: stock y precio, editar y activar/desactivar disponibilidad.
5. **Clientes**: búsqueda y alta de clientes.
Solo ingresan usuarios con rol ADMIN.

## Cómo generar el APK
1. Abre esta carpeta en **Android Studio** (*File ▸ Open*) y espera el *Gradle Sync*.
2. **Build ▸ Generate App Bundles or APKs ▸ Generate APKs**.
3. El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Modo demo vs. API real
En `app/src/main/java/com/panaderia/movil/data/Repository.kt`, objeto `Config`:
- `USE_MOCK = true`  → funciona sin servidor con datos de prueba (cualquier correo y contraseña).
- `USE_MOCK = false` → usa la API de la parte 5 (ver `API_CONTRATO.md`). Ajusta `BASE_URL`:
  - emulador: `http://10.0.2.2:8080`
  - dispositivo real: `http://IP-DE-LA-PC:8080` (misma red Wi‑Fi, servidor encendido).
Después vuelve a generar el APK.

## Estructura
- `data/Models.kt` modelos · `data/Repository.kt` cliente HTTP (API) y datos demo
- `ui/AppViewModel.kt` estado y reglas · `ui/Screens.kt` y `ui/Common.kt` pantallas · `MainActivity.kt` navegación inferior
