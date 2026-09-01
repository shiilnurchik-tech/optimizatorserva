#!/usr/bin/env bash

# ==============================================================================
# Gradle Startup Script for Linux / macOS
# ==============================================================================

set -e

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
GRADLE_VERSION="8.7"
GRADLE_DIST_NAME="gradle-${GRADLE_VERSION}-bin"
GRADLE_DIR="$HOME/.gradle/wrapper/dists/${GRADLE_DIST_NAME}"

# 1. Check if Gradle is installed globally
if command -v gradle >/dev/null 2>&1; then
    exec gradle "$@"
fi

# 2. Check if Gradle is already extracted in user dists
if [ -f "$GRADLE_DIR/gradle-${GRADLE_VERSION}/bin/gradle" ]; then
    chmod +x "$GRADLE_DIR/gradle-${GRADLE_VERSION}/bin/gradle" 2>/dev/null || true
    exec "$GRADLE_DIR/gradle-${GRADLE_VERSION}/bin/gradle" "$@"
fi

if [ -d "$GRADLE_DIR" ]; then
    for d in "$GRADLE_DIR"/*; do
        if [ -f "$d/gradle-${GRADLE_VERSION}/bin/gradle" ]; then
            chmod +x "$d/gradle-${GRADLE_VERSION}/bin/gradle" 2>/dev/null || true
            exec "$d/gradle-${GRADLE_VERSION}/bin/gradle" "$@"
        fi
        if [ -f "$d/bin/gradle" ]; then
            chmod +x "$d/bin/gradle" 2>/dev/null || true
            exec "$d/bin/gradle" "$@"
        fi
    done
fi

# 3. Download and extract Gradle 8.7
echo "[OptimizatorServer] Загрузка и подготовка Gradle ${GRADLE_VERSION}..."
mkdir -p "$GRADLE_DIR"
ZIP_PATH="$GRADLE_DIR/gradle-${GRADLE_VERSION}-bin.zip"
URL="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"

if command -v curl >/dev/null 2>&1; then
    curl -fSL -o "$ZIP_PATH" "$URL"
elif command -v wget >/dev/null 2>&1; then
    wget -q -O "$ZIP_PATH" "$URL"
elif command -v python3 >/dev/null 2>&1; then
    python3 -c "import urllib.request; urllib.request.urlretrieve('$URL', '$ZIP_PATH')"
else
    echo "ОШИБКА: Требуется curl, wget или python3 для скачивания Gradle." >&2
    exit 1
fi

if [ -f "$ZIP_PATH" ]; then
    echo "[OptimizatorServer] Распаковка Gradle ${GRADLE_VERSION}..."
    if command -v unzip >/dev/null 2>&1; then
        unzip -q "$ZIP_PATH" -d "$GRADLE_DIR"
    elif command -v python3 >/dev/null 2>&1; then
        python3 -c "import zipfile; zipfile.ZipFile('$ZIP_PATH').extractall('$GRADLE_DIR')"
    fi
    rm -f "$ZIP_PATH"
fi

if [ -f "$GRADLE_DIR/gradle-${GRADLE_VERSION}/bin/gradle" ]; then
    chmod +x "$GRADLE_DIR/gradle-${GRADLE_VERSION}/bin/gradle" 2>/dev/null || true
    exec "$GRADLE_DIR/gradle-${GRADLE_VERSION}/bin/gradle" "$@"
fi

for d in "$GRADLE_DIR"/*; do
    if [ -f "$d/gradle-${GRADLE_VERSION}/bin/gradle" ]; then
        chmod +x "$d/gradle-${GRADLE_VERSION}/bin/gradle" 2>/dev/null || true
        exec "$d/gradle-${GRADLE_VERSION}/bin/gradle" "$@"
    fi
    if [ -f "$d/bin/gradle" ]; then
        chmod +x "$d/bin/gradle" 2>/dev/null || true
        exec "$d/bin/gradle" "$@"
    fi
done

echo "ОШИБКА: Не удалось подготовить или запустить Gradle ${GRADLE_VERSION}." >&2
exit 1
