#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-dev}"
VERSION="${2:-}"
APK_VERSION="${VERSION#v}"
PREV="${3:-}"
OUT="${4:-}"
BODY_ONLY="${RELEASE_NOTES_BODY_ONLY:-0}"
REPO="${GITHUB_REPOSITORY:-}"
RELEASE_TAG="$VERSION"
case "$RELEASE_TAG" in
  v*) ;;
  *) RELEASE_TAG="v$RELEASE_TAG" ;;
esac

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
  body="$(printf '%s\n' "$CURATED" | sed -n "s/^\[$tag\] //p" | sed 's/</\&lt;/g; s/>/\&gt;/g' | awk 'NF && !seen[$0]++')"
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

printf '## Артефакты\n'
if [ -n "$REPO" ]; then
  for variant in standard ludashi2; do
    name="WinScaler-${variant}-${APK_VERSION}.apk"
    printf -- '- [%s](https://github.com/%s/releases/download/%s/%s)\n' \
      "$name" "$REPO" "$RELEASE_TAG" "$name"
  done
else
  printf -- '- `WinScaler-standard-%s.apk`\n' "$APK_VERSION"
  printf -- '- `WinScaler-ludashi2-%s.apk`\n' "$APK_VERSION"
fi

if [ "$BODY_ONLY" != "1" ]; then
  printf '\n### English (short)\n'
  if [ "$MODE" = "dev" ]; then
    printf 'Test build. It may be unstable. Changelog is above; artifacts are attached to this release.\n'
  else
    printf 'Stable build. Changelog is above; artifacts are attached to this release.\n'
  fi
fi
