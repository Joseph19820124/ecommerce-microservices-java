#!/usr/bin/env bash
# Build all runnable JARs, start ten microservices on fixed localhost ports, run e2e-tests, then stop services.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if ! command -v java >/dev/null 2>&1; then
  echo "java not on PATH; set JAVA_HOME and add \$JAVA_HOME/bin to PATH" >&2
  exit 1
fi

echo "==> Building all modules (including e2e-tests compile)…"
./mvnw -q clean package -DskipTests

PIDS=()
cleanup() {
  echo "==> Stopping services…"
  for pid in "${PIDS[@]:-}"; do
    kill "$pid" 2>/dev/null || true
  done
}
trap cleanup EXIT

start_svc() {
  local name="$1" port="$2" jar="$3"
  echo "Starting $name on port $port"
  (
    cd "$ROOT"
    export SERVER_PORT="$port"
    exec java -jar "$jar" >"/tmp/e2e-${name}.log" 2>&1
  ) &
  PIDS+=($!)
}

wait_http() {
  local url="$1" label="$2"
  local i
  for i in $(seq 1 90); do
    if curl -sf "$url" >/dev/null 2>&1; then
      echo "OK $label"
      return 0
    fi
    sleep 1
  done
  echo "Timeout waiting for $label ($url); last log:" >&2
  tail -50 "/tmp/e2e-${label}.log" 2>/dev/null || true
  exit 1
}

V="1.0.0-SNAPSHOT"
start_svc "product" 8103 "$ROOT/product-service/target/product-service-${V}.jar"
start_svc "inventory" 8106 "$ROOT/inventory-service/target/inventory-service-${V}.jar"
start_svc "payment" 8107 "$ROOT/payment-service/target/payment-service-${V}.jar"
start_svc "shipping" 8109 "$ROOT/shipping-service/target/shipping-service-${V}.jar"
start_svc "notification" 8108 "$ROOT/notification-service/target/notification-service-${V}.jar"
start_svc "cart" 8104 "$ROOT/cart-service/target/cart-service-${V}.jar"
start_svc "order" 8105 "$ROOT/order-service/target/order-service-${V}.jar"
start_svc "auth" 8101 "$ROOT/auth-service/target/auth-service-${V}.jar"
start_svc "user" 8102 "$ROOT/user-service/target/user-service-${V}.jar"
start_svc "search" 8110 "$ROOT/search-service/target/search-service-${V}.jar"

HOST="${E2E_HOST:-127.0.0.1}"
wait_http "http://${HOST}:8103/product/actuator/health" "product"
wait_http "http://${HOST}:8106/inventory/actuator/health" "inventory"
wait_http "http://${HOST}:8107/payment/actuator/health" "payment"
wait_http "http://${HOST}:8109/shipping/actuator/health" "shipping"
wait_http "http://${HOST}:8108/notification/actuator/health" "notification"
wait_http "http://${HOST}:8104/cart/actuator/health" "cart"
wait_http "http://${HOST}:8105/order/actuator/health" "order"
wait_http "http://${HOST}:8101/auth/actuator/health" "auth"
wait_http "http://${HOST}:8102/user/actuator/health" "user"
wait_http "http://${HOST}:8110/search/actuator/health" "search"

echo "==> Running FullCheckoutFlowTest…"
./mvnw -q -pl e2e-tests test \
  -De2e.host="${HOST}" \
  -De2e.port.auth=8101 \
  -De2e.port.user=8102 \
  -De2e.port.product=8103 \
  -De2e.port.cart=8104 \
  -De2e.port.order=8105 \
  -De2e.port.inventory=8106 \
  -De2e.port.payment=8107 \
  -De2e.port.notification=8108 \
  -De2e.port.shipping=8109 \
  -De2e.port.search=8110

echo "==> E2E passed."
