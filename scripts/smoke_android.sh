#!/usr/bin/env bash
set -euo pipefail

# This scripted smoke test is for an emulator and the QA APK only.
APK="${BOLETO_TEST_APK:-app/build/outputs/apk/debug/app-debug.apk}"
PACKAGE="br.com.proximaera.boletorush.qa"
ACTIVITY="$PACKAGE/br.com.proximaera.boletorush.MainActivity"
OUT="${BOLETO_SMOKE_OUT:-smoke-output}"
AAPT="${BOLETO_TEST_AAPT:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}/build-tools/36.0.0/aapt}"
if [[ ! -x "$AAPT" ]] && ! command -v "$AAPT" >/dev/null; then
  AAPT=aapt
fi
[[ -f "$APK" ]] || { echo "FAIL: APK not found: $APK" >&2; exit 1; }
if ! badging="$("$AAPT" dump badging "$APK")"; then
  echo 'FAIL: cannot inspect APK. Set BOLETO_TEST_AAPT to the Android SDK aapt.' >&2
  exit 1
fi
if ! grep -qF "package: name='$PACKAGE'" <<< "$badging"; then
  echo "FAIL: expected the QA APK ($PACKAGE); nothing installed." >&2
  exit 1
fi

devices="$(adb devices)"
online_emulators=()
while read -r candidate state _; do
  if [[ "$candidate" =~ ^emulator-[0-9]+$ && "$state" == device ]]; then
    online_emulators+=("$candidate")
  fi
done <<< "$devices"
serial="${BOLETO_TEST_SERIAL:-}"
if [[ -z "$serial" && "${#online_emulators[@]}" -eq 1 ]]; then
  serial="${online_emulators[0]}"
fi
if [[ -z "$serial" ]] || ! printf '%s\n' "${online_emulators[@]}" | grep -qxF "$serial"; then
  echo 'FAIL: start one Android emulator or set BOLETO_TEST_SERIAL to an online emulator serial. Physical devices are not used.' >&2
  exit 1
fi
qa_adb() { adb -s "$serial" "$@"; }

