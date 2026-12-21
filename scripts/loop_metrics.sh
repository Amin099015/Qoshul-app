#!/usr/bin/env bash
# loop_metrics.sh — avtomatik dövr üçün metrika toplayıcı (Master Prompt, P4 metrik loopu).
#
# Ölçür (hər rəqəm REAL mənbədən — uydurma YOX; ölçülə bilməyən "ölçülmədi (səbəb)" yazılır):
#   1) Son 2 release APK ölçüsü (GitHub API asset.size — bayt, MB, ± delta)
#   2) Son CI run statusu (main budağı)
#   3) Testlər: CI "native-test-results" artifact-indən (JUnit XML) REAL say —
#      ümumi / keçən / alınmayan / ötürülməz. Artifact yoxdursa "ölçülmədi" +
#      ehtiyat olaraq @Test grep sayı (bəyan edilmiş say — metodologiya qeyd olunur).
#   4) Lint:
#      - Android lint (AGP): yalnız lokal Gradle keşi doludursa lintDebug; yoxdursa
#        "ölçülmədi (səbəb)" — uydurulan rəqəm YOX.
#      - SQL lint: python3 scripts/lint_sql.py (CI-də də işləyir)
#      - Rust clippy: CI-də `-D warnings` (yaşıl run = 0 xəbərdarlıq)
#   5) Soyuq başlanğıc / login vaxtı — REAL CİHAZ TƏLƏB EDİR: həmişə "ölçülmədi",
#      heç bir halda uydurma rəqəm yazılmır.
#
# Nəticə: docs/LOOP_LOG.md sonuna tarixli qeyd əlavə edir (append — köhnə qeydlər saxlanılır).
# İstifadə: bash scripts/loop_metrics.sh          (yalnız ölç + qeyd)
#          bash scripts/loop_metrics.sh --print   (qeydi yalnız stdout-a yaz, fayla toxunma)
#
# Token git remote-undan oxunur (make_release.py pattern) — heç vaxt çap olunmur.
set -uo pipefail
cd "$(dirname "$0")/.."

PRINT_ONLY=0
[ "${1:-}" = "--print" ] && PRINT_ONLY=1

# ── Token git remote-dan (x-access-token:TOKEN@ və ya TOKEN@ formatları) ──
TOKEN=$(git config --get remote.origin.url | sed -E 's#https://[^:]+:([^@]+)@.*#\1#; t; s#https://([^@]+)@.*#\1#')
if [ -z "$TOKEN" ]; then
  echo "XƏTA: remote.origin.url-də token yoxdur" >&2; exit 1
fi
AUTH="Authorization: Bearer $TOKEN"
API="https://api.github.com/repos/Amin099015/Qoshul-app"
ACCEPT="Accept: application/vnd.github+json"

# ── 1) Son 2 release APK ölçüsü (+ ± delta) ──
REL_JSON=$(curl -sf -H "$AUTH" -H "$ACCEPT" "$API/releases?per_page=2" || echo "[]")
read -r REL_TAG APK_SIZE APK_MB PREV_TAG PREV_SIZE PREV_MB <<<"$(printf '%s' "$REL_JSON" | python3 -c '
import json, sys
rels = json.load(sys.stdin)
def apk(r):
    for a in r.get("assets", []):
        if a["name"].endswith(".apk"):
            return a["size"]
    return 0
r1 = rels[0] if rels else {}
r2 = rels[1] if len(rels) > 1 else {}
s1, s2 = apk(r1), apk(r2)
print(r1.get("tag_name","?"), s1, f"{s1/1048576:.1f}", r2.get("tag_name","?"), s2, f"{s2/1048576:.1f}")
' 2>/dev/null || echo '? 0 0.0 ? 0 0.0')"
DELTA=""
if [ "$APK_SIZE" -gt 0 ] && [ "$PREV_SIZE" -gt 0 ] 2>/dev/null; then
  D=$((APK_SIZE - PREV_SIZE))
  DELTA=$(python3 -c "d=$D; print(('+' if d>=0 else '') + f'{d/1024:.0f} KB')")
fi

