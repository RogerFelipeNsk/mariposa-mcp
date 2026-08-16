#!/usr/bin/env bash
# Mede boot e memoria residente dos dois backends, na mesma maquina e com os
# mesmos limites de JVM. Requer os dois jars empacotados (`make build`).
set -euo pipefail

cd "$(dirname "$0")/.."
set -a; [ -f .env ] && . ./.env; set +a

SPRING_JAR=backend/target/mariposa-backend-0.1.0.jar
QUARKUS_JAR=backend-quarkus/target/quarkus-app/quarkus-run.jar
XMX=${XMX:--Xmx256m}
REPETICOES=${REPETICOES:-3}

for jar in "$SPRING_JAR" "$QUARKUS_JAR"; do
  [ -f "$jar" ] || { echo "Falta $jar -- rode 'make build' antes."; exit 1; }
done

medir() {
  local nome=$1 jar=$2 porta=$3 health=$4 banco=$5
  local somaBoot=0

  for i in $(seq 1 "$REPETICOES"); do
    MONGODB_DATABASE=$banco PORT=$porta java $XMX -jar "$jar" > /tmp/comparar-$porta.log 2>&1 &
    local pid=$!
    local ini=$(python3 -c "import time;print(int(time.time()*1000))")
    for _ in $(seq 1 400); do
      curl -s --max-time 2 -o /dev/null "http://localhost:$porta$health" 2>/dev/null && break
      sleep 0.1
    done
    local fim=$(python3 -c "import time;print(int(time.time()*1000))")
    local boot=$((fim-ini))
    somaBoot=$((somaBoot+boot))

    if [ "$i" -eq "$REPETICOES" ]; then
      sleep 3
      local rss=$(ps -o rss= -p $pid | tr -d ' ')
      printf "  %-8s boot medio: %5sms   RSS: %4s MB\n" \
        "$nome" "$((somaBoot/REPETICOES))" "$((rss/1024))"
    fi
    kill $pid 2>/dev/null || true
    sleep 2
  done
}

echo "Comparando backends ($REPETICOES execucoes cada, JVM $XMX)"
medir "Spring"  "$SPRING_JAR"  8097 /actuator/health "${MONGODB_DATABASE:-mariposa_dev}"
medir "Quarkus" "$QUARKUS_JAR" 8098 /q/health        mariposa_quarkus

echo
echo "Tamanho dos artefatos:"
ls -lh "$SPRING_JAR" | awk '{print "  Spring  jar:        "$5}'
du -sh backend-quarkus/target/quarkus-app | awk '{print "  Quarkus quarkus-app: "$1}'
