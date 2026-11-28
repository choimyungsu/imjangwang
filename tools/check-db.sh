#!/bin/bash
# =====================================================================
#  임장왕 (salzip.kr) — DB 접속 점검 스크립트
#
#  Usage:
#     bash tools/check-db.sh                        # $CATALINA_BASE/conf/db.properties 사용
#     bash tools/check-db.sh /경로/db.properties      # 특정 파일 지정
#
#  "Access denied for user 'salzip'@'1.2.3.4' (using password: YES)"
#  같은 오류를 서버에서 바로 재현/진단합니다.
# =====================================================================
set -u

CONF="${1:-${CATALINA_BASE:-/usr/local/tomcat}/conf/db.properties}"

echo "=============================================================="
echo " 임장왕 DB 접속 점검"
echo "=============================================================="

if [ ! -f "$CONF" ]; then
    echo "[X] 설정 파일이 없습니다: $CONF"
    echo "    운영 서버에서는 WAR 안에 설정이 들어가지 않으므로"
    echo "    \$CATALINA_BASE/conf/db.properties 를 직접 만들어야 합니다."
    exit 1
fi
echo "[1] 설정 파일 : $CONF"

# ---- 값 추출 (properties 형식) ---------------------------------------
getval() {
    # key=value 형태에서 value 만. 주석/공백 제거, CR 제거
    grep -E "^[[:space:]]*$1[[:space:]]*=" "$CONF" 2>/dev/null \
        | tail -1 \
        | sed -E "s/^[[:space:]]*$1[[:space:]]*=[[:space:]]*//" \
        | tr -d '\r'
}

DB_URL=$(getval 'db\.url')
DB_USER=$(getval 'db\.user')
DB_PASS=$(getval 'db\.password')
DB_DRIVER=$(getval 'db\.driver')

if [ -z "${DB_USER:-}" ]; then
    echo "[X] db.user 가 비어 있습니다."
    exit 1
fi
if [ -z "${DB_URL:-}" ]; then
    echo "[X] db.url 이 비어 있습니다."
    exit 1
fi

# jdbc:mariadb://HOST:PORT/DBNAME?opts  →  HOST PORT DBNAME
STRIPPED=$(echo "$DB_URL" | sed -E 's#^jdbc:[a-z]+://##')
HOSTPORT=$(echo "$STRIPPED" | cut -d'/' -f1)
DBNAME=$(echo "$STRIPPED" | cut -d'/' -f2 | cut -d'?' -f1)
DBHOST=$(echo "$HOSTPORT" | cut -d':' -f1)
DBPORT=$(echo "$HOSTPORT" | cut -s -d':' -f2)
[ -z "${DBPORT:-}" ] && DBPORT=3306

