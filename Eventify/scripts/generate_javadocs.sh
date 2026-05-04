#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

JAVA_SRC_DIR="app/src/main/java"
BUILD_DOCS_DIR_PRIMARY="app/build/docs/generateJavadoc"
BUILD_DOCS_DIR_FALLBACK="app/build/docs/javadoc"
PUBLISHED_DOCS_DIR="javadocs"

GITKEEP_FILES=(
  "$JAVA_SRC_DIR/com/softly/eventify/student/.gitkeep"
  "$JAVA_SRC_DIR/com/softly/eventify/admin/.gitkeep"
)

BACKUP_DIR=""
cleanup() {
  if [[ -n "$BACKUP_DIR" && -d "$BACKUP_DIR" ]]; then
    for f in "${GITKEEP_FILES[@]}"; do
      rel="${f#$JAVA_SRC_DIR/}"
      backup="$BACKUP_DIR/$rel"
      if [[ -f "$backup" ]]; then
        mkdir -p "$(dirname "$f")"
        mv "$backup" "$f"
      fi
    done
    rm -rf "$BACKUP_DIR"
  fi
}
trap cleanup EXIT

BACKUP_DIR="$(mktemp -d)"

echo "[javadoc] Preparing source tree..."
for f in "${GITKEEP_FILES[@]}"; do
  if [[ -f "$f" ]]; then
    rel="${f#$JAVA_SRC_DIR/}"
    mkdir -p "$(dirname "$BACKUP_DIR/$rel")"
    mv "$f" "$BACKUP_DIR/$rel"
    echo "[javadoc] Temporarily moved: $f"
  fi
done

echo "[javadoc] Generating docs with Gradle..."
./gradlew :app:generateJavadoc --rerun-tasks

if [[ -f "$BUILD_DOCS_DIR_PRIMARY/index.html" ]]; then
  BUILD_DOCS_DIR="$BUILD_DOCS_DIR_PRIMARY"
elif [[ -f "$BUILD_DOCS_DIR_FALLBACK/index.html" ]]; then
  BUILD_DOCS_DIR="$BUILD_DOCS_DIR_FALLBACK"
else
  echo "[javadoc] ERROR: Expected output not found at either:" >&2
  echo "          - $BUILD_DOCS_DIR_PRIMARY/index.html" >&2
  echo "          - $BUILD_DOCS_DIR_FALLBACK/index.html" >&2
  exit 1
fi

echo "[javadoc] Publishing docs to $PUBLISHED_DOCS_DIR/ ..."
rm -rf "$PUBLISHED_DOCS_DIR"
mkdir -p "$PUBLISHED_DOCS_DIR"
cp -R "$BUILD_DOCS_DIR"/. "$PUBLISHED_DOCS_DIR"/

echo "[javadoc] Done."
echo "[javadoc] Build output:     $BUILD_DOCS_DIR/index.html"
echo "[javadoc] Published output: $PUBLISHED_DOCS_DIR/index.html"
