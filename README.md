# Creamy · Backend

API de la pastelería Creamy, construida con microservicios. El frontend está en [PagPasteleriaReact](https://github.com/anjaraz23/PagPasteleriaReact).

## Tecnologías

Java 21 · Spring Boot 4 · Spring Cloud Gateway · MySQL 8 · Liquibase · JWT · Swagger (springdoc) · Docker

## Arquitectura

```
Front ──▶ gateway :8080 ──▶ auth      :9080  (bd_users)      usuarios, login, JWT
             (valida JWT   ├─▶ producto  :9081  (bd_productos)  catálogo, stock, divisas ──▶ mindicador.cl
              y el rol)    ├─▶ compra    :9082  (bd_compras)    pedidos y encargos ──▶ producto (stock)
                           └─▶ contenido :9083  (bd_contenido)  blog y contacto
```

- El front solo habla con el **gateway**. El gateway valida el token y el rol, y pasa el usuario a cada servicio en las cabeceras `X-User-Email` y `X-User-Role`.
- Cada servicio tiene su propia base de datos. **Liquibase** crea las tablas y los datos iniciales al arrancar.
- `compra` llama directamente a `producto` para descontar y reponer stock.
- `producto` consume la **API externa [mindicador.cl](https://mindicador.cl)**: valor del dólar, el euro y la UF, guardado en memoria durante 1 hora.

## Endpoints principales

| Servicio | Ruta | Acceso |
|---|---|---|
| auth | `POST /auth/register`, `POST /auth/login` | Público |
| auth | `GET/POST /auth/usuarios`, `PUT/DELETE /auth/usuarios/{id}` | Admin |
| producto | `GET /productos`, `/productos/{id}`, `/productos/categoria/{c}` | Público |
| producto | `GET /productos/divisas` (API externa) | Público |
| producto | `POST /productos`, `PATCH/DELETE /productos/{id}`, `POST /productos/restablecer` | Admin |
| compra | `POST /compras` · `GET /compras/usuario/{email}` | Cliente (solo sus compras) |
| compra | `GET /compras`, `PATCH/DELETE /compras/{id}` | Admin |
| compra | `POST /compras/encargos` | Cliente |
| contenido | `GET /contenido/blogs`, `POST /contenido/contacto` | Público |

Documentación completa en Swagger: `http://localhost:8080/swagger-ui.html` (centraliza los 4 servicios).

## Cómo ejecutarlo en local

Requisitos: JDK 21 y MySQL en `localhost:3306` (usuario `root` sin contraseña; las bases se crean solas).

```bat
build.bat
```

Abre una ventana por servicio. También se puede levantar cada uno por separado con `mvnw spring-boot:run` dentro de su carpeta. Arranca primero `producto` y después `compra`.

Usuario administrador inicial: `admincreamy@gmail.com` / `admin123`. **Cámbialo en producción.**

## Con Docker (todo junto, incluido el front)

```bash
cp .env.example .env      # define MYSQL_ROOT_PASSWORD, JWT_SECRET y PUBLIC_URL
docker compose up -d --build
```

Levanta MySQL, los 5 servicios del backend y el front en el puerto 80. Necesita el repo del front clonado al lado de este. La guía para subirlo a AWS está en [DESPLIEGUE-AWS.md](DESPLIEGUE-AWS.md).

## Configuración

Todo se configura con variables de entorno, que tienen valores por defecto para desarrollo local:

| Variable | Uso |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD` | Conexión a MySQL |
| `JWT_SECRET` | Firma de los tokens. **Debe ser igual en auth y gateway** |
| `AUTH_URL`, `PRODUCTO_URL`, `COMPRA_URL`, `CONTENIDO_URL` | Direcciones de los servicios (gateway y compra) |
| `FRONTEND_URL` | Origen permitido por CORS en el gateway |

La lista completa está en [DESPLIEGUE-AWS.md](DESPLIEGUE-AWS.md#variables-de-entorno-de-los-microservicios).

## Seguridad

- Token JWT firmado (HS512) con el rol del usuario y 1 hora de validez.
- Las rutas de gestión exigen rol admin y un cliente solo ve sus propias compras.
- El backend recalcula los totales y asocia cada pedido al usuario del token.
- El stock se descuenta con una sola operación en la base de datos, que nunca lo deja negativo.
- De la tarjeta solo se guardan los últimos 4 dígitos (el pago es simulado).

## Limitaciones conocidas

- Las contraseñas usan SHA-1 sin salt. Lo recomendable es BCrypt.
- No hay transacción distribuida entre `compra` y `producto`: si un pedido falla después de descontar el stock, se repone.
- El pago y los correos de confirmación son simulados.

## Equipo

Diego Rebaza · Antonia Jara
