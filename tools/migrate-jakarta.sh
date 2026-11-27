#!/usr/bin/env bash
# =====================================================================
#  Tomcat 10 / 11 (Jakarta EE 9+) 전환 스크립트
#  실행: bash tools/migrate-jakarta.sh
#  되돌리기: git checkout -- src/
#
#  수행 작업
#   1) Java 소스의 javax.servlet.* → jakarta.servlet.*
#   2) JSP 의 JSTL taglib URI → jakarta.tags.*
#   3) web.xml 스키마 버전 5.0 / jakarta 네임스페이스
#  이후 빌드: mvn clean package -Pjakarta
# =====================================================================
set -euo pipefail

cd "$(dirname "$0")/.."

echo "[1/3] Java 소스 javax.servlet → jakarta.servlet"
grep -rl "javax\.servlet" src/main/java | while read -r f; do
  sed -i 's/javax\.servlet/jakarta.servlet/g' "$f"
  echo "  patched $f"
done

echo "[2/3] JSP JSTL URI 전환"
grep -rl "java.sun.com/jsp/jstl" src/main/webapp | while read -r f; do
  sed -i \
    -e 's|http://java.sun.com/jsp/jstl/core|jakarta.tags.core|g' \
    -e 's|http://java.sun.com/jsp/jstl/functions|jakarta.tags.functions|g' \
    -e 's|http://java.sun.com/jsp/jstl/fmt|jakarta.tags.fmt|g' "$f"
  echo "  patched $f"
done

echo "[3/3] web.xml jakarta 네임스페이스"
sed -i \
  -e 's|http://xmlns.jcp.org/xml/ns/javaee|https://jakarta.ee/xml/ns/jakartaee|g' \
  -e 's|http://xmlns.jcp.org/xml/ns/javaee/web-app_4_0.xsd|https://jakarta.ee/xml/ns/jakartaee/web-app_5_0.xsd|g' \
  -e 's|version="4.0"|version="5.0"|' \
  src/main/webapp/WEB-INF/web.xml

echo
echo "완료. 이제 다음 명령으로 빌드하세요:"
echo "  mvn clean package -Pjakarta"
