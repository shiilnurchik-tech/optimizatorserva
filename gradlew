#!/bin/sh

# ==============================================================================
# Gradle Startup Script for Linux / macOS with Self-Bootstrapping Wrapper
# ==============================================================================

# Set APP_HOME
APP_BASE_NAME=$(basename "$0")
APP_HOME=$(cd "$(dirname "$0")" && pwd)

# Check if Gradle is installed globally
if command -v gradle >/dev/null 2>&1; then
    exec gradle "$@"
fi

# Locate wrapper jar
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

# Auto-download wrapper jar if missing or empty
if [ ! -s "$WRAPPER_JAR" ]; then
    echo "[GradleWrapper] Downloading Gradle Wrapper..."
    mkdir -p "$APP_HOME/gradle/wrapper"
    
    WRAPPER_URL="https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradle/wrapper/gradle-wrapper.jar"
    
    if command -v curl >/dev/null 2>&1; then
        curl -fSL -o "$WRAPPER_JAR" "$WRAPPER_URL" 2>/dev/null
    elif command -v wget >/dev/null 2>&1; then
        wget -q -O "$WRAPPER_JAR" "$WRAPPER_URL" 2>/dev/null
    elif command -v python3 >/dev/null 2>&1; then
        python3 -c "import urllib.request; urllib.request.urlretrieve('$WRAPPER_URL', '$WRAPPER_JAR')" 2>/dev/null
    fi
fi

# Determine Java command
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD="java"
fi

if ! command -v "$JAVACMD" >/dev/null 2>&1; then
    echo "ERROR: Java not found. Please install Java 17 or Java 21." >&2
    exit 1
fi

CLASSPATH="$WRAPPER_JAR"
DEFAULT_JVM_OPTS="-Xmx1024m -Dfile.encoding=UTF-8"

exec "$JAVACMD" $DEFAULT_JVM_OPTS -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
