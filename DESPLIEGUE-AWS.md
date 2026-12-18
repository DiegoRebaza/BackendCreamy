# Despliegue de Creamy en AWS (EC2 + Docker Compose)

Todo el sistema corre en **una instancia EC2** con Docker Compose:

```
Navegador ──HTTP:80──▶ frontend (Nginx: React compilado)
                          │  /api/*  ──▶ gateway:8080 ──▶ auth:9080       ─┐
                          │                         ├──▶ producto:9081 ──┼──▶ mysql:3306
                          │                         ├──▶ compra:9082   ──┤   (volumen persistente)
                          │                         └──▶ contenido:9083 ─┘
                          └─ producto ──HTTPS──▶ mindicador.cl (API externa)
```

- Solo el puerto **80** queda abierto a internet. MySQL, los microservicios y el gateway
  solo se ven entre contenedores.
- El front llama a `/api/...` en su mismo dominio, así que **no hay que recompilar el front
  si cambia la IP** de la instancia y no hay problemas de CORS.

---

## 1. Crear la instancia

| Opción | Valor recomendado |
|---|---|
| AMI | Ubuntu Server 24.04 LTS |
| Tipo | **t3.medium** (2 vCPU, 4 GB). Son 5 JVM + MySQL; una t2.micro (1 GB) no alcanza |
| Disco | 20 GB gp3 |
| Par de claves | Crea uno y guarda el `.pem` |
| Security group | SSH 22 solo desde *Mi IP* · HTTP 80 desde `0.0.0.0/0` |

Si usas **AWS Academy Learner Lab**: la instancia se apaga al cerrar el laboratorio y la IP
pública cambia al volver a encenderla. Los contenedores vuelven a levantarse solos
(`restart: unless-stopped`) y, como el front usa `/api`, el sitio sigue funcionando con la IP
nueva. Si quieres una IP fija, asocia una **IP elástica**.

## 2. Instalar Docker en la instancia

```bash
ssh -i creamy.pem ubuntu@IP-PUBLICA

sudo apt update && sudo apt install -y ca-certificates curl git
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit   # vuelve a entrar para que el grupo docker tenga efecto
```

## 3. Clonar los dos repos uno al lado del otro

```bash
mkdir creamy && cd creamy
git clone -b <rama> https://github.com/DiegoRebaza/BackendCreamy.git
git clone -b <rama> https://github.com/anjaraz23/PagPasteleriaReact.git
cd BackendCreamy
```

La carpeta debe quedar así (el compose busca el front en `../PagPasteleriaReact`):

```
creamy/
├── BackendCreamy/        ← aquí está docker-compose.yml
└── PagPasteleriaReact/
```

## 4. Configurar los secretos

```bash
cp .env.example .env
nano .env
```

- `MYSQL_ROOT_PASSWORD`: una clave nueva.
- `JWT_SECRET`: genera una con `openssl rand -hex 48`. **No uses la de desarrollo**, porque
  está en el repositorio.
- `PUBLIC_URL`: `http://IP-PUBLICA` (o tu dominio).

El `.env` está en `.gitignore`: nunca lo subas a GitHub.

## 5. Levantar todo

```bash
docker compose up -d --build     # la primera vez tarda ~10 min (descarga Maven y npm)
docker compose ps                # todos deben quedar "running" / "healthy"
docker compose logs -f gateway   # Ctrl+C para salir
```

Liquibase crea las 4 bases de datos, las tablas y los datos iniciales en el primer arranque.

Abre `http://IP-PUBLICA` en el navegador. Swagger del gateway: `http://IP-PUBLICA/swagger-ui.html`.

## 6. Después del primer despliegue

1. Entra con el admin inicial (`admincreamy@gmail.com`) y **cámbiale la contraseña** desde
   *Administrar usuarios → Editar*. La contraseña inicial está en el repositorio.
2. Revisa que el catálogo muestre stock y que el selector "Ver precios en" cargue
   (eso confirma que la instancia sale a internet hacia mindicador.cl).

## Operación diaria

| Tarea | Comando |
|---|---|
| Actualizar a la última versión | `git -C ../PagPasteleriaReact pull && git pull && docker compose up -d --build` |
| Ver logs de un servicio | `docker compose logs -f compra` |
| Reiniciar un servicio | `docker compose restart producto` |
| Detener todo (sin borrar datos) | `docker compose down` |
| Respaldo de la base de datos | `docker compose exec mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --all-databases' > respaldo.sql` |
| Borrar todo **incluidos los datos** | `docker compose down -v` |

## Problemas comunes

- **Un servicio se reinicia en bucle con `OutOfMemoryError` o la instancia se congela**:
  falta memoria. Usa una t3.medium, o agrega swap en una t3.small:
  `sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile`.
- **El sitio carga pero no aparecen productos**: `docker compose logs gateway producto`.
  Los microservicios tardan ~1 minuto en arrancar después de MySQL.
- **"Token JWT no proporcionado" o sesión que se cierra sola**: el `JWT_SECRET` debe ser el
  mismo para auth y gateway (el compose ya lo comparte desde `.env`).
- **No cargan los precios en dólares/euros**: el security group debe permitir el tráfico de
  salida (por defecto lo permite). El resto del sitio funciona igual.

## Variables de entorno de los microservicios

Todas tienen valor por defecto para desarrollo local (`build.bat` y `mvnw spring-boot:run`
siguen funcionando sin configurar nada).

| Variable | Servicios | Local por defecto |
|---|---|---|
| `DB_HOST`, `DB_PORT` | auth, producto, compra, contenido | `localhost`, `3306` |
| `DB_USER`, `DB_PASSWORD` | auth, producto, compra, contenido | `root`, vacío |
| `JWT_SECRET` | auth, gateway | clave de desarrollo |
| `PRODUCTO_URL` | compra, gateway | `http://localhost:9081` |
| `AUTH_URL`, `COMPRA_URL`, `CONTENIDO_URL` | gateway | `http://localhost:908x` |
| `FRONTEND_URL` | gateway (CORS) | `http://localhost:5173` |
| `SHOW_SQL` | auth, producto, compra, contenido | `true` |
| `MINDICADOR_URL` | producto | `https://mindicador.cl/api` |
| `JAVA_OPTS` | todos | `-XX:MaxRAMPercentage=70 -XX:+UseSerialGC` |
