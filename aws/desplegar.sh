#!/usr/bin/env bash
# Despliegue de Creamy en AWS con una instancia EC2 por servicio.
#
# Uso (dentro de la instancia, desde la carpeta BackendCreamy/aws):
#   ./desplegar.sh auth        -> instancia "Auth y DB" (levanta también MySQL)
#   ./desplegar.sh producto | compra | contenido | gateway | frontend
#
# Opciones:
#   --base-nueva   (solo auth) borra la base de datos y la crea de cero con los datos iniciales
#
# Qué hace:
#   1. Prepara la instancia: instala Docker si falta y crea 2 GB de swap (t3.micro tiene 1 GB de RAM)
#   2. Borra el despliegue anterior: contenedores, imágenes y caché de Docker (la base de MySQL se conserva)
#   3. Construye la imagen del servicio desde el código de este repositorio
#   4. La levanta con la configuración de aws/creamy.env y espera a que responda
set -euo pipefail

SERVICIO="${1:-}"
BASE_NUEVA=0
[[ "${2:-}" == "--base-nueva" ]] && BASE_NUEVA=1

DIR_AWS="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DIR_BACKEND="$(dirname "$DIR_AWS")"
DIR_FRONT="${DIR_FRONT:-$(dirname "$DIR_BACKEND")/PagPasteleriaReact}"

# Solo para probar el script en un equipo local (todo en una red de Docker, sin tocar el sistema)
RED_DOCKER="${RED_DOCKER:-}"
PUERTO_FRONT="${PUERTO_FRONT:-80}"
PRUEBA_LOCAL="${PRUEBA_LOCAL:-0}"

info()  { printf '\n\033[1;35m==> %s\033[0m\n' "$*"; }
error() { printf '\n\033[1;31mError: %s\033[0m\n' "$*" >&2; exit 1; }

declare -A PUERTO=( [auth]=9080 [producto]=9081 [compra]=9082 [contenido]=9083 [gateway]=8080 [frontend]=80 )
[[ -n "${PUERTO[$SERVICIO]:-}" ]] || error "indica qué desplegar: auth, producto, compra, contenido, gateway o frontend"

# ---------- Configuración ----------
ARCHIVO_ENV="${ARCHIVO_ENV:-$DIR_AWS/creamy.env}"
[[ -f "$ARCHIVO_ENV" ]] || error "falta $ARCHIVO_ENV (cópialo desde creamy.env.example y complétalo)"
set -a; source "$ARCHIVO_ENV"; set +a

requerir() { for v in "$@"; do [[ -n "${!v:-}" && "${!v}" != *x.x* ]] || error "completa $v en creamy.env"; done; }
requerir MYSQL_ROOT_PASSWORD JWT_SECRET
case "$SERVICIO" in
  auth|producto|compra|contenido) requerir IP_DB ;;
esac
[[ "$SERVICIO" == compra ]] && requerir IP_PRODUCTO
[[ "$SERVICIO" == gateway ]] && requerir IP_AUTH IP_PRODUCTO IP_COMPRA IP_CONTENIDO URL_PUBLICA
[[ "$SERVICIO" == frontend ]] && requerir IP_GATEWAY

SUDO=""; [[ $EUID -ne 0 ]] && SUDO="sudo"
DOCKER="$SUDO docker"

# ---------- 1. Preparar la instancia ----------
if [[ "$PRUEBA_LOCAL" != 1 ]]; then
  if ! command -v docker >/dev/null; then
    info "Instalando Docker"
    if command -v dnf >/dev/null; then
      $SUDO dnf install -y docker git
    else
      $SUDO apt-get update -y && $SUDO apt-get install -y docker.io git
    fi
    $SUDO systemctl enable --now docker
  fi

  # Construir con Maven en 1 GB de RAM sin swap suele terminar en "Killed"
  if [[ "$(swapon --show --noheadings | wc -l)" -eq 0 ]]; then
    info "Creando 2 GB de swap"
    $SUDO fallocate -l 2G /swapfile || $SUDO dd if=/dev/zero of=/swapfile bs=1M count=2048
    $SUDO chmod 600 /swapfile
    $SUDO mkswap /swapfile >/dev/null
    $SUDO swapon /swapfile
    grep -q '^/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' | $SUDO tee -a /etc/fstab >/dev/null
  fi
