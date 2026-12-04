#!/usr/bin/env bash
# Chạy ứng dụng trên Tomcat 10.1 cục bộ (macOS/Linux), trỏ vào CSDL TEST để Selenium (Y4) không làm bẩn CSDL làm việc.
#   scripts/tomcat-local.sh start   # tạo lại CSDL test, build WAR, deploy, chờ /login trả 200
#   scripts/tomcat-local.sh stop
# Biến tùy chỉnh: CATALINA_HOME (mặc định ~/Desktop/apache-tomcat-10.1.20 2), PORT (8081)
set -euo pipefail
CMD=${1:-start}
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CATALINA_HOME="${CATALINA_HOME:-$HOME/Desktop/apache-tomcat-10.1.20 2}"
export CATALINA_BASE="${CATALINA_BASE:-/tmp/asm-tomcat}"
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home 2>/dev/null || dirname "$(dirname "$(readlink -f "$(command -v java)")")")}"
PORT=${PORT:-8081}
# XConfig đọc biến môi trường WHM_* (ưu tiên hơn app.properties) → app trong Tomcat dùng CSDL test
export WHM_DB_URL="jdbc:sqlserver://localhost:1433;databaseName=WarehouseManagementBV_Test;encrypt=true;trustServerCertificate=true"

case "$CMD" in
  start)
    cd "$ROOT"
    ./mvnw -B -q -ntp test-compile exec:java -Dexec.args="init WarehouseManagementBV_Test"
    ./mvnw -B -q -ntp package -DskipTests
    mkdir -p "$CATALINA_BASE"/{logs,temp,webapps,work}
    cp -R "$CATALINA_HOME/conf" "$CATALINA_BASE/"
    sed -i.bak -e "s/port=\"8080\"/port=\"$PORT\"/" -e 's/port="8005"/port="8015"/' "$CATALINA_BASE/conf/server.xml"
    rm -rf "$CATALINA_BASE/webapps/QuanLy_Kho" "$CATALINA_BASE/webapps/QuanLy_Kho.war"
    cp target/QuanLy_Kho-1.0.war "$CATALINA_BASE/webapps/QuanLy_Kho.war"
    "$CATALINA_HOME/bin/catalina.sh" start
    for i in $(seq 1 60); do
      code=$(curl -s -o /dev/null -w '%{http_code}' "http://localhost:$PORT/QuanLy_Kho/login" || true)
      [ "$code" = "200" ] && { echo "Ứng dụng sẵn sàng: http://localhost:$PORT/QuanLy_Kho (CSDL WarehouseManagementBV_Test)"; exit 0; }
      sleep 1
    done
    echo "Tomcat chưa sẵn sàng sau 60 giây" >&2; tail -50 "$CATALINA_BASE/logs/catalina.out" >&2; exit 1
    ;;
  stop)
    "$CATALINA_HOME/bin/catalina.sh" stop 10 -force || true
    ;;
  *) echo "Dùng: $0 start|stop" >&2; exit 2 ;;
esac
