# Contrato de la API REST (parte 4 ↔ parte 5)

La app móvil es la **app de administración de la panadería** (uso en el local por el administrador).
Consume estos endpoints, que la parte 5 debe implementar como un adaptador de entrada más
(`@RestController` bajo `/api/**`), reutilizando la misma lógica y validaciones que ya tienen
`AdminController`, `ProductoAdminController` y `PedidoClienteController`, sin tocar el dominio.

Formato: JSON UTF-8. Autenticación: cabecera `Authorization: Bearer <token>` (token devuelto por `/api/login`).
Los errores deben responder con el código HTTP adecuado y `{"mensaje": "texto para mostrar"}`.
Todo `/api/admin/**` exige rol **ADMIN** (sin sesión/cookie y sin CSRF para `/api/**`).

## POST /api/login   (público)
```json
{ "email": "admin@panaderia.com", "password": "secreto" }
```
Respuesta 200: `{ "token": "eyJ...", "nombre": "Administrador", "email": "admin@panaderia.com", "rol": "ADMIN" }`  
La app rechaza el ingreso si `rol` no es `ADMIN`. Error: 401 `{"mensaje":"Correo o contraseña incorrectos"}`

## GET /api/admin/dashboard   (equivale a /admin)
```json
{ "totalClientes": 12, "totalProductos": 25, "totalPedidos": 80, "pedidosEnProceso": 9, "stockBajo": 3,
  "pedidosRecientes": [ { "id": 101, "cliente": "Ana Torres", "estado": "PAGADO",
      "fechaEntrega": "2026-12-05", "tipoEntrega": "RECOJO_TIENDA", "total": 12.30 } ],
  "productosStockBajo": [ { "nombre": "Pan ciabatta", "stock": 0, "stockMinimo": 5, "categoria": "Panes" } ] }
```

## GET /api/admin/pedidos?estado=PAGADO&fecha=2026-12-05   (equivale a /admin/pedidos; filtros opcionales)
Lista (máx. 50, más nuevos primero) con el mismo formato de `pedidosRecientes`.

## GET /api/admin/pedidos/{id}   (equivale a /admin/detallePedido/{id})
```json
{ "id": 101, "cliente": "Ana Torres", "email": "ana@correo.com", "telefono": "952111222",
  "fechaRegistro": "2026-12-03T10:15:00", "fechaEntrega": "2026-12-05", "tipoEntrega": "DOMICILIO",
  "estado": "PAGADO", "subtotal": 10.42, "costoEnvio": 0.0, "total": 12.30,
  "direccion": "Av. Bolognesi 123 – Tacna",
  "items": [ { "productoId": 1, "nombre": "Pan francés", "cantidad": 10, "precioUnitario": 0.50, "subtotal": 5.00 } ] }
```

## PUT /api/admin/pedidos/{id}/estado   (equivale a /admin/cambiarEstadoPedido)
`{ "estado": "EN_PREPARACION" }` → 200.  
Estados válidos (los del schema): `PENDIENTE_PAGO, PAGADO, EN_PREPARACION, LISTO_PARA_RECOJO, EN_CAMINO, ENTREGADO, CANCELADO`.

## DELETE /api/admin/pedidos/{id}   (equivale a /admin/eliminarPedido/{id})
→ 204/200.

## POST /api/admin/pedidos   (equivale a /admin/registrarPedido)
```json
{ "clienteId": 1, "tipoComprobante": "BOLETA", "tipoEntrega": "DOMICILIO", "idDireccion": 3,
  "fechaEntrega": "2026-12-05", "items": [ { "productoId": 1, "cantidad": 10 } ] }
```
`idDireccion` solo si `tipoEntrega = DOMICILIO` (debe pertenecer al cliente). `tipoEntrega`: `RECOJO_TIENDA | DOMICILIO`.  
Validar: compra mínima, producto existente/disponible, precios tomados de la BD. Respuesta 201: `{ "id": 104, "estado": "PENDIENTE_PAGO", "total": 12.30 }`

## GET /api/admin/productos   (equivale a /admin/productos; incluye no disponibles)
```json
[ { "id": 1, "nombre": "Pan francés", "categoria": "Panes", "precio": 0.50, "stock": 120,
    "disponible": true, "foto": "pan_frances.jpg", "compraMinima": 10 } ]
```
`stock` = columna `stock_minimo` (la que usa hoy la web como stock). `foto` es el nombre del archivo; la app arma `http://servidor/images/productos/<foto>`.

## PUT /api/admin/productos/{id}   (edición rápida desde el celular/tablet)
`{ "precio": 0.60, "stock": 100, "disponible": true }` → 200.

## GET /api/admin/clientes   (equivale a /admin/clientes)
`[ { "id": 1, "nombre": "Ana", "apellidos": "Torres", "email": "ana@correo.com", "telefono": "952111222" } ]`

## POST /api/admin/clientes   (equivale a /admin/clientes POST)
`{ "nombres": "Ana", "apellidos": "Torres", "email": "ana@correo.com", "telefono": "952111222" }`  
Respuesta 201: el cliente creado, con el mismo formato de arriba (`id`, `nombre`, `apellidos`, `email`, `telefono`).  
Error 400 si el correo ya existe.

## GET /api/admin/clientes/{id}/direcciones   (equivale a /admin/apiDirecciones/{id})
`[ { "id": 3, "texto": "Av. Bolognesi 123 – Tacna" } ]` (`texto` = calle + número + distrito).

## Notas para la parte 5
- Contraseñas: la web ya usa BCrypt; el login de la API debe reutilizar el mismo `PasswordEncoder`.
- Si cambian rutas o nombres de campos, avísenme a la parte 4 para ajustar `Repository.kt`.