fi

# ---------- 2. Borrar el despliegue anterior ----------
es_mysql() { $DOCKER inspect -f '{{.Config.Image}}' "$1" 2>/dev/null | grep -qi mysql; }

if [[ "$PRUEBA_LOCAL" == 1 ]]; then
  # En la prueba local solo se borra el contenedor de este servicio
  $DOCKER rm -f "creamy-$SERVICIO" >/dev/null 2>&1 || true
else
  info "Borrando el despliegue anterior (se conserva MySQL)"
  for c in $($DOCKER ps -aq); do
    if es_mysql "$c" && [[ $BASE_NUEVA -eq 0 ]]; then
      echo "  se conserva la base de datos: $($DOCKER inspect -f '{{.Name}}' "$c")"
    else
      echo "  eliminando contenedor $($DOCKER inspect -f '{{.Name}} ({{.Config.Image}})' "$c")"
      $DOCKER rm -f "$c" >/dev/null
    fi
  done
  [[ $BASE_NUEVA -eq 1 ]] && $DOCKER volume rm creamy-mysql-datos >/dev/null 2>&1 || true
  $DOCKER image prune -af >/dev/null
  $DOCKER builder prune -af >/dev/null 2>&1 || true

  # Un servicio antiguo corriendo fuera de Docker (java -jar, nginx, mysqld) dejaría el puerto ocupado
  ocupado() { $SUDO ss -ltnp "sport = :$1" 2>/dev/null | tail -n +2; }
  libre_o_mysql() {
    local p="$1" uso; uso="$(ocupado "$p")"
    [[ -z "$uso" ]] && return 0
    [[ "$p" == 3306 && "$uso" == *docker-proxy* ]] && return 0
    error "el puerto $p sigue ocupado por un programa fuera de Docker:
$uso
Detenlo (por ejemplo: sudo systemctl stop nginx, sudo systemctl stop mysqld o sudo pkill -f 'java -jar') y vuelve a ejecutar el script."
  }
  libre_o_mysql "${PUERTO[$SERVICIO]}"
fi

red_args=(); [[ -n "$RED_DOCKER" ]] && red_args=(--network "$RED_DOCKER")
publicar() { [[ "$PRUEBA_LOCAL" == 1 && "$1" != frontend ]] && return; echo "-p ${2}:${3}"; }

# ---------- MySQL (solo en la instancia de auth) ----------
if [[ "$SERVICIO" == auth ]]; then
  # Busca un MySQL que ya esté corriendo en Docker (de este script o de un despliegue anterior)
  mysql_actual=""
  for c in $($DOCKER ps -q); do
    if es_mysql "$c"; then mysql_actual="$c"; break; fi
  done
  if [[ -n "$mysql_actual" ]]; then
    info "MySQL ya está corriendo: se reutiliza (su clave debe ser MYSQL_ROOT_PASSWORD)"
  elif [[ "$PRUEBA_LOCAL" != 1 ]] && [[ -n "$(ocupado 3306)" ]]; then
    info "Hay un MySQL instalado fuera de Docker en el puerto 3306: se reutiliza"
  else
    info "Levantando MySQL 8.4 (configurado para poca memoria)"
    # shellcheck disable=SC2046
    $DOCKER run -d --name creamy-mysql --restart unless-stopped "${red_args[@]}" \
      $(publicar mysql 3306 3306) \
      -e MYSQL_ROOT_PASSWORD="$MYSQL_ROOT_PASSWORD" -e TZ=America/Santiago \
      -v creamy-mysql-datos:/var/lib/mysql \
      mysql:8.4 \
      --innodb-buffer-pool-size=64M --performance-schema=OFF --max-connections=80 >/dev/null
    echo -n "  esperando a MySQL"
    for _ in $(seq 1 60); do
      $DOCKER exec creamy-mysql mysqladmin ping -uroot -p"$MYSQL_ROOT_PASSWORD" --silent >/dev/null 2>&1 && break
      echo -n "."; sleep 3
    done
    echo
  fi
fi