# ── 2) Son CI run (main) ──
CI_JSON=$(curl -sf -H "$AUTH" -H "$ACCEPT" "$API/actions/runs?per_page=1&branch=main" || echo '{}')
read -r CI_SHA CI_CONCL CI_ID <<<"$(printf '%s' "$CI_JSON" | python3 -c '
import json, sys
runs = json.load(sys.stdin).get("workflow_runs", [])
r = runs[0] if runs else {}
print(r.get("head_sha","?")[:7], r.get("conclusion") or r.get("status") or "?", r.get("id",""))
' 2>/dev/null || echo '? ? ')"

# ── 3) Testlər — CI artifact native-test-results (JUnit XML, REAL run sayları) ──
TEST_LINE="Testlər (CI artifact): ölçülmədi (səbəb: native-test-results artifact-i yoxdur və ya yüklənə bilmədi)"
GREP_N=$(grep -rc '@Test' android-app/app/src/test --include='*.kt' 2>/dev/null | awk -F: '{s+=$2} END {print s+0}')
if [ -n "$CI_ID" ]; then
  ART_URL=$(curl -sf -H "$AUTH" -H "$ACCEPT" "$API/actions/runs/$CI_ID/artifacts" | python3 -c '
import json, sys
for a in json.load(sys.stdin).get("artifacts", []):
    if a["name"] == "native-test-results":
        print(a["archive_download_url"]); break
' 2>/dev/null || true)
  if [ -n "${ART_URL:-}" ]; then
    TMPD=$(mktemp -d)
    # QEYD: curl -L ilk leg-də auth göndərir, imzalı storage host-una göndərmir (cross-host silinir)
    if curl -sfL -H "$AUTH" "$ART_URL" -o "$TMPD/res.zip" 2>/dev/null; then
      unzip -q "$TMPD/res.zip" -d "$TMPD/res" 2>/dev/null || true
      TESTS=$(python3 - "$TMPD/res" <<'PY' 2>/dev/null || echo ""
import glob, re, sys
tot = fail = err = skip = files = 0
for n in glob.glob(sys.argv[1] + "/**/*.xml", recursive=True):
    x = open(n, encoding="utf-8", errors="replace").read()
    def attr(name):
        m = re.search(r'%s="(\d+)"' % name, x)
        return int(m.group(1)) if m else 0
    tot += attr("tests"); fail += attr("failures"); err += attr("errors"); skip += attr("skipped")
    files += 1
if files == 0 or tot == 0:
    print("")
else:
    passed = tot - fail - err - skip
    print(f"{tot}|{passed}|{fail + err}|{skip}|{files}")
PY
)
      if [ -n "${TESTS:-}" ]; then
        IFS='|' read -r TT TP TF TS TX <<<"$TESTS"
        TEST_LINE="Testlər (CI artifact, real run): $TP keçən / $TF alınmayan / $TS ötürülməz — $TT ümumi ($TX JUnit fayl; @Test grep sayı: $GREP_N)"
      else
        TEST_LINE="Testlər (CI artifact): ölçülmədi (səbəb: artifact içində JUnit XML parse olunmadı); @Test grep sayı: $GREP_N (bəyan edilmiş — run sayı deyil)"
      fi
    else
      TEST_LINE="Testlər (CI artifact): ölçülmədi (səbəb: artifact yükləmə uğursuz); @Test grep sayı: $GREP_N (bəyan edilmiş)"
    fi
    rm -rf "$TMPD"
  else
    TEST_LINE="Testlər (CI artifact): ölçülmədi (səbəb: artifact siyahısında native-test-results yoxdur); @Test grep sayı: $GREP_N (bəyan edilmiş)"
  fi
fi

# ── 4a) Android lint (AGP) — mövcud lokal report varsa ondan, yoxdursa gradle ──
# Loop40 fix: KMP-dən sonra app modulu android-app/ altındadır (köhnə "app/..." yolu ölü idi);
# report XML-i həm də severity-breakdown ilə oxuyur. abortOnError Error-lara görə gradle FAILD
# etsə də XML yazılır — ona görə əvvəlcə mövcud report axtarılır, gradle yalnız ehtiyat variantdır.
LINT_LINE="Android lint: ölçülmədi (səbəb: CI-də Android lint job yoxdur; lokal lint report yoxdur)"
LINT_REPORT=$(ls android-app/app/build/reports/lint-results*.xml app/build/reports/lint-results*.xml 2>/dev/null | head -1)
if [ -z "$LINT_REPORT" ]; then
  if ./gradlew -p android-app :app:lintDebug --no-daemon -q >/tmp/qoshul_lint.log 2>&1 || [ -f android-app/app/build/reports/lint-results-debug.xml ]; then
    LINT_REPORT=$(ls android-app/app/build/reports/lint-results*.xml 2>/dev/null | head -1)
  fi
fi
if [ -n "$LINT_REPORT" ]; then
  LINT_SUM=$(python3 - "$LINT_REPORT" <<'PY' 2>/dev/null || echo ""
import sys, collections, xml.etree.ElementTree as ET
r = ET.parse(sys.argv[1]).getroot()
c = collections.Counter(i.get('severity') for i in r.iter('issue'))
print(f"{sum(c.values())}|{c.get('Error',0)}|{c.get('Warning',0)}|{c.get('Hint',0)}")
PY
)
  if [ -n "$LINT_SUM" ]; then
    IFS='|' read -r LN LE LW LH <<<"$LINT_SUM"
    LINT_LINE="Android lint: $LN issue — $LW Warning + $LH Hint + $LE Error (lokal lintDebug report: $LINT_REPORT)"
  else
    LINT_LINE="Android lint: ölçülmədi (səbəb: lint report parse olunmadı)"
  fi
fi

# ── 4b) SQL lint (CI-də də işləyir) ──
SQL_LINT="SQL lint: ölçülmədi (səbəb: scripts/lint_sql.py icra uğursuz)"
if OUT=$(python3 scripts/lint_sql.py 2>&1); then
  if echo "$OUT" | grep -q "^OK"; then
    SQL_LINT="SQL lint: OK — 0 xəbərdarlıq ($(echo "$OUT" | head -1 | sed 's/^lint_sql: //'))"
  else
    SQL_N=$(echo "$OUT" | grep -ci "xəbərdarlıq\|warning\|issue" || true)
    SQL_LINT="SQL lint: $SQL_N sətir xəbərdarlıq/xəta (cihd: lint_sql.py çıxışı)"
  fi
fi

# ── 4c) Rust clippy (CI şərti: -D warnings) ──
CLIPPY_LINE="Rust clippy: 0 xəbərdarlıq (CI-də -D warnings — $CI_SHA yaşılırsa təsdiq)"
if [ "$CI_CONCL" != "success" ]; then
  CLIPPY_LINE="Rust clippy: ölçülmədi (səbəb: son CI run $CI_CONCL — -D warnings təsdiqi yoxdur)"
fi

# ── 5) Qeyd ──
STAMP=$(date '+%Y-%m-%d %H:%M')
ENTRY="### Metrik qeydi — $STAMP (avtomatik)

- Release: $REL_TAG · APK $APK_SIZE bayt ($APK_MB MB)$([ -n "$DELTA" ] && echo " · əvvəlki $PREV_TAG ($PREV_MB MB) → ± $DELTA")
- CI (main, $CI_SHA): $CI_CONCL
- $TEST_LINE
- $LINT_LINE · $SQL_LINT · $CLIPPY_LINE
- Soyuq başlanğıc / login vaxtı: ölçülmədi — real cihaz tələb olunur
"

if [ "$PRINT_ONLY" = "1" ]; then
  printf '%s\n' "$ENTRY"
else
  # LOOP_LOG.md sonu "avtomatik metrikalar" bölməsinə append
  if ! grep -q '^## Avtomatik metrikalar' docs/LOOP_LOG.md; then
    printf '\n---\n\n## Avtomatik metrikalar (loop_metrics.sh qeydləri)\n' >> docs/LOOP_LOG.md
  fi
  printf '%s\n' "$ENTRY" >> docs/LOOP_LOG.md
  echo "LOOP_LOG.md-ə qeyd əlavə olundu ($STAMP)"
fi
