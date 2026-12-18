# Despliegue de Creamy en AWS

Creamy corre en **6 instancias EC2**, una por servicio, y cada una ejecuta su servicio en Docker:

```
Navegador ──HTTP:80──▶ Frontend (Nginx)
                          │ /api/*  (IP privada)
                          ▼
                       Gateway :8080 ──▶ Auth y DB :9080 ──▶ MySQL :3306 (misma instancia)
                                     ├─▶ Producto  :9081 ──▶ MySQL  ──▶ mindicador.cl (API externa)
                                     ├─▶ Compra    :9082 ──▶ MySQL  ──▶ Producto :9081 (stock)
                                     └─▶ Contenido :9083 ──▶ MySQL
```

- El navegador solo habla con el **Frontend**. Nginx reenvía `/api/*` al gateway por la red interna de AWS,
  así que no hay problemas de CORS y no hay que recompilar el front si cambia una IP pública.
- Entre instancias se usan las **IP privadas** (172.31.x.x), que no cambian al detener e iniciar el laboratorio.
- Todo se instala con un solo script: [`aws/desplegar.sh`](aws/desplegar.sh).

> Si prefieres todo en **una sola instancia** (t3.medium), revisa la sección
> [Alternativa: una sola instancia](#alternativa-una-sola-instancia) al final.

---

## 1. Grupos de seguridad

| Grupo | Instancias | Reglas de entrada necesarias |
|---|---|---|
| `creamy-frontend-sg` | Frontend | HTTP 80 desde `0.0.0.0/0` · SSH 22 |
| `creamy-gateway-sg` | Gateway | TCP 8080 desde `0.0.0.0/0` (o mejor, desde `creamy-frontend-sg`) · SSH 22 |
| `creamy-mysql-sg` | Auth y DB | TCP 9080 desde la VPC `172.31.0.0/16` · MySQL 3306 desde `creamy-microservicios-sg` · SSH 22 |
| `creamy-microservicios-sg` | Producto, Compra, Contenido | TCP 9081-9084 desde `creamy-gateway-sg` · **TCP 9081 desde `creamy-microservicios-sg`** · SSH 22 |

**La regla en negrita es nueva y obligatoria.** Al comprar, *compra* llama directo a *producto* para
descontar el stock. Sin esa regla, AWS bloquea la llamada y el checkout responde
"El servicio de productos no está disponible".

Para agregarla: *EC2 › Grupos de seguridad › creamy-microservicios-sg › Editar reglas de entrada ›
Agregar regla*. Tipo **TCP personalizado**, puerto **9081**, origen **creamy-microservicios-sg**
(el mismo grupo).

Recomendaciones opcionales:
- Cambia el origen del puerto 8080 del gateway a `creamy-frontend-sg`. El sitio y Swagger
  (`http://IP-frontend/swagger-ui.html`) siguen funcionando a través del frontend, y la API deja de
  estar expuesta directamente.
- Cambia el origen de SSH 22 a *Mi IP*.
- Las reglas de **salida** deben permitir todo el tráfico (lo normal). Las instancias descargan Docker,
  el código y la API de divisas.

## 2. Subir el código a GitHub

Las instancias descargan el código desde GitHub, así que primero **haz commit y push** de ambos repos
(backend y frontend) a la rama que vayas a desplegar.

## 3. Preparar el archivo de configuración

En tu computador, copia `aws/creamy.env.example` como `creamy.env` y complétalo:

- `IP_*`: la **IPv4 privada** de cada instancia (*EC2 › Instancias ›* selecciona la instancia ›
  *Dirección IPv4 privada*). `IP_AUTH` e `IP_DB` son la misma IP: la de "Auth y DB".
- `URL_PUBLICA`: `http://` + la IP elástica del Frontend.
- `MYSQL_ROOT_PASSWORD`: una clave nueva. Si vas a **reutilizar la base del despliegue anterior**,
  usa la clave que tenía.
- `JWT_SECRET`: genera una con `openssl rand -hex 48`. No uses la de desarrollo, porque está en GitHub.

Vas a usar **el mismo `creamy.env` en las 6 instancias**. Nunca lo subas a GitHub; ya está en `.gitignore`.

## 4. En cada instancia: limpiar lo anterior y desplegar

Hazlo en este orden: **Auth y DB → Producto → Compra → Contenido → Gateway → Frontend**.

Conéctate a cada instancia por SSH (o *EC2 Instance Connect*) y ejecuta:

```bash
# 1) Borrar las carpetas del despliegue anterior (revisa primero qué hay)
ls ~
rm -rf ~/BackendCreamy ~/PagPasteleriaReact      # ajusta los nombres a lo que muestre "ls"

# 2) Descargar el código nuevo
sudo dnf install -y git || sudo apt-get install -y git
git clone -b <rama> https://github.com/DiegoRebaza/BackendCreamy.git
git clone -b <rama> https://github.com/anjaraz23/PagPasteleriaReact.git   # solo en la instancia Frontend

# 3) Crear la configuración (pega el contenido de tu creamy.env y guarda con Ctrl+O, Enter, Ctrl+X)
nano ~/BackendCreamy/aws/creamy.env

# 4) Desplegar el servicio de ESTA instancia
cd ~/BackendCreamy/aws
bash desplegar.sh auth          # en "Auth y DB"
bash desplegar.sh producto      # en "Producto"
bash desplegar.sh compra        # en "Compra"
bash desplegar.sh contenido     # en "Contenido"
bash desplegar.sh gateway       # en "Gateway"
bash desplegar.sh frontend      # en "Frontend"
```

El script hace todo lo demás:

1. Instala Docker si falta y crea 2 GB de swap. Las t3.micro tienen 1 GB de RAM y, sin swap, la
   compilación con Maven termina en "Killed".
2. **Borra el despliegue anterior**: todos los contenedores, las imágenes y la caché de Docker de la
   instancia. Solo conserva el contenedor de **MySQL**, para no perder los datos.
3. Compila el servicio desde el código descargado.
4. Lo levanta con la configuración de `creamy.env` y se reinicia solo si la instancia se reinicia.
5. Espera a que responda y avisa si algo falla, mostrando los logs.

La primera vez tarda entre 5 y 10 minutos por instancia, porque descarga las dependencias de Maven.

**Base de datos.** En "Auth y DB", el script reutiliza el MySQL que ya esté corriendo en Docker y
Liquibase aplica solo los cambios nuevos: stock, quitar región y los blogs y productos nuevos. Si
prefieres empezar de cero con los datos iniciales, ejecuta:

```bash
bash desplegar.sh auth --base-nueva     # borra la base de datos y la vuelve a crear
```

Si un puerto quedó ocupado por algo instalado fuera de Docker (un `java -jar` antiguo, Nginx o MySQL
instalado con `dnf` o `apt`), el script se detiene y te dice qué proceso lo ocupa y cómo detenerlo.

## 5. Probar

1. Abre `http://IP-elástica-del-Frontend`: deben cargar los productos y el blog.
2. Entra con `admincreamy@gmail.com` y **cámbiale la contraseña** en *Administrar usuarios*. La
   contraseña inicial está en el repositorio.
3. Haz una compra de prueba: el stock del producto debe bajar. Eso confirma que funciona la regla
   9081 entre *compra* y *producto*.
4. El selector "Ver precios en" debe cargar USD, EUR y UF. Eso confirma que *producto* sale a internet.

## Actualizar a una versión nueva

En cada instancia que cambió:

```bash
cd ~/BackendCreamy && git pull                 # en Frontend: también cd ~/PagPasteleriaReact && git pull
cd aws && bash desplegar.sh <servicio>
```

## Comandos útiles

| Tarea | Comando |
|---|---|
| Ver si está corriendo | `sudo docker ps` |
| Ver los logs | `sudo docker logs -f creamy-<servicio>` |
| Reiniciar | `sudo docker restart creamy-<servicio>` |
| Respaldo de la base (en Auth y DB) | `sudo docker exec creamy-mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --all-databases' > respaldo.sql` |
| Memoria disponible | `free -h` |

## Problemas comunes

| Síntoma | Causa probable |
|---|---|
| El sitio carga pero sin productos, o muestra "El servidor no está disponible" | El gateway o un servicio aún está arrancando (tardan ~1 minuto), o `IP_GATEWAY` está mal. Revisa `sudo docker logs creamy-gateway`. |
| Al comprar: "El servicio de productos no está disponible" | Falta la regla **9081 desde creamy-microservicios-sg**, o `IP_PRODUCTO` está mal. |
| Un servicio se reinicia en bucle con `Communications link failure` | No llega a MySQL: revisa `IP_DB`, la regla 3306 y que el contenedor `creamy-mysql` esté corriendo. |
| `Access denied for user 'root'` | `MYSQL_ROOT_PASSWORD` no coincide con la de la base existente. Corrígela o usa `--base-nueva`. |
| `Validation Failed ... checksum` al iniciar | La base tiene un historial de Liquibase distinto al del código. Usa `bash desplegar.sh auth --base-nueva`. |
| La sesión se cierra sola o el login falla con 401 | `JWT_SECRET` distinto entre la instancia Auth y la del Gateway. Debe ser el mismo `creamy.env`. |
| La compilación termina en `Killed` | Falta de memoria. El script crea swap; revisa `free -h`. |

---

## Alternativa: una sola instancia

Para levantar todo en **una instancia t3.medium** (4 GB) con Docker Compose, con los dos repos
clonados uno al lado del otro:

```bash
cd BackendCreamy
cp .env.example .env && nano .env      # MYSQL_ROOT_PASSWORD, JWT_SECRET, PUBLIC_URL
docker compose up -d --build
```

Así queda abierto solo el puerto 80. MySQL y los microservicios se comunican por la red interna de
Docker.

## Variables de entorno de los microservicios

Todas tienen un valor por defecto para desarrollo local, así que `build.bat` sigue funcionando sin
configurar nada.

| Variable | Servicios | Valor local por defecto |
|---|---|---|
| `DB_HOST`, `DB_PORT` | auth, producto, compra, contenido | `localhost`, `3306` |
| `DB_USER`, `DB_PASSWORD` | auth, producto, compra, contenido | `root`, vacío |
| `JWT_SECRET` | auth, gateway | clave de desarrollo |
| `PRODUCTO_URL` | compra, gateway | `http://localhost:9081` |
| `AUTH_URL`, `COMPRA_URL`, `CONTENIDO_URL` | gateway | `http://localhost:908x` |
| `FRONTEND_URL` | gateway (CORS) | `http://localhost:5173` |
| `SHOW_SQL` | auth, producto, compra, contenido | `true` |
| `MINDICADOR_URL` | producto | `https://mindicador.cl/api` |
| `JAVA_OPTS` | todos | límites de memoria de Java |
| `GATEWAY_URL`, `NGINX_RESOLVER` | frontend (Nginx) | `http://gateway:8080`, `127.0.0.11` |
