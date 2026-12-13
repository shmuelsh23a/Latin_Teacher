#!/usr/bin/env bash
# Drives the app on a phone or an emulator by adb. Run it with bash:
#
#   bash .claude/skills/verify/device.sh smoke [debug|release]
#       installs the APK that Gradle built, starts it, walks the four tabs, looks a word up in the
#       dictionary, opens a lesson and leaves it, and reads the crash log. Exit 0 when all of it held,
#       1 when a check failed, 2 when it could not run.
#
#   bash .claude/skills/verify/device.sh ui [FILTER]      what is on screen, each thing with where to tap it
#   bash .claude/skills/verify/device.sh texts            every text the app shows, one to a line
#   bash .claude/skills/verify/device.sh has TEXT         exit 0 if the app shows TEXT
#   bash .claude/skills/verify/device.sh wait_for TEXT [SECONDS]
#   bash .claude/skills/verify/device.sh tapt [-x] TEXT [N]   tap what says TEXT (-x: says exactly TEXT)
#   bash .claude/skills/verify/device.sh tap X Y | back | swipe_up | front | shot FILE.png
#       the helpers, to go on to the screen a change touched. (In one bash shell, "source" gives them
#       as functions.)
#
# It never clears the app's data and never uninstalls: on the owner's phone that is their progress.
# The smoke test gives no answer in the lesson it opens, so it leaves the progress as it found it.
# has, wait_for, texts and tapt see only what the app itself shows: never the home screen, the keyboard
# or a system dialog. So a tap aimed at a text cannot land in another app.

PKG=org.latinteacher.app
# In Git Bash the root is given as C:/..., because adb and aapt2 are Windows programs and the line after
# this one stops Git Bash from translating paths for them.
VERIFY_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && { pwd -W 2>/dev/null || pwd; })"
export MSYS_NO_PATHCONV=1   # Git Bash would otherwise rewrite /sdcard/... into a Windows path

_sdk() {
  local d
  for d in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}"; do
    if [ -n "$d" ] && [ -d "$d" ]; then echo "$d"; return 0; fi
  done
  d=$(sed -n 's/^sdk\.dir=//p' "$VERIFY_ROOT/local.properties" 2>/dev/null | tr -d '\r' | sed 's/\\\\/\//g; s/\\:/:/g')
  if [ -n "$d" ] && [ -d "$d" ]; then echo "$d"; return 0; fi
  return 1
}
_tool() {  # _tool NAME DIR...: the first of DIR/NAME or DIR/NAME.exe that exists
  local name=$1 d; shift
  for d in "$@"; do
    if [ -f "$d/$name" ]; then echo "$d/$name"; return 0; fi
    if [ -f "$d/$name.exe" ]; then echo "$d/$name.exe"; return 0; fi
  done
  return 1
}

SDK=$(_sdk) || SDK=
ADB=$(command -v adb 2>/dev/null) || ADB=$(_tool adb "$SDK/platform-tools") || ADB=
if [ -z "$SDK" ] && [ -n "$ADB" ]; then   # adb on the PATH and no SDK named: it is two folders up
  SDK=$(dirname "$(dirname "$ADB")"); [ -d "$SDK/build-tools" ] || SDK=
fi
PY=$(command -v py 2>/dev/null || command -v python3 2>/dev/null || command -v python 2>/dev/null) || PY=

a() { "$ADB" "$@" </dev/null; }
_ready() {
  if [ -z "$ADB" ]; then echo "STOP: adb was not found (PATH, ANDROID_HOME, or sdk.dir in local.properties)." >&2; return 2; fi
  if [ -z "$PY" ]; then echo "STOP: Python was not found (py, python3 or python)." >&2; return 2; fi
}

# Reads the screen's list of things from stdin. Arguments: MODE PACKAGE ...
#   list [FILTER]      one line for each thing that has a text, a description or can be pressed
#   texts              every text and description the app shows
#   find TEXT N EXACT  where to tap the N-th thing of the app whose text or description holds TEXT;
#                      things that are exactly TEXT come first, and with EXACT only they count
_UI_PY='
import sys, re, xml.etree.ElementTree as ET
sys.stdout.reconfigure(encoding="utf8")
data = sys.stdin.buffer.read()
try:
    root = ET.fromstring(data)
