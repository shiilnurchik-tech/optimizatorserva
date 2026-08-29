#!/usr/bin/env bash
# ============================================================================== #
#           ОПТИМАЛЬНЫЙ СКРИПТ ЗАПУСКА MINECRAFT СЕРВЕРА (Aikar's Flags)         #
# ============================================================================== #

# Укажите объем оперативной памяти (например, 4G, 8G, 12G, 16G)
RAM="4G"

# Имя JAR файла ядра сервера (paper.jar, purpur.jar и т.д.)
JAR_NAME="paper.jar"

echo "Запуск сервера с оптимизированными Java флагами Aikar (G1GC)..."

java -Xms${RAM} -Xmx${RAM} \
  -XX:+UseG1GC \
  -XX:+ParallelRefProcEnabled \
  -XX:MaxGCPauseMillis=200 \
  -XX:+UnlockExperimentalVMOptions \
  -XX:+DisableExplicitGC \
  -XX:+AlwaysPreTouch \
  -XX:G1NewSizePercent=30 \
  -XX:G1MaxNewSizePercent=40 \
  -XX:G1ReservePercent=20 \
  -XX:G1HeapWastePercent=5 \
  -XX:G1MixedGCCountTarget=4 \
  -XX:InitiatingHeapOccupancyPercent=15 \
  -XX:G1MixedGCLiveThresholdPercent=90 \
  -XX:G1RSetUpdatingPauseTimePercent=5 \
  -XX:SurvivorRatio=32 \
  -XX:+PerfDisableSharedMem \
  -XX:MaxTenuringThreshold=1 \
  -Dusing.aikars.flags=https://mcflags.emc.gs \
  -Daikars.new.flags=true \
  -jar ${JAR_NAME} --nogui
