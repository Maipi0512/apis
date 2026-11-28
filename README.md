# Almacén de Costura — Backend

API REST de la tienda online de una mercería, hecha con **Spring Boot 4** (Java 25), Spring
Data JPA, Spring Security con **JWT** y PostgreSQL (Supabase). El frontend (React) está en el
repo `Joacozampi05/FrontEnd-Merceria`.

## Cómo levantarlo

1. Crear `ecom/ecom/src/main/resources/application-local.properties` copiando
   `application-local.properties.example` y completando el usuario y la contraseña de la
   base y la clave del JWT. Ese archivo no se sube a git.
2. Desde `ecom/ecom`:

```
./mvnw spring-boot:run
```

(en Windows: `mvnw.cmd spring-boot:run`). Queda corriendo en `http://localhost:4002`.

Al arrancar se crea un usuario administrador si todavía no existe ninguno
(`admin@ecom.com` / `admin1234` por defecto, se puede cambiar en `application-local.properties`).

## Estructura (`ecom/ecom/src/main/java/com/uade/ecom`)

- `controller/`: los endpoints (entra y sale lo HTTP).
- `service/`: la lógica de negocio (stock, validaciones, "este pedido es tuyo").
- `repository/`: acceso a la base con JPA.
- `model/`: las entidades (tablas): Usuario, Producto, VarianteProducto, Categoria, Carrito,
  ItemCarrito, Pedido, DetallePedido, Pago.
- `dto/`: lo que entra y sale en los JSON (nunca viaja la contraseña).
- `exception/`: excepciones propias con `@ResponseStatus`: el backend siempre contesta con
  un mensaje (`message`) y el código HTTP que corresponde.
- `config/`: seguridad (JWT, roles, CORS para `http://localhost:5173`).

## Endpoints

| Método y ruta | Quién | Qué hace |
|---|---|---|
| `POST /auth/registro`, `POST /auth/login` | todos | crea un CLIENTE / ingresa; devuelven el token |
| `GET /usuarios/me`, `PUT /usuarios/me` | logueado | ver y editar los datos propios |
| `GET /categorias`, `GET /productos`, `GET /productos/{id}` | todos | catálogo (solo productos activos) |
| `GET /productos/{id}/imagen` | todos | foto del producto |
| `GET /productos/admin` | ADMIN | todos los productos, activos e inactivos |
| `POST/PUT/DELETE /categorias`, `/productos`, variantes e imagen | ADMIN | ABM del catálogo; el `DELETE` de productos es baja lógica |
| `GET /carritos`, `DELETE /carritos` | logueado | ver / vaciar el carrito propio |
| `POST/PUT/DELETE /carritos/items` | logueado | agregar, cambiar cantidad y quitar productos |
| `POST /pagos`, `GET /pagos/metodos`, `GET /pagos/{id}` | logueado | pagar el carrito (crea el pedido) y ver pagos |
| `GET /pedidos`, `GET /pedidos/{id}` | logueado | el ADMIN ve todos; el CLIENTE, solo los suyos |
| `PUT /pedidos/{id}` | ADMIN | cambiar el estado del pedido |
| `PUT /pedidos/{id}/cancelar` | CLIENTE | cancelar un pedido propio que todavía no se despachó |

Las rutas protegidas necesitan el header `Authorization: Bearer <token>`.
