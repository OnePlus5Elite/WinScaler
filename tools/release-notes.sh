#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-dev}"
VERSION="${2:-}"
APK_VERSION="${VERSION#v}"
PREV="${3:-}"
OUT="${4:-}"
BODY_ONLY="${RELEASE_NOTES_BODY_ONLY:-0}"

if [ -n "$OUT" ]; then
  exec > "$OUT"
fi

git rev-parse --is-inside-work-tree >/dev/null 2>&1 || {
  if [ "$BODY_ONLY" != "1" ]; then
    printf '# WinScaler %s\n\nОбновление WinScaler.\n' "$VERSION"
  else
    printf '## Что нового\n- Обновление WinScaler.\n'
  fi
  exit 0
}

if [ -n "$PREV" ] && git rev-parse -q --verify "refs/tags/$PREV" >/dev/null; then
  RANGE="$PREV..HEAD"
  SINCE="с прошлой сборки"
else
  RANGE="HEAD"
  SINCE="в текущей ветке"
fi

if [ "$RANGE" = "HEAD" ]; then
  LOG="$(git log --no-merges --pretty=format:'%s' -n 30 HEAD || true)"
  CURATED="$(git log --no-merges --pretty=format:'%B' -n 30 HEAD | grep -E '^\[(new|fix|perf|ui|issues)\] ' || true)"
else
  LOG="$(git log --no-merges --pretty=format:'%s' "$RANGE" || true)"
  CURATED="$(git log --no-merges --pretty=format:'%B' "$RANGE" | grep -E '^\[(new|fix|perf|ui|issues)\] ' || true)"
fi

clean_subject() {
  sed -E 's/^(feat|fix|hotfix|perf|refactor|style|ui|docs|test|build|ci|chore|revert)(\([^)]*\))?!?:[[:space:]]*//I; s/[[:space:]]+$//' \
    | sed -E 's/^([a-z])/\U\1/'
}

section() {
  local title="$1" pattern="$2" body
  body="$(printf '%s\n' "$LOG" | grep -Ei "$pattern" | clean_subject | awk 'NF && !seen[$0]++' || true)"
  if [ -n "$body" ]; then
    printf '## %s\n' "$title"
    printf '%s\n' "$body" | sed 's/^/- /'
    printf '\n'
  fi
}

other_section() {
  local body
  body="$(printf '%s\n' "$LOG" \
    | grep -Eiv '^(feat|fix|hotfix|perf|refactor|style|ui|docs|test|build|ci|chore|revert)(\([^)]*\))?!?:' \
    | grep -Eiv 'readme|docs?/|\btypo\b|attribution|\brename\b' \
    | clean_subject | awk 'NF && !seen[$0]++' || true)"
  if [ -n "$body" ]; then
    printf '## Прочее\n'
    printf '%s\n' "$body" | sed 's/^/- /'
    printf '\n'
  fi
}

if [ "$BODY_ONLY" != "1" ]; then
  printf '# WinScaler %s\n\n' "$VERSION"
  if [ "$MODE" = "dev" ]; then
    printf '> **Тестовая сборка.** Она может быть нестабильной и предназначена для проверки изменений.\n\n'
    printf 'Изменения %s.\n\n' "$SINCE"
  else
    printf '> Изменения с прошлого стабильного выпуска.\n\n'
  fi
fi

curated_section() {
  local title="$1" tag="$2" body
  body="$(printf '%s\n' "$CURATED" | sed -n "s/^\[$tag\] //p" | awk 'NF && !seen[$0]++')"
  if [ -n "$body" ]; then
    printf '## %s\n' "$title"
    printf '%s\n' "$body" | sed 's/^/- /'
    printf '\n'
  fi
}

if [ -n "$CURATED" ]; then
  curated_section "Что нового" new
  curated_section "Исправлено" fix
  curated_section "Производительность" perf
  curated_section "Интерфейс" ui
  curated_section "Известные проблемы" issues
  if ! printf '%s\n' "$CURATED" | grep -Eq '^\[(new|fix|perf|ui)\] '; then
    printf '## Что нового\n- Внутренние улучшения и исправления.\n\n'
  fi
else
  section "Что нового" '^feat(\([^)]*\))?!?:'
  section "Исправлено" '^(fix|hotfix)(\([^)]*\))?!?:'
  section "Производительность" '^perf(\([^)]*\))?!?:'
  section "Интерфейс" '^(style|ui)(\([^)]*\))?!?:'
  other_section
  if ! printf '%s\n' "$LOG" | grep -Eiq '^(feat|fix|hotfix|perf|style|ui)(\([^)]*\))?!?:'; then
    printf '## Что нового\n- Внутренние улучшения и исправления.\n\n'
  fi
fi

if [ "$BODY_ONLY" != "1" ]; then
  if [ "$MODE" = "dev" ] && ! printf '%s\n' "$CURATED" | grep -q '^\[issues\] '; then
    printf '## Известные проблемы\n'
    printf -- '- Тестовая сборка может работать нестабильно на отдельных играх и устройствах.\n'
    printf -- '- Если меню или HUD мешают игре, переключите стиль HUD или вернитесь на стабильный выпуск.\n\n'
  fi

  printf '## Как установить\n'
  printf 'Скачайте `WinScaler-standard-%s.apk` и установите поверх WinScaler той же версии. ' "$APK_VERSION"
  printf 'Приложение обновится на месте, данные сохранятся.\n\n'
  printf '### English (short)\n'
  if [ "$MODE" = "dev" ]; then
    printf 'Test build. It may be unstable. Changes since the previous build are listed above. '
  else
    printf 'Stable build. Changes since the previous stable release are listed above. '
  fi
  printf 'Download `WinScaler-standard-%s.apk` and install it over the same WinScaler variant; it updates in place.\n' "$APK_VERSION"
fi
