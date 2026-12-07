#!/usr/bin/env bash
# PostToolUse (Edit|Write): a syntax check of the file just written, for the kinds that have a fast one.
# Python is compiled; XML (strings.xml, the manifest) and JSON (the curriculum, the module list) are parsed;
# a shell script (the verify skill's device.sh, this hook) is read by bash without being run.
# Kotlin has no check that runs in seconds: the Gradle tests are its check.
input=$(cat)
file=$(printf '%s' "$input" | sed -n 's/.*"file_path"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | sed 's/\\\\/\\/g')
[ -f "$file" ] || exit 0
PY=$(command -v py || command -v python3 || command -v python) || exit 0
case "$file" in
  *.py)
    out=$("$PY" -m py_compile "$file" 2>&1) || { echo "Python syntax error in $file:" >&2; echo "$out" >&2; exit 2; }
    ;;
  *.xml)
    out=$("$PY" -c 'import sys, xml.dom.minidom; xml.dom.minidom.parse(sys.argv[1])' "$file" 2>&1) || {
      echo "XML does not parse: $file" >&2; echo "$out" | tail -1 >&2; exit 2; }
    ;;
  *.sh)
    out=$(bash -n "$file" 2>&1) || { echo "Shell syntax error in $file:" >&2; echo "$out" >&2; exit 2; }
    ;;
  *.json)
    out=$("$PY" -c 'import sys, json; json.load(open(sys.argv[1], encoding="utf8"))' "$file" 2>&1) || {
      echo "JSON does not parse: $file" >&2; echo "$out" | tail -1 >&2; exit 2; }
    ;;
esac
exit 0