mkdir -p "$OUT"
remote_prefix="/data/local/tmp/boleto-smoke-$$"
wm_before="$(qa_adb shell wm size | tr -d '\r')"
previous_override="$(sed -nE 's/^Override size: ([0-9]+x[0-9]+)$/\1/p' <<< "$wm_before")"
cleanup() {
  qa_adb shell wm size "${previous_override:-reset}" >/dev/null 2>&1 || true
  qa_adb shell rm -f "${remote_prefix}-window.xml" >/dev/null 2>&1 || true
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
qa_adb shell wm size 1080x1920
qa_adb install -r "$APK"
qa_adb shell am force-stop "$PACKAGE"
log_since="$(qa_adb shell "date '+%m-%d %H:%M:%S.000'" | tr -d '\r')"
qa_adb shell am start -W -n "$ACTIVITY"
sleep 8

assert_alive() {
  local process_id
  process_id="$(qa_adb shell pidof "$PACKAGE" | tr -d '\r' || true)"
  if [ -z "$process_id" ]; then
    echo "FAIL: Boleto Rush exited or crashed"
    qa_adb logcat -d -T "$log_since" -s AndroidRuntime:E ActivityManager:E > "$OUT/crash-log.txt" || true
    cat "$OUT/crash-log.txt"
    exit 1
  fi
  echo "APP_ALIVE_PID=$process_id"
}

capture() {
  local name="$1"
  qa_adb exec-out screencap -p > "$OUT/$name.png"
  test -s "$OUT/$name.png"
}

snapshot_ui() {
  qa_adb shell uiautomator dump "${remote_prefix}-window.xml" >/dev/null || return 1
  qa_adb pull "${remote_prefix}-window.xml" "$OUT/ui.xml" >/dev/null
}

find_button_center() {
  local label="$1"
  if [[ "${2:-}" != snapshot ]]; then
    snapshot_ui || return 1
  fi
  python3 - "$OUT/ui.xml" "$label" "${3:-contains}" <<'PY'
import sys, re, xml.etree.ElementTree as ET
root = ET.parse(sys.argv[1]).getroot()
label = sys.argv[2]
exact = sys.argv[3] == "exact"
for node in root.iter('node'):
    values = (node.get("text", "") or "", node.get("content-desc", "") or "")
    if any(label == value if exact else label in value for value in values):
        bounds = node.get("bounds", "")
        match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
        if match:
            x1, y1, x2, y2 = map(int, match.groups())
            # Compose can expose clipped labels with 0x0 bounds; they cannot be tapped.
            if x2 - x1 < 8 or y2 - y1 < 8:
                continue
            print((x1 + x2)//2, (y1 + y2)//2)
            raise SystemExit(0)
raise SystemExit("UI BUTTON NOT FOUND: " + label)
PY
}

assert_alive
# First-launch Android emulator displays its own immersive-mode confirmation.
# Dismiss it before looking for Compose buttons; this is not an app crash.
qa_adb shell uiautomator dump "${remote_prefix}-window.xml" >/dev/null
qa_adb pull "${remote_prefix}-window.xml" "$OUT/initial-window.xml" >/dev/null
if grep -q 'immersive_cling_title' "$OUT/initial-window.xml"; then
  read -r confirm_x confirm_y < <(python3 - "$OUT/initial-window.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
for node in root.iter('node'):
    if node.get("resource-id") == "android:id/ok":
        match=re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",node.get("bounds",""))
        if match:
            x1,y1,x2,y2=map(int,match.groups())
            print((x1+x2)//2,(y1+y2)//2)
            raise SystemExit
raise SystemExit("Immersive confirmation not found")
PY
  )
  qa_adb shell input tap "$confirm_x" "$confirm_y"
  sleep 2
fi
assert_alive
capture menu
snapshot_ui
if grep -qiE 'DIAGNÓSTICO DO APARELHO|MODO DE TESTES|ANÚNCIO OPCIONAL|qa\.debug|ASSINAR' "$OUT/ui.xml"; then
  echo 'FAIL: main menu exposes testing or non-player controls' >&2
  exit 1
fi

# Since 2.3, the front door to permanent progression is Cofre, not Loja.
# Compose does not expose buttons clipped below the current scroll position.
find_down() {
  local label="$1" attempt center
  for attempt in {1..8}; do
    if center="$(find_button_center "$label" "" "${2:-contains}" 2>/dev/null)"; then
      printf '%s\n' "$center"
      return
    fi
    qa_adb shell input swipe 540 1550 540 570 470 || return 1
    sleep 1
  done
  echo "UI BUTTON NOT FOUND AFTER SCROLLING: $label" >&2
  return 1
}
read -r x y < <(find_button_center 'COFRE •')
qa_adb shell input tap "$x" "$y"
sleep 2
find_button_center 'COFRE DA CARTEIRA' >/dev/null
find_down 'ÍMÃ MAGNÉTICO' >/dev/null
find_down 'MELHORAR ÍMÃ' >/dev/null
capture store
read -r x y < <(find_down 'VOLTAR AO MENU')
qa_adb shell input tap "$x" "$y"
sleep 1

# Confirm vibration preference is interactive and can be restored for the tester.
vibration_before='VIBRAÇÃO: LIGADA'
vibration_other='VIBRAÇÃO: DESLIGADA'
if ! find_button_center "$vibration_before" >/dev/null 2>&1; then
  vibration_before='VIBRAÇÃO: DESLIGADA'
  vibration_other='VIBRAÇÃO: LIGADA'
fi
read -r x y < <(find_button_center "$vibration_before")
qa_adb shell input tap "$x" "$y"
sleep 1
read -r x y < <(find_button_center "$vibration_other")
qa_adb shell input tap "$x" "$y"
sleep 1
find_button_center "$vibration_before" >/dev/null

# The main menu offers only player-facing actions; privacy remains accessible.
find_down 'POLÍTICA DE PRIVACIDADE' >/dev/null
qa_adb shell input swipe 540 690 540 1470 450
sleep 1
read -r x y < <(find_button_center 'CENÁRIO: CENTRO')
qa_adb shell input tap "$x" "$y"
sleep 1
find_button_center 'CENÁRIO: ORLA' >/dev/null
capture menu-orla
find_button_center 'JOGAR AGORA' >/dev/null

# Capture an authentic tutorial screen directly from the current app build.
read -r x y < <(find_button_center 'COMO JOGAR')
qa_adb shell input tap "$x" "$y"
sleep 2
assert_alive
capture instructions
read -r x y < <(find_button_center 'TREINAR CONTROLES')
qa_adb shell input tap "$x" "$y"
sleep 2
assert_alive
capture tutorial-step1
find_button_center 'TREINO RÁPIDO' >/dev/null
# Move right to collect the tutorial coin, then left to reach the shield.
qa_adb shell input swipe 540 1050 865 1050 350
sleep 1
find_button_center 'TREINO RÁPIDO • 2/3' >/dev/null
find_button_center 'Pegue o escudo à esquerda' snapshot exact >/dev/null
if find_button_center 'PULAR TREINO' snapshot exact >/dev/null 2>&1 ||
   find_button_center 'COMEÇAR PARTIDA!' snapshot exact >/dev/null 2>&1; then
  echo 'FAIL: Tutorial 2/3 contains an extra button' >&2
  exit 1
fi
capture tutorial-step2
qa_adb shell input swipe 865 1050 210 1050 400
sleep 1
find_button_center 'TREINO RÁPIDO • 3/3' >/dev/null
find_button_center 'Tudo pronto!' snapshot exact >/dev/null
if find_button_center 'PULAR TREINO' snapshot exact >/dev/null 2>&1; then
  echo 'FAIL: Tutorial 3/3 contains an extra skip button' >&2
  exit 1
fi
capture tutorial-complete
read -r x y < <(find_button_center 'COMEÇAR PARTIDA!' snapshot exact)
qa_adb shell input tap "$x" "$y"
sleep 3
assert_alive
capture gameplay-orla

# No ads should interrupt a live round; a defeat may offer optional revive.
# Capture and query one UI snapshot per iteration so labels use the same frame.
round_deadline=$((SECONDS + 125))
reached_results=false
while (( SECONDS < round_deadline )); do
  if snapshot_ui; then
    if find_button_center 'JOGAR DE NOVO' snapshot >/dev/null 2>&1; then
      reached_results=true
      break
    elif find_button_center 'CONTINUAR SEM ANÚNCIO' snapshot >/dev/null 2>&1; then
      capture unexpected-stage-offer
      echo 'FAIL: an ad prompt interrupted a chapter in progress' >&2
      exit 1
    elif read -r x y < <(find_button_center 'NÃO, ENCERRAR PARTIDA' snapshot 2>/dev/null); then
      qa_adb shell input tap "$x" "$y"
      echo 'REVIVE_OFFER_DECLINED'
    fi
  fi
  assert_alive
  sleep 3
done
if [[ "$reached_results" != true ]]; then
  capture round-timeout
  echo 'FAIL: the Classic round did not reach its result before the timeout' >&2
  exit 1
fi
assert_alive
capture results

# Start a Marathon from the actual result screen. Do not reset app data,
# modify gameplay, force-stop, or finish the debug run by watching an ad.
read -r x y < <(find_down 'MENU' exact)
qa_adb shell input tap "$x" "$y"
sleep 1
read -r x y < <(find_button_center 'CENÁRIO: ORLA')
qa_adb shell input tap "$x" "$y"
sleep 1
find_button_center 'CENÁRIO: FEIRA NOTURNA' >/dev/null
capture menu-feira-noturna
read -r x y < <(find_button_center 'MODO: CLÁSSICO')
qa_adb shell input tap "$x" "$y"
sleep 1
find_button_center 'MODO: MARATONA  (90s)' >/dev/null
capture marathon-menu
read -r x y < <(find_button_center 'JOGAR AGORA')
qa_adb shell input tap "$x" "$y"
sleep 2

hud_seconds() {
  python3 - "$OUT/ui.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
root = ET.parse(sys.argv[1]).getroot()
values = {int(m[1]) for n in root.iter("node")
          if (m := re.fullmatch(r"([0-9]+)s", n.get("text", "")))}
if len(values) != 1:
    raise SystemExit(f"Cannot identify exactly one countdown in HUD: {sorted(values)}")
print(values.pop())
PY
}

read -r x y < <(find_button_center 'PAUSAR')
qa_adb shell input tap "$x" "$y"
sleep 1
find_button_center 'CONTINUAR' "" exact >/dev/null
paused_before="$(hud_seconds)"
if (( paused_before < 70 || paused_before > 90 )); then
  echo "FAIL: selected Marathon but paused countdown was ${paused_before}s" >&2
  exit 1
fi
capture marathon-paused
sleep 5
read -r x y < <(find_button_center 'CONTINUAR' "" exact)
paused_after="$(hud_seconds)"
if (( paused_after != paused_before )); then
  echo "FAIL: countdown advanced while manually paused: $paused_before -> $paused_after" >&2
  exit 1
fi
echo "MARATHON_MANUAL_PAUSE_STABLE=${paused_before}s"
qa_adb shell input tap "$x" "$y"
sleep 4
find_button_center 'PAUSAR' >/dev/null
running_before_home="$(hud_seconds)"
if (( running_before_home >= paused_after )); then
  echo "FAIL: countdown did not advance after resuming: $paused_after -> $running_before_home" >&2
  exit 1
fi
echo "MARATHON_MANUAL_RESUME=${paused_after}s->${running_before_home}s"

# Move the actual Android activity to background and then re-open the
# same task. Returning should require explicit resume, not silently play.
qa_adb shell input keyevent KEYCODE_HOME
sleep 6
snapshot_ui
if grep -qF "package=\"$PACKAGE\"" "$OUT/ui.xml"; then
  echo "FAIL: app still foreground after Android Home" >&2
  exit 1
fi
qa_adb shell am start -W -f 0x10020000 -n "$ACTIVITY"
sleep 2
read -r x y < <(find_button_center 'CONTINUAR' "" exact)
background_return="$(hud_seconds)"
background_delta=$((running_before_home - background_return))
# Capture-to-Home UI latency may contribute a few seconds; the six-second
# background wait itself must not advance the round.
if (( background_delta < 0 || background_delta > 3 )); then
  echo "FAIL: background countdown changed beyond capture tolerance: $running_before_home -> $background_return" >&2
  exit 1
fi
capture marathon-background-return-paused
echo "MARATHON_BACKGROUND_RETURN_PAUSED=${background_return}s"

qa_adb shell input tap "$x" "$y"
sleep 4
find_button_center 'PAUSAR' >/dev/null
resumed_after_home="$(hud_seconds)"
if (( resumed_after_home >= background_return )); then
  echo "FAIL: countdown did not advance after explicit foreground resume" >&2
  exit 1
fi
capture marathon-resumed
echo "MARATHON_BACKGROUND_RESUME=${background_return}s->${resumed_after_home}s"
assert_alive

qa_adb logcat -d -T "$log_since" -s AndroidRuntime:E > "$OUT/crash-log.txt" || true
if grep -qF "Process: $PACKAGE, PID:" "$OUT/crash-log.txt"; then
  cat "$OUT/crash-log.txt"
  exit 1
fi
echo "SMOKE PASSED: player menu, Orla and Feira Noturna, clean tutorial 2/3 and 3/3, Classic results without mid-round advertising, Marathon pause/resume, no AndroidRuntime crashes — APK=$APK"
