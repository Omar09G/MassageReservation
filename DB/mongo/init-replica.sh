#!/bin/bash
echo "=== Inicializando replica set rs0 ==="

URI="mongodb://reservation:reservation_secret_2026@mongodb-primary:27017/admin?authSource=admin&directConnection=true"

echo "Esperando a mongodb-primary:27017 (con autenticacion)..."
until mongosh "$URI" --quiet --eval "db.adminCommand('ping').ok" > /dev/null 2>&1; do
  sleep 2
done
echo "mongodb-primary responde."

mongosh "$URI" --quiet <<'EOF'
let ok = false;
try { rs.status(); ok = true; } catch (e) {}
if (ok) {
  print("Replica set ya inicializado: " + rs.status().set);
} else {
  rs.initiate({
    _id: "rs0",
    members: [
      { _id: 0, host: "mongodb-primary:27017", priority: 2 },
      { _id: 1, host: "mongodb-secondary:27017", priority: 1 },
      { _id: 2, host: "mongodb-arbiter:27017", arbiterOnly: true }
    ]
  });
  print("Replica set rs0 inicializado correctamente.");
}

// mongo-express no puede leer la coleccion system.keys con el rol root
// (coleccion protegida); el rol __system es el unico que la permite.
try {
  db.getSiblingDB("admin").grantRolesToUser("reservation", [{ role: "__system", db: "admin" }]);
  print("Rol __system otorgado a reservation.");
} catch (e) {
  print("Rol __system ya otorgado: " + e.message);
}
EOF

echo "=== Inicializacion completada ==="
