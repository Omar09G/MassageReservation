#!/bin/bash
# Provisiona RabbitMQ de forma idempotente en cada arranque.
# Resuelve el caso de volumen persistente donde RABBITMQ_DEFAULT_USER/PASS
# no se aplican (solo se crean en el primer arranque con el volumen vacio).
set -euo pipefail

RABBITMQ_USER="${RABBITMQ_DEFAULT_USER:-reservation}"
RABBITMQ_PASS="${RABBITMQ_DEFAULT_PASS:-reservation}"
RABBITMQ_VHOST="${RABBITMQ_DEFAULT_VHOST:-/}"

# Lanza el entrypoint oficial (rabbitmq-server) en segundo plano
/usr/local/bin/docker-entrypoint.sh rabbitmq-server &
ENTRYPOINT_PID=$!

# Espera a que la app de rabbit este operativa (list_users responde).
app_ready() {
  rabbitmqctl list_users >/dev/null 2>&1
}

for _ in $(seq 1 120); do
  if app_ready; then
    break
  fi
  sleep 2
done

if ! app_ready; then
  echo "RabbitMQ app no arranco en el tiempo esperado" >&2
  exit 1
fi

# Crea/actualiza el usuario de la aplicacion (idempotente)
if rabbitmqctl list_users 2>/dev/null | grep -q "^${RABBITMQ_USER}"; then
  rabbitmqctl change_password "${RABBITMQ_USER}" "${RABBITMQ_PASS}" >/dev/null
else
  rabbitmqctl add_user "${RABBITMQ_USER}" "${RABBITMQ_PASS}" >/dev/null
fi
rabbitmqctl set_permissions -p "${RABBITMQ_VHOST}" "${RABBITMQ_USER}" ".*" ".*" ".*" >/dev/null
rabbitmqctl set_user_tags "${RABBITMQ_USER}" administrator >/dev/null

echo "RabbitMQ provisioned: user=${RABBITMQ_USER} vhost=${RABBITMQ_VHOST}"

wait "${ENTRYPOINT_PID}"