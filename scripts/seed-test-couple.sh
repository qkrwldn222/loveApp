#!/bin/bash
# 표준 테스트 커플 시드: 지우(남) ♥ 규정(여) + 같이 간 장소 여의도·이도 Memory.
# 사용: ./scripts/seed-test-couple.sh  → 두 계정의 토큰을 출력하고 scripts/.tokens에 저장.
# dev 토큰(1시간)이 만료되면 다시 실행한다 (매번 새 계정이 생기지만 이름은 항상 지우/규정).
set -euo pipefail
B=${SERVER_URL:-http://localhost:8090}
TMP=$(mktemp -d)

token() {
  curl -s -X POST $B/dev/test-users -H 'Content-Type: application/json' \
    -d "{\"displayName\":\"$1\"}" | python3 -c 'import sys,json;print(json.load(sys.stdin)["accessToken"])'
}

JIWOO=$(token "지우")
GYUJIN=$(token "규정")

CODE=$(curl -s -X POST $B/api/v1/couple-invites -H "Authorization: Bearer $JIWOO" \
  | python3 -c 'import sys,json;print(json.load(sys.stdin)["shortCode"])')
curl -s -X POST $B/api/v1/couple-invites/code/accept -H "Authorization: Bearer $GYUJIN" \
  -H 'Content-Type: application/json' -d "{\"code\":\"$CODE\"}" > /dev/null

# 시드 사진 (단색 PNG)
python3 - "$TMP" <<'EOF'
import sys, zlib, struct
tmp = sys.argv[1]
def png(path, rgb, w=400, h=400):
    def chunk(t, d):
        c = t + d
        return struct.pack('>I', len(d)) + c + struct.pack('>I', zlib.crc32(c))
    raw = b''.join(b'\x00' + bytes(rgb)*w for _ in range(h))
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'
        + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 2, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(raw))
        + chunk(b'IEND', b''))
png(f'{tmp}/a.png', (242,109,109)); png(f'{tmp}/b.png', (109,160,242))
png(f'{tmp}/c.png', (109,242,160)); png(f'{tmp}/d.png', (242,200,109))
EOF

upload() { # $1 파일, $2 content-type, $3 업로더 토큰
  CT=${2:-image/png}; TOKEN=${3:-$JIWOO}
  SIZE=$(stat -f%z "$1" 2>/dev/null || stat -c%s "$1")
  I=$(curl -s -X POST $B/api/v1/couples/current/upload-intents -H "Authorization: Bearer $TOKEN" \
    -H 'Content-Type: application/json' -d "{\"contentType\":\"$CT\",\"expectedBytes\":$SIZE}")
  U=$(echo "$I" | python3 -c 'import sys,json;print(json.load(sys.stdin)["uploadUrl"])')
  ID=$(echo "$I" | python3 -c 'import sys,json;print(json.load(sys.stdin)["intentId"])')
  curl -s -o /dev/null -X PUT --data-binary @"$1" -H "Content-Type: $CT" "$U"
  curl -s -X POST $B/api/v1/upload-intents/$ID/complete -H "Authorization: Bearer $TOKEN" \
    | python3 -c 'import sys,json;print(json.load(sys.stdin)["assetId"])'
}

A1=$(upload "$TMP/a.png"); A2=$(upload "$TMP/b.png")
A3=$(upload "$TMP/c.png"); A4=$(upload "$TMP/d.png")

# 같이 간 장소 2곳: 여의도, 이도
curl -s -X POST $B/api/v1/couples/current/memories -H "Authorization: Bearer $JIWOO" \
  -H 'Content-Type: application/json' \
  -d "{\"title\":\"여의도 한강 나들이\",\"occurredOn\":\"2026-08-15\",\"caption\":\"노을이 예뻤던 날\",\"assetIds\":[$A1,$A2],\"placeNames\":[\"여의도\"],\"dailyPhotoAssetId\":$A1}" > /dev/null
curl -s -X POST $B/api/v1/couples/current/memories -H "Authorization: Bearer $JIWOO" \
  -H 'Content-Type: application/json' \
  -d "{\"title\":\"이도 저녁 데이트\",\"occurredOn\":\"2026-09-02\",\"assetIds\":[$A3,$A4],\"placeNames\":[\"이도\"]}" > /dev/null

# 생일 (지우 1994-06-14 / 규정 1996-05-21)
curl -s -o /dev/null -X PATCH $B/api/v1/me/profile -H "Authorization: Bearer $JIWOO" \
  -H 'Content-Type: application/json' -d '{"birthday":"1994-06-14"}'
curl -s -o /dev/null -X PATCH $B/api/v1/me/profile -H "Authorization: Bearer $GYUJIN" \
  -H 'Content-Type: application/json' -d '{"birthday":"1996-05-21"}'

# 데모 사진 (scripts/demo-photos에 있으면): 아바타 2장 + 공유 커버
DEMO="$(dirname "$0")/demo-photos"
if [ -f "$DEMO/male.jpg" ]; then
  AV1=$(upload "$DEMO/male.jpg" image/jpeg "$JIWOO")
  AV2=$(upload "$DEMO/female.png" image/png "$GYUJIN")
  CV=$(upload "$DEMO/cover.jpg" image/jpeg "$JIWOO")
  curl -s -o /dev/null -X PATCH $B/api/v1/me/profile -H "Authorization: Bearer $JIWOO" \
    -H 'Content-Type: application/json' -d "{\"avatarAssetId\":$AV1}"
  curl -s -o /dev/null -X PATCH $B/api/v1/me/profile -H "Authorization: Bearer $GYUJIN" \
    -H 'Content-Type: application/json' -d "{\"avatarAssetId\":$AV2}"
  curl -s -o /dev/null -X PATCH $B/api/v1/couples/current -H "Authorization: Bearer $JIWOO" \
    -H 'Content-Type: application/json' -d "{\"coverAssetId\":$CV}"
fi

rm -rf "$TMP"
cat > "$(dirname "$0")/.tokens" <<TOK
JIWOO_TOKEN=$JIWOO
GYUJIN_TOKEN=$GYUJIN
TOK
echo "✅ 지우 ♥ 규정 커플 시드 완료 (여의도·이도 Memory 2개)"
echo "JIWOO_TOKEN=$JIWOO"
echo "GYUJIN_TOKEN=$GYUJIN"
