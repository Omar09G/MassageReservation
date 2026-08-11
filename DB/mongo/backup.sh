#!/bin/bash
echo "=== Iniciando Contenedor de Respaldos ==="

# ESPERA ROBUSTA: Añadimos replicaSet y directConnection para que no se bloquee
echo "Esperando a que mongodb-primary:27017 esté disponible..."
until mongosh --uri="mongodb://reservation:reservation_secret_2026@mongodb-primary:27017/admin?authSource=admin&replicaSet=rs0&directConnection=true" --eval "db.adminCommand('ping')" --quiet > /dev/null 2>&1; do
  echo "MongoDB aún no responde o está en proceso de elección del clúster. Reintentando en 15 segundos..."
  sleep 15
done

echo "¡Conexión exitosa con MongoDB detectada!"

# Bucle infinito para respaldar cada 24 horas
while true; do
  FECHA=$(date +%Y%m%d_%H%M%S)
  echo "[$FECHA] Generando copia de seguridad..."
  mongodump --uri="mongodb://reservation:reservation_secret_2026@mongodb-primary:27017/admin?authSource=admin&replicaSet=rs0" --gzip --out=/backups/backup_$FECHA
  echo "[$FECHA] Respaldo finalizado con éxito."
  sleep 86400
done