echo "      db.user   : $DB_USER"
echo "      db.driver : ${DB_DRIVER:-（기본값 사용）}"
echo "      호스트     : $DBHOST"
echo "      포트       : $DBPORT"
echo "      DB명       : $DBNAME"
echo "      비밀번호   : $([ -n "${DB_PASS:-}" ] && echo "설정됨 (길이 ${#DB_PASS})" || echo "★ 비어 있음 ★")"
echo ""

# ---- 1) 네트워크 도달 확인 -------------------------------------------
echo "[2] DB 포트 도달 확인 ($DBHOST:$DBPORT)"
if command -v timeout >/dev/null 2>&1; then
    if timeout 5 bash -c "cat < /dev/null > /dev/tcp/$DBHOST/$DBPORT" 2>/dev/null; then
        echo "    [OK] 포트가 열려 있습니다 (네트워크 정상)"
    else
        echo "    [X] 포트에 연결할 수 없습니다."
        echo "        → DB 서버 미기동 / 방화벽 / 호스트명 오타"
        echo "        → 웹서버와 DB 가 같은 서버라면 db.url 호스트를 localhost 로 바꿔 보세요."
        exit 1
    fi
else
    echo "    (timeout 명령이 없어 건너뜁니다)"
fi
echo ""

# ---- 2) mysql 클라이언트 존재 확인 -----------------------------------
if ! command -v mysql >/dev/null 2>&1; then
    echo "[3] mysql 클라이언트가 없어 실제 인증 테스트는 건너뜁니다."
    echo "    (Java 쪽 오류 메시지만으로도 아래 해석을 참고하세요)"
    SKIP_AUTH=1
else
    SKIP_AUTH=0
fi

if [ "$SKIP_AUTH" = "0" ]; then
    echo "[3] 실제 인증 테스트"
    # 비밀번호를 인자로 넘기면 ps 에 노출되므로 임시 defaults 파일 사용
    TMPCNF=$(mktemp)
    chmod 600 "$TMPCNF"
    {
        echo "[client]"
        echo "user=$DB_USER"
        echo "password=$DB_PASS"
        echo "host=$DBHOST"
        echo "port=$DBPORT"
        echo "default-character-set=utf8mb4"
    } > "$TMPCNF"

    OUT=$(mysql --defaults-extra-file="$TMPCNF" \
                --connect-timeout=8 \
                -e "SELECT USER() AS connected_as, CURRENT_USER() AS matched_account, DATABASE() AS db;" \
                "$DBNAME" 2>&1)
    RC=$?
    rm -f "$TMPCNF"

    if [ $RC -eq 0 ]; then
        echo "    [OK] 접속 성공"
        echo "$OUT" | sed 's/^/    /'
        echo ""
        echo "    → 이 계정과 비밀번호로 Java 에서도 접속됩니다."
        echo "      그래도 503 이 뜨면 Tomcat 을 완전히 재시작했는지 확인하세요."
    else
        echo "    [X] 접속 실패"
        echo "$OUT" | sed 's/^/    /'
        echo ""
        echo "--------------------------------------------------------------"
        echo " 진단"
        echo "--------------------------------------------------------------"
        case "$OUT" in
            *"Access denied"*)
                echo " · 계정/비밀번호 불일치 또는 접속 호스트 권한 없음 (에러 1045)"
                echo ""
                echo "   MariaDB 가 인식한 접속 계정을 확인하세요:"
                echo "$OUT" | grep -oE "user '[^']*'@'[^']*'" | sed 's/^/     /'
                echo ""
                echo "   ★ 가장 흔한 원인: 웹서버와 DB 가 같은 서버인데"
                echo "     db.url 에 외부 도메인/IP 를 적은 경우."
                echo "     → 접속이 공인 IP 로 보여 'user@공인IP' 계정을 찾다 실패합니다."
                echo "     → db.url 의 호스트를 localhost 로 바꾸면 해결되는 경우가 많습니다."
                echo "       예) jdbc:mariadb://localhost:3306/$DBNAME?useUnicode=true&characterEncoding=UTF-8"
                echo ""
                echo "   비밀번호에 한글/특수문자가 있으면 db.properties 에 추가:"
                echo "     db.password.charset=UTF-8"
                ;;
            *"Unknown database"*)
                echo " · DB 이름이 잘못되었습니다 (에러 1049)."
                echo "   호스팅 관리 화면의 실제 DB 이름을 확인하세요."
                ;;
            *"not allowed to connect"*)
                echo " · 이 호스트에서의 접속이 허용되지 않았습니다 (에러 1130)."
                echo "   호스팅 DB 관리 화면에서 접속 허용 IP/호스트를 확인하세요."
                ;;
            *"Can't connect"*|*"Connection refused"*)
                echo " · 서버에 연결할 수 없습니다. 호스트/포트/방화벽을 확인하세요."
                ;;
            *)
                echo " · 위 메시지를 참고하세요."
                ;;
        esac
    fi
fi

echo ""
echo "=============================================================="
echo " 참고: 설정을 바꾼 뒤에는 반드시 Tomcat 을 재시작해야 반영됩니다."
echo "       (502/503 이 계속되면 work/Catalina 캐시도 삭제 후 재시작)"
echo "=============================================================="