except ET.ParseError:
    sys.exit(3)
mode, pkg, args = sys.argv[1], sys.argv[2], sys.argv[3:]
everything = [n for n in root.iter("node") if n.get("package") != "com.android.systemui"]
ours = [n for n in everything if n.get("package") == pkg]
def centre(n):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
    return (x1 + x2) // 2, (y1 + y2) // 2, x2 - x1, y2 - y1
if mode == "texts":
    for n in ours:
        for s in (n.get("text"), n.get("content-desc")):
            if s: print(s.replace("\n", " "))
elif mode == "find":
    want, nth, exact = args[0].lower(), int(args[1]), bool(args[2])
    hits = []
    for n in ours:
        t, d = (n.get("text") or "").lower(), (n.get("content-desc") or "").lower()
        if want in (t, d): hits.append((0, len(hits), centre(n)))
        elif not exact and (want in t or want in d): hits.append((1, len(hits), centre(n)))
    hits.sort()
    if nth < len(hits): print(hits[nth][2][0], hits[nth][2][1])
else:
    flt = args[0].lower() if args else None
    for n in everything:
        t, d = n.get("text") or "", n.get("content-desc") or ""
        click = n.get("clickable") == "true"
        if not (t or d or click): continue
        x, y, w, h = centre(n)
        flags = "".join(c for c, k in (("C", "clickable"), ("S", "selected"), ("K", "checked"), ("F", "focused")) if n.get(k) == "true")
        if n.get("enabled") == "false": flags += "x"
        line = f"[{x:4},{y:4}] {w:4}x{h:<4} {flags:4} {t[:110]!r}" + (f" desc={d[:80]!r}" if d else "")
        if n.get("package") != pkg: line += "  (not the app: " + (n.get("package") or "?") + ")"
        if flt is None or flt in line.lower(): print(line)
'
# The list is written on the device, read and removed in one go: a dump that fails (it can, while
# something on screen is moving) then gives nothing, not the list of an earlier screen, and no file
# is left in the device's storage.
_UIFILE=/sdcard/cicero-verify-ui.xml
_dump() { a exec-out "rm -f $_UIFILE; uiautomator dump $_UIFILE >/dev/null 2>&1; cat $_UIFILE 2>/dev/null; rm -f $_UIFILE"; }