# ---------- 3. Construir la imagen ----------
if [[ "$SERVICIO" == frontend ]]; then
  [[ -d "$DIR_FRONT" ]] || error "no encuentro el frontend en $DIR_FRONT (clónalo al lado de BackendCreamy o define DIR_FRONT)"
  CONTEXTO="$DIR_FRONT"
else
  CONTEXTO="$DIR_BACKEND/$SERVICIO"
fi
info "Construyendo la imagen de $SERVICIO (la primera vez tarda varios minutos)"
$DOCKER build -t "creamy-$SERVICIO" "$CONTEXTO"

# ---------- 4. Levantar el servicio ----------
# Memoria de Java: la instancia de auth comparte 1 GB con MySQL
JAVA_OPTS="-Xmx320m -XX:+UseSerialGC -Xss512k -XX:MaxMetaspaceSize=160m"
[[ "$SERVICIO" == auth ]] && JAVA_OPTS="-Xmx256m -XX:+UseSerialGC -Xss512k -XX:MaxMetaspaceSize=140m"

entorno=(-e TZ=America/Santiago -e JAVA_OPTS="$JAVA_OPTS" -e SHOW_SQL=false)
case "$SERVICIO" in
  auth|producto|compra|contenido)
    entorno+=(-e DB_HOST="$IP_DB" -e DB_PORT=3306 -e DB_USER=root -e DB_PASSWORD="$MYSQL_ROOT_PASSWORD") ;;
esac
case "$SERVICIO" in
  auth)    entorno+=(-e JWT_SECRET="$JWT_SECRET") ;;
  compra)  entorno+=(-e PRODUCTO_URL="http://$IP_PRODUCTO:9081") ;;
  gateway) entorno+=(
             -e JWT_SECRET="$JWT_SECRET"
             -e AUTH_URL="http://$IP_AUTH:9080"
             -e PRODUCTO_URL="http://$IP_PRODUCTO:9081"
             -e COMPRA_URL="http://$IP_COMPRA:9082"
             -e CONTENIDO_URL="http://$IP_CONTENIDO:9083"
             -e FRONTEND_URL="$URL_PUBLICA"
             -e GATEWAY_URL="$URL_PUBLICA") ;;
  frontend)
    # 169.254.169.253 es el DNS interno de AWS (solo se usa si GATEWAY_URL tuviera un nombre en vez de IP)
    entorno=(-e GATEWAY_URL="http://$IP_GATEWAY:8080" -e NGINX_RESOLVER="${NGINX_RESOLVER:-169.254.169.253}") ;;
esac

puerto="${PUERTO[$SERVICIO]}"
[[ "$SERVICIO" == frontend ]] && publicado="$(publicar frontend "$PUERTO_FRONT" 80)" || publicado="$(publicar "$SERVICIO" "$puerto" "$puerto")"

info "Levantando $SERVICIO"
# shellcheck disable=SC2086
$DOCKER run -d --name "creamy-$SERVICIO" --restart unless-stopped "${red_args[@]}" $publicado \
  "${entorno[@]}" "creamy-$SERVICIO" >/dev/null

# ---------- Verificar que responde ----------
if [[ "$PRUEBA_LOCAL" == 1 ]]; then
  echo "Contenedor creamy-$SERVICIO iniciado (prueba local: se verifica desde fuera)"
  exit 0
fi

case "$SERVICIO" in
  frontend) url="http://localhost/" ;;
  gateway)  url="http://localhost:8080/productos" ;;
  auth)     url="http://localhost:9080/v3/api-docs" ;;
  *)        url="http://localhost:$puerto/v3/api-docs" ;;
esac
echo -n "  esperando a que $SERVICIO responda en $url"
for _ in $(seq 1 60); do
  if curl -fs -o /dev/null "$url"; then
    echo
    info "Listo: $SERVICIO está funcionando"
    [[ "$SERVICIO" == frontend ]] && echo "Abre ${URL_PUBLICA:-http://IP-del-frontend} en el navegador."
    exit 0
  fi
  echo -n "."; sleep 5
done
echo
$DOCKER logs --tail 40 "creamy-$SERVICIO"
error "$SERVICIO no respondió en 5 minutos. Revisa los logs de arriba (docker logs creamy-$SERVICIO)."
