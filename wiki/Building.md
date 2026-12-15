# Building from Source

## Prerequisites

- **Java 25+**
- **Git** (for cloning the repository)

---

## Building with Gradle (Recommended)

### 1. Clone the Repository

```bash
git clone https://github.com/DemonZ-Development/Onlysleep.git
cd Onlysleep
```

### 2. Build the Plugin

```bash
./gradlew clean build
```

On Windows, use `gradlew.bat clean build`.

### 3. Find the Output

The compiled JARs will be in `build/libs/` and `fabric/build/libs/`:

```
build/libs/Onlysleep-1.5.1.jar
fabric/build/libs/Onlysleep-Fabric-1.5.1.jar
```

### 4. Install the Built JAR

Copy the Paper JAR to your server's `plugins/` folder and restart. Copy the Fabric JAR to your Fabric server's `mods/` folder instead.

---

## Running Tests

```bash
# Run all tests
./gradlew test

# Run specific test class
./gradlew test --tests "com.demonzdevelopment.onlysleep.config.ConfigManagerTest"

# Run with verbose output
./gradlew test --info

# Run tests without building first
./gradlew test --no-daemon
```

The project has **206 unit tests** (`189` Paper/common root + `17` Fabric) covering:

- ConfigManager (configuration loading and progress bar logic)
- SleepManager (sleep counting, player filtering, gamerules, skips)
- AfkTracker (AFK detection and timeout)
- PlatformAdapter & SchedulerAdapter (platform detection, Folia region/global/entity routing)
- UpdateChecker & ModrinthUpdater (dual-source update checks and SemVer ordering)
- SleepPlaceholderExpansion (all 19 placeholders)
- OnlysleepIntegrationTest & OnlysleepCommandTest (lifecycle and commands)
- Fabric module (`FabricEventDispatchTest`, `FabricConfigManagerTest`, `NightMathTest`, `UpdateCheckerResultTest`, `VersionUtilTest`)

---

## Build Options

### Skipping Tests

```bash
./gradlew build -x test
```

### Building with Debug Information

```bash
./gradlew clean build --info
```

### Generating a Comprehensive Test Report

```bash
./gradlew clean test
```

HTML test reports are available at `build/reports/tests/test/index.html`.

---

## Project Structure

```
Onlysleep/
├── build.gradle.kts              # Gradle build configuration
├── settings.gradle.kts           # Gradle settings
├── gradlew / gradlew.bat         # Gradle wrapper scripts
├── common/                       # Shared utilities for Paper and Fabric
├── fabric/                       # Fabric mod module
├── CHANGELOG.md                  # Version history
├── README.md                     # Main README
├── marketplace/                  # Marketplace descriptions (Hangar, Modrinth, Spigot)
├── wiki/                         # Wiki documentation
├── src/
│   ├── main/
│   │   ├── java/com/demonzdevelopment/onlysleep/
│   │   │   ├── Onlysleep.java                    # Main plugin class
│   │   │   ├── config/ConfigManager.java          # Configuration
│   │   │   ├── command/OnlysleepCommand.java      # Commands
│   │   │   ├── listener/SleepListener.java        # Event listeners
│   │   │   ├── manager/SleepManager.java          # Core logic
│   │   │   └── util/
│   │   │       ├── AfkTracker.java                # AFK detection
│   │   │       ├── OfflinePlayerTracker.java      # Offline caching
│   │   │       ├── PlatformAdapter.java           # Platform detection
│   │   │       ├── SchedulerAdapter.java          # Folia compatibility
│   │   │       ├── SleepPlaceholderExpansion.java # PAPI expansion
│   │   │       └── UpdateChecker.java             # Version checking
│   │   └── resources/
│   │       ├── config.yml                         # Default config
│   │       ├── messages.yml                       # Default messages
│   │       └── plugin.yml                         # Plugin metadata
│   └── test/
│       └── java/com/demonzdevelopment/onlysleep/
│           ├── OnlysleepIntegrationTest.java
│           ├── config/ConfigManagerTest.java
│           ├── manager/SleepManagerSkipTest.java
│           └── util/
│               ├── AfkTrackerTest.java
│               ├── PlatformAdapterTest.java
│               ├── SleepPlaceholderExpansionTest.java
│               └── UpdateCheckerTest.java
└── .github/workflows/
    ├── build.yml                  # CI build workflow
    ├── codeql.yml                 # Security analysis
    └── release.yml               # Release automation
```

---

## CI/CD

The project uses GitHub Actions for continuous integration:

- **build.yml** — Runs on every push and pull request. Builds the plugin and Fabric mod with Gradle against every Paper API target in the matrix, runs all tests, and caches dependencies.
- **codeql.yml** — Runs CodeQL security analysis on every push to main and weekly.
- **release.yml** — Triggered by tags matching `v*`. Builds the plugin, runs tests, creates a GitHub Release with the JAR artifact.

---

## Dependencies

### Build Dependencies

| Dependency | Purpose |
|------------|---------|
| Paper API (`26.1.2` - `26.4`) | Bukkit/Paper/Folia server API |
| Fabric Loader + Fabric API (`26.4`) | Fabric mod server API + `fabric-permissions-api` |
| PlaceholderAPI | Optional placeholder expansion |
| bStats | Anonymous usage metrics |
| Adventure API | Modern component-based chat |

### Test Dependencies

| Dependency | Purpose |
|------------|---------|
| JUnit 5 (Jupiter) | Test framework |
| Mockito 5 | Mocking Bukkit APIs |
| Mockito JUnit Jupiter | Mockito integration with JUnit 5 |