ui()    { _dump | "$PY" -c "$_UI_PY" list "$PKG" "$@"; }
texts() { _dump | "$PY" -c "$_UI_PY" texts "$PKG" | tr -d '\r'; }
has()   { texts | grep -qiF -- "$1"; }
_line() { texts | grep -qE -- "$1"; }                       # _line REGEX: a whole text of the app matches
_wait() {                                                   # _wait SECONDS command...: until it holds
  local end=$(( $(date +%s) + $1 )); shift
  until "$@"; do [ "$(date +%s)" -ge "$end" ] && return 1; sleep 0.5; done
}
wait_for() { _wait "${2:-10}" has "$1"; }
tap()  { a shell input tap "$1" "$2"; }
tapt() {
  local exact=; if [ "${1:-}" = -x ]; then exact=x; shift; fi
  local xy; xy=$(_dump | "$PY" -c "$_UI_PY" find "$PKG" "$1" "${2:-0}" "$exact" | tr -d '\r')
  if [ -z "$xy" ]; then echo "the app does not show: $1" >&2; return 1; fi
  # shellcheck disable=SC2086
  a shell input tap $xy
}
front() { a shell dumpsys window | tr -d '\r' | grep -q "mCurrentFocus=.*$PKG/"; }   # is the app in front?
back()  { a shell input keyevent 4; }
swipe_up() {   # moves the content up by a third of the screen
  local wh w h; wh=$(a shell wm size | tr -d '\r' | sed -n 's/.*: \([0-9]*x[0-9]*\)$/\1/p' | tail -1)
  w=${wh%x*}; h=${wh#*x}
  a shell input swipe $((w / 2)) $((h * 7 / 10)) $((w / 2)) $((h * 4 / 10)) 300
}
shot() { "$ADB" exec-out screencap -p </dev/null > "$1"; echo "$1"; }

# ---- the smoke test -------------------------------------------------------------------------------

_fails=0
_ok()   { echo "  ok    $*"; }
_fail() { echo "  FAIL  $*"; _fails=$((_fails + 1)); }
_step() {   # _step "what is expected" command...
  local what=$1; shift
  if "$@"; then _ok "$what"; else _fail "$what"; return 1; fi
}
_go() {     # _go [-x] TEXT "what is expected" TEXT-TO-WAIT-FOR: tap, then wait for what the tap should bring
  local x=; if [ "$1" = -x ]; then x=-x; shift; fi
  if tapt $x "$1" >/dev/null 2>&1; then _step "$2" wait_for "$3" 5
  else _fail "$2 ('$1' is not there to be tapped)"; return 1
  fi
}
_need_front() {
  front && return 0
  _fail "the app is not in front: it has stopped, something lies over it, or the device is locked. Nothing more is tapped"
  return 1
}
_lesson_shown() { wait_for "Leave the lesson" 8 && [ "$(texts | grep -c .)" -ge 3 ]; }

# The walk through the app. It returns at once when the app is no longer in front, so that no tap or
# key can reach the home screen or another app.
_walk() {
  _need_front || return
  _step "Learn: the path is shown" wait_for "Cicero" 20   # a first start copies the course, which takes seconds
  _step "the tab 'Learn' is there" _line '^Learn$'
  _step "the tab 'Practise' is there" _line '^Practise( · [0-9]+)?$'
  _step "the tab 'Read' is there" _line '^Read$'
  _step "the tab 'Reference' is there" _line '^Reference$'

  # The other tabs, each with something only it shows.
  _need_front || return
  _go "Practise" "Practise: the review is shown" "Review"
  _go -x "Read" "Read: the passages are listed" "The Vulgate"

  # The course is read: a word looked up in the dictionary.
  _need_front || return
  _go -x "Reference" "Reference: grammar, tables and dictionary" "Tables"
  if tapt -x "Dictionary" >/dev/null 2>&1; then
    _step "the dictionary counts its words" _wait 5 _line '^[0-9]+ words$'
  else
    _fail "the dictionary is not there to be opened"
  fi
  if tapt -x "Search" >/dev/null 2>&1 && sleep 0.8 && front; then
    a shell input text puella
    _step "the dictionary finds puella, 'girl'" _wait 5 _line '^girl$'
  else
    _fail "the dictionary's search field could not be reached"
  fi
  _need_front || return
  _line '^Learn$' || back      # the keyboard may cover the tabs
  sleep 0.5

  # A lesson is built and shown, then left without an answer.
  _need_front || return
  tapt -x "Learn" >/dev/null 2>&1; sleep 1
  has "First declension; the verb sum" || { front && swipe_up; sleep 1; }   # a small screen may hold it lower down
  _go "First declension; the verb sum" "unit 1 is on the path and opens" "Learn the grammar" || return
  # "Start" on a lesson not yet done, "Practise again" on one that is: either opens a lesson
  if tapt -x "Start" >/dev/null 2>&1 || tapt -x "Practise again" >/dev/null 2>&1; then
    # every exercise has the button described "Leave the lesson"; not every one has "Check"
    if _step "a lesson shows an exercise" _lesson_shown; then
      _need_front || return
      back
      if _step "Back asks before leaving" wait_for "Leave now?" 5; then
        tapt -x "Leave" >/dev/null 2>&1
        _step "leaving goes back to the unit" wait_for "Learn the grammar" 5
      fi
    fi
  else
    _fail "unit 1 offers no lesson to start"
  fi
  has "Learn the grammar" && front && back   # from the unit to the path
  return 0
}

smoke() {
  local kind=${1:-debug} rel apk started; started=$(date +%s); _fails=0
  case "$kind" in
    debug)   rel=app/build/outputs/apk/debug/app-debug.apk ;;
    release) rel=app/build/outputs/apk/release/app-release.apk ;;
    *) echo "usage: device.sh smoke [debug|release]" >&2; return 2 ;;
  esac
  apk="$VERIFY_ROOT/$rel"
  _ready || return 2
  if [ ! -f "$apk" ]; then
    echo "STOP: $rel is not built." >&2
    [ "$kind" = release ] && echo "      Build it with: ./gradlew :app:assembleRelease -PdebugSigned" >&2
    [ "$kind" = debug ] && echo "      Build it with: ./gradlew :app:assembleDebug" >&2
    return 2
  fi
  # A build older than the code it is meant to show proves nothing about the change.
  local newer
  newer=$(cd "$VERIFY_ROOT" && find app/src/main app/packs app/build.gradle.kts app/proguard-rules.pro build.gradle.kts \
            settings.gradle.kts gradle.properties -newer "$rel" -type f 2>/dev/null | head -3)
  if [ -n "$newer" ]; then
    echo "STOP: $rel is older than what it is built from ($(echo $newer) ...). Build again." >&2
    return 2
  fi

  # 1. One device, and what kind it is: a report must say "emulator" when it was one.
  local devices count
  if [ -n "${ANDROID_SERIAL:-}" ]; then
    if [ "$(a get-state 2>/dev/null | tr -d '\r')" != device ]; then
      echo "STOP: the device named in ANDROID_SERIAL does not answer." >&2; return 2
    fi
  else
    devices=$(a devices | tr -d '\r' | awk 'NR > 1 && $2 == "device" { print $1 }')
    count=$(printf '%s\n' "$devices" | grep -c . || true)
    if [ "$count" -eq 0 ]; then
      echo "STOP: no device. Connect a phone in developer mode, or start the emulator (docs/HANDOFF.md, section 3)." >&2
      return 2
    elif [ "$count" -gt 1 ]; then
      echo "STOP: $count devices. Choose one: export ANDROID_SERIAL=<one of: $(echo $devices)>" >&2; return 2
    fi
    local -x ANDROID_SERIAL=$devices   # for this run only, also when the script was sourced
  fi
  local model release hardware traits what
  traits=$(a shell getprop ro.build.characteristics | tr -d '\r')
  model=$(a shell getprop ro.product.model | tr -d '\r')
  release=$(a shell getprop ro.build.version.release | tr -d '\r')
  hardware=$(a shell getprop ro.hardware | tr -d '\r')
  if [ -z "$model" ] || [ -z "$release" ]; then
    echo "STOP: the device does not say what it is. Nothing was installed." >&2; return 2
  fi
  # "a PHONE" is said only when nothing marks an emulator.
  if [ "$(a shell getprop ro.kernel.qemu | tr -d '\r')" = 1 ] || [ "$(a shell getprop ro.boot.qemu | tr -d '\r')" = 1 ] \
     || [ "$hardware" = ranchu ] || [ "$hardware" = goldfish ] || [ "${traits#*emulator}" != "$traits" ] \
     || [ "${ANDROID_SERIAL#emulator-}" != "$ANDROID_SERIAL" ]; then
    what="an EMULATOR"
  else
    what="a PHONE"
  fi
  if ! a shell dumpsys power | tr -d '\r' | grep -q "mWakefulness=Awake"; then
    echo "STOP: the screen of the device is off. Wake it and unlock it. Nothing was installed." >&2; return 2
  fi
  echo "Device: $what ($model, Android $release). Build: $kind."

  # 2. Offline only: the package asks for no permission but the one of its own that androidx adds.
  local aapt perms foreign
  aapt=$(ls -d "$SDK"/build-tools/*/ 2>/dev/null | sort -V | tail -1)
  aapt=$(_tool aapt2 "${aapt%/}") || aapt=
  if [ -n "$aapt" ]; then
    perms=$("$aapt" dump permissions "$apk" 2>&1 | tr -d '\r')
    foreign=$(printf '%s\n' "$perms" | sed -n "s/^uses-permission[^:]*: name='\([^']*\)'.*/\1/p" | grep -v "^$PKG\." || true)
    if ! printf '%s\n' "$perms" | grep -q "^package: $PKG\$"; then
      _fail "the permissions could not be read: $(printf '%s' "$perms" | tail -1)"
    elif [ -z "$foreign" ]; then _ok "the package asks for no permission but its own"
    else _fail "the package asks for: $(echo $foreign)"
    fi
  else
    _fail "aapt2 was not found in the SDK's build-tools, so the permissions were not read"
  fi

  # 3. Install over what is there. Never uninstall: that would delete the progress.
  local out pid
  out=$("$ADB" install -r "$apk" 2>&1 </dev/null | tr -d '\r' | tail -3)
  if printf '%s' "$out" | grep -q "Success"; then
    _ok "installed $(a shell dumpsys package $PKG | tr -d '\r' | sed -n 's/^ *versionName=//p' | head -1)"
  else
    _fail "install: $out"
    echo "STOP: the build is not on the device. If the signature differs from the installed app, ask the owner: only uninstalling mends that, and it deletes their progress." >&2
    return 1
  fi

  # 4. Start it cold. Until 1.0-rc18 this ended a lesson that was open on the device. Since 1.0-rc19 a lesson
  # half done is kept on the device and comes back at this start: see below.
  a logcat -c
  a shell am force-stop $PKG
  out=$(a shell am start -W -n $PKG/.MainActivity | tr -d '\r')
  if printf '%s' "$out" | grep -q "Status: ok"; then
    _ok "started; first picture after $(printf '%s' "$out" | sed -n 's/^TotalTime: //p') ms"
  else
    _fail "start: $(printf '%s' "$out" | tail -2 | tr '\n' ' ')"
  fi

  # A lesson half done has come back: the walk would have to leave it, and it is not this script's to leave.
  # On a phone it is the owner's lesson. Nothing more is sent; the lesson is on the screen as it was.
  local shown end=$(( $(date +%s) + 20 ))
  while [ "$(date +%s)" -lt "$end" ]; do
    shown=$(texts)
    if printf '%s\n' "$shown" | grep -qxF "Leave the lesson"; then
      echo "STOP: a lesson half done is on the screen, kept from before this run. The smoke test leaves it alone." >&2
      echo "      Finish it or leave it on the device (on the owner's phone: ask the owner), then run this again." >&2
      return 2
    fi
    printf '%s\n' "$shown" | grep -qxF "Cicero" && break
    sleep 1
  done

  # 5. to 7. The walk.
  _walk

  # 8. Still alive, and nothing in the crash log.
  pid=$(a shell pidof $PKG | tr -d '\r')
  _step "the app is still running" test -n "$pid"
  out=$(a logcat -d -b crash | tr -d '\r' | grep -F "$PKG" | head -5)
  if [ -z "$out" ]; then _ok "the crash log is empty"; else _fail "the crash log names the app:"; printf '%s\n' "$out"; fi
  # what shrinking breaks shows as a class or method not found; other apps' lines are left out
  if [ -n "$pid" ]; then
    out=$(a logcat -d --pid="$pid" | tr -d '\r' | grep -E "ClassNotFoundException|NoClassDefFoundError|NoSuchMethodError|NoSuchFieldError" | head -5)
    if [ -z "$out" ]; then _ok "no class or method was missing"; else _fail "a class or method was missing:"; printf '%s\n' "$out"; fi
  else
    _fail "the app's log was not read: the app is not running"
  fi

  local took=$(( $(date +%s) - started ))
  if [ "$_fails" -eq 0 ]; then
    echo "SMOKE PASSED on $what ($model, Android $release), $kind build, in $took s."
  else
    echo "SMOKE FAILED: $_fails of its checks, on $what ($model, Android $release), $kind build, in $took s."
    return 1
  fi
}

# Run only when executed, not when sourced.
if [ "${BASH_SOURCE[0]}" = "$0" ]; then
  case "${1:-}" in
    smoke) shift; smoke "$@" ;;
    ui|texts|has|wait_for|tap|tapt|back|swipe_up|front|shot)
      _ready || exit 2
      # exit 1 from "has" must mean "the app does not show it", never "no device answered"
      if [ "$(a get-state 2>/dev/null | tr -d '\r')" != device ]; then
        echo "STOP: no device answers, or there are several (then: export ANDROID_SERIAL=...)." >&2; exit 2
      fi
      "$@" ;;
    *) sed -n '2,21p' "$0" | sed 's/^# \{0,1\}//'; exit 2 ;;
  esac
fi
