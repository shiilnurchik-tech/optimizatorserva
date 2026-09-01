# ⚡ OptimizatorServer — Профессиональный плагин оптимизации Paper / Purpur / Spigot

[![Paper](https://img.shields.io/badge/Paper-1.18_--_1.21+-blue.svg)](https://papermc.io)
[![Gradle](https://img.shields.io/badge/Build-Gradle_Groovy-02303A.svg?logo=gradle)](build.gradle)
[![Java](https://img.shields.io/badge/Java-17_/_21-orange.svg)](https://www.oracle.com/java/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

**OptimizatorServer** — это комплексный, модульный и высокопроизводительный плагин для оптимизации серверов Minecraft (Paper, Purpur, Pufferfish, Spigot, Folia). Плагин обеспечивает **стабильные 20.0 TPS** и **минимальное потребление оперативной памяти (RAM)** даже при высоком онлайне и масштабных постройках игроков.

---

## 🛠️ Сборка плагина через Gradle

Проект настроен на классический **Gradle (Groovy DSL)** (`build.gradle`, `settings.gradle`) со встроенным автономным Gradle Wrapper (`./gradlew` / `gradlew.bat`).

### 🐧 Сборка на Linux / macOS:
```bash
./gradlew build
```

### 🪟 Сборка на Windows:
```cmd
gradlew.bat build
```

После завершения сборки готовый JAR-файл плагина будет находиться в:
📁 **`build/libs/OptimizatorServer-2.0.0.jar`**

---

## 🚀 Все возможности и модули оптимизации

### 1. 🖥️ Графическое визуальное GUI-меню (`/opti menu` или `/opti gui` / `/opti`)
* Интерактивная панель управления для администраторов прямо в игре.
* **Живой монитор:** отображает текущий TPS, MSPT, шкалу RAM, число чанков, сущностей и аптайм (клик для мгновенного обновления).
* **Переключатели модулей в один клик:** возможность на лету включать и выключать любые оптимизаторы со звуковым подтверждением (`Dynamic Distance`, `RAM Optimizer`, `Entity AI`, `Redstone Anti-Lag`, `TNT Throttler`, `Elytra Speed`, `Hopper Optimizer`).
* **Быстрые действия:** кнопки быстрой очистки предметов/мобов, выгрузки чанков, глубокой очистки памяти и перехода к топу лагов.

### 2. ⏱️ Живой ActionBar HUD-монитор (`/opti hud`)
* Персональный мониторинг в реальном времени над панелью предметов администратора.
* Отображает: `TPS: 20.00 | MSPT: 14.2ms | RAM: 2048MB/4096MB (50%) | Чанки: 342 | Сущности: 180`.
* Позволяет контролировать нагрузку во время массовых ивентов, PvP-сражений и открытия сервера.

### 3. 🔍 Детектор источников лагов (`/opti top` и `/opti tpchunk`)
* Сканирует все миры и строит **Топ-10 самых нагруженных чанков**:
  * `/opti top mobs` — чанки с наибольшим скоплением монстров и животных (мобофермы).
  * `/opti top tiles` — чанки с максимальным числом воронок, сундуков, печей и спавнеров (автосклады).
  * `/opti top entities` — чанки с максимальным суммарным числом любых сущностей.
* Мгновенная телепортация администратора в центр проблемного чанка: `/opti tpchunk <мир> <chunkX> <chunkZ>`.

### 4. 🪽 Защита от перегрузки генерации чанков (Speed & Elytra Throttler)
* При просадках TPS (`< 17.5`) мягко ограничивает экстремальную скорость игроков на элитрах, лодках по льду или трезубцах.
* Предотвращает зависание диска и процессора при лавинной генерации новых чанков. При стабилизации 20.0 TPS стандартная скорость мгновенно возвращается.

### 5. 🕳️ Оптимизатор воронок и автоскладов (Hopper Optimizer)
* Интеллектуально ограничивает избыточные проверки инвентарей пустыми воронками на гигантских сортировках.
* Настраиваемая задержка передачи предметов (`transfer-cooldown-ms`), многократно снижающая нагрузку на главный поток сервера.

### 6. 💤 Оптимизация AFK-игроков (AFK Saver)
* Автоматически определяет игроков, стоящих без движения более 3 минут:
  * Персонально снижает дистанцию прорисовки и симуляции для AFK-игрока.
  * При любом движении или взаимодействии мгновенно возвращает стандартные настройки.

### 7. 📢 Автоматические задачи по расписанию (Auto-Task Scheduler)
* Настраиваемая регулярная автоочистка мусорных предметов на земле (по умолчанию каждые 15 минут).
* Красивые предупреждения в чат с таймером за 60, 30, 10 и 3 секунды до очистки.
* Подробный отчет в чат после очистки: сколько предметов удалено и сколько памяти освобождено.

### 8. 🛡️ Защита от спама транспортом (Vehicle Crash Protector)
* Блокирует установку более 3 лодок или вагонеток в одном блоке.
* Защищает сервер от краш-эксплойтов и лаг-машин на основе переполнения коллизий транспорта.

### 9. 🔭 Динамическая дистанция (Dynamic View & Sim Distance)
* Автоматически понижает View Distance и Simulation Distance при просадках TPS (`< 18.0` / `< 15.0`) и плавно повышает обратно при 20.0 TPS.

### 10. 🧠 Умный AI Троттлинг и контроль сущностей
* Отключает тяжелый поиск пути (AI) у мобов, находящихся вдали от игроков или в изолированных ямах 1x1.
* Автоматически объединяет одинаковые выброшенные предметы и опыт в радиусе до 4.5 блоков в один стак.
* Быстрое исчезновение мусорных блоков (земля, булыжник, семена, стрелы).
* Именные мобы и прирученные питомцы защищены от любых ограничений.

### 11. 🧹 Оптимизация оперативной памяти (RAM Optimizer & Safe GC)
* Автовыгрузка неактивных чанков без триггера загрузки с диска.
* Безопасный экстренный вызов `System.gc()` при заполнении RAM `> 92%` с защитой от частых вызовов.

### 12. 🛑 Защита от редстоун лаг-машин (Anti-Lag-Machine)
* Анализирует частоту импульсов редстоуна. При превышении 14 импульсов за 2 секунды блокирует сигнал или ломает блок с уведомлением администраторам.

---

## 📋 Команды и права доступа

| Команда | Алиасы | Описание | Право (Permission) |
| :--- | :--- | :--- | :--- |
| `/opti` | `/opti menu`, `/opti gui` | Открыть интерактивное GUI-меню управления | `optimizator.admin` |
| `/opti hud` | `/opti actionbar` | Включить/выключить живой ActionBar HUD-монитор | `optimizator.admin` |
| `/opti top [mobs\|tiles\|entities]` | `/opti lag` | Показать топ-10 самых нагруженных чанков | `optimizator.admin` |
| `/opti tpchunk <мир> <cx> <cz>` | | Телепортироваться в центр проблемного чанка | `optimizator.admin` |
| `/opti status` | `/tpsram` | Полноэкранный текстовый статус в чат | `optimizator.command.status` |
| `/opti tps` | | Компактный вывод TPS, MSPT и RAM | `optimizator.command.tps` |
| `/opti purge [items\|mobs\|monsters\|animals\|projectiles\|all]` | | Ручная очистка сущностей | `optimizator.command.purge` |
| `/opti unload` | | Принудительная выгрузка неактивных чанков | `optimizator.command.unload` |
| `/opti gc` | `/opti ram` | Очистка памяти Java Heap и сборщик мусора | `optimizator.command.gc` |
| `/opti benchmark` | `/opti bench` | 5-секундный тест стабильности тиков | `optimizator.command.benchmark` |
| `/opti recommend` | | Просмотр лучших настроек ядра и флагов Java | `optimizator.command.recommend` |
| `/opti toggle <модуль>` | | Включение/выключение любого модуля на лету | `optimizator.command.toggle` |
| `/opti reload` | | Перезагрузка `config.yml` и `messages.yml` | `optimizator.admin` |

---

## 🌟 Рекомендованный скрипт запуска (Aikar's Flags)

В репозитории подготовлены готовые скрипты `start.sh` (Linux) и `start.bat` (Windows):

```bash
java -Xms4G -Xmx4G \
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
  -jar paper.jar --nogui
```

---

## 📁 Пресеты конфигураций ядра (папка `presets/`)

* `presets/server.properties` — сетевая компрессия и оптимальные дистанции.
* `presets/paper-world-defaults.yml` — алгоритм редстоуна `ALTERNATE_CURRENT`, оптимизация тиков жителей и лимиты чанков.
* `presets/spigot.yml` — сбалансированные `entity-activation-range` и `merge-radius`.
* `presets/bukkit.yml` — лимиты спавна мобов и сборка мусора чанков.

---

## 📄 Лицензия
Проект распространяется под открытой лицензией MIT.
