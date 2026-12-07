#!/usr/bin/env bash
# Liest build.log und zeigt Compiler-/Gradle-Fehler als Annotationen und im Job-Summary.
LOG="${1:-build.log}"
SUMMARY="${GITHUB_STEP_SUMMARY:-/dev/null}"
ROOT="${GITHUB_WORKSPACE:-$(pwd)}"

[ -f "$LOG" ] || { echo "Kein $LOG gefunden"; exit 0; }

# --- Annotationen: eine pro Compiler-Fehler bzw. -Warnung (mit Datei und Zeile)
errors=0
warnings=0
while IFS= read -r line; do
  if [[ $line =~ ^(.*\.java):([0-9]+):\ (error|warning):\ (.*)$ ]]; then
    file="${BASH_REMATCH[1]#"$ROOT"/}"
    num="${BASH_REMATCH[2]}"
    kind="${BASH_REMATCH[3]}"
    msg="${BASH_REMATCH[4]}"
    if [ "$kind" = "error" ]; then
      echo "::error file=$file,line=$num,title=Compile error::$msg"
      errors=$((errors + 1))
    else
      echo "::warning file=$file,line=$num,title=Compiler warning::$msg"
      warnings=$((warnings + 1))
    fi
  fi
done < <(sort -u "$LOG" | grep -E '\.java:[0-9]+: (error|warning):')

# --- Job-Summary (Zusammenfassung-Seite des Runs)
{
  echo "## Build-Bericht"
  echo
  echo "**$errors Fehler, $warnings Warnungen** (Compiler)"
  echo

  if [ "$errors" -gt 0 ]; then
    echo "### Compiler-Fehler"
    echo '```'
    grep -E -A5 '\.java:[0-9]+: error:' "$LOG" | sed "s|$ROOT/||g" | grep -v '^--$'
    echo '```'
    echo
  fi

  if grep -q 'What went wrong' "$LOG"; then
    echo "### Gradle: What went wrong"
    echo '```'
    sed -n '/What went wrong/,/^\* Try:/p' "$LOG" | sed '$d' | sed "s|$ROOT/||g"
    echo '```'
    echo
  fi

  if [ "$warnings" -gt 0 ]; then
    echo "<details><summary>Warnungen ($warnings)</summary>"
    echo
    echo '```'
    grep -E -A1 '\.java:[0-9]+: warning:' "$LOG" | sed "s|$ROOT/||g" | grep -v '^--$'
    echo '```'
    echo "</details>"
  fi
} >> "$SUMMARY"
