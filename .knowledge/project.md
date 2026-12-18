# Mob Grindworks
Fabric mod, MC 1.21.1: automatic mob farms (grindwheel, fans, belts, spikes, item/XP collector, liquid XP with tanks, tap and bottler). Display name "Mob Grindworks", mod id/namespace `obscuras_mob_grinder`, package `com.navrelis.obscurasmobgrinder`.

## Versions
Java 21, Loom 1.17.21, Gradle 9.5.1, Loader 0.19.5, Fabric API 0.116.17+1.21.1, Mojang mappings.

## Layout
- `src/main/java`: common code, one package per feature (`grindwheel`, `fan`, `belt` with the Elevator Belt, `spikes`, `collector`, `bottler`, `tank`, `xp`) plus `machine`, `network`, `config`, `registry`, `mixin`. `src/client/java`: client; `client/compat` holds the optional JEI, EMI and REI plugins. `src/gametest/java`: GameTests.
- `src/main/resources`: assets and data. `tools/textures`: stdlib-only Python generators for every texture (read `README.md` and `STYLE.md` there).
- `tools/sounds`: generator of the tap sound (needs ffmpeg).
- Gitignored: `run/`, `build/`.

## Commands
- Build and tests: `./gradlew build` (GameTests run in `check`). Tests only: `./gradlew runGameTest`.
- Client: `./gradlew runClient` (`-Pviewer=jei|emi|rei` adds that recipe viewer). Server: `./gradlew runServer`. MC sources: `./gradlew genSources`.

## Conventions
Tabs. Fluid amounts in droplets (81 per mB, 1620 per XP). Artifact names carry a `v` prefix, mod version is plain semver.

## Release
CurseForge project 1705767 (`mob-grindworks`), uploaded with `F:\Coding\CurseForgeUpload`; tags only 1.21.1, Fabric, Java 21, Client, Server. Relations: Fabric API required; JEI, EMI, REI optional. `main` holds the released state.
