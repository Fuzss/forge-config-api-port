# AGENTS.md

Guidance for agents working in this repository.

## Project

Forge Config API Port provides NeoForge's and Forge's config systems to other modding ecosystems, designed for a
multi-loader architecture where a shared common module is used by several loaders. Gradle subprojects: `Common`,
`Common-ForgeApi`, `Common-NeoForgeApi`, `Fabric`, `Forge`, `NeoForge` (see `settings.gradle.kts`, composed by the
`fuzs.multiloader` convention plugins). Java 25 toolchain; use the Gradle wrapper.

Several modules vendor classes copied from NeoForge / FancyModLoader / Minecraft Forge and keep them in sync
automatically. **Most of the non-obvious work happens in that sync system and its patch conventions.**

## Build and verify

```sh
./gradlew :Fabric:build                 # compile + drift check + jar
./gradlew :Common-NeoForgeApi:build
./gradlew :Common-ForgeApi:build
./gradlew :NeoForge:build
./gradlew :Forge:compileJava
./gradlew :Fabric:compileJava           # fast compile only
./gradlew :Fabric:checkVendoredSources  # vendored-source drift check (part of `check`)
./gradlew :Common-ForgeApi:checkVendoredSources
```

Java version (`java` key) and platform versions come from the `sharedLibs` version catalog; the checkout's own
catalog (`libs`, `gradle/libs.versions.toml`) pins only the vendored upstream sources — see "Version catalog"
below.

## Version catalog

Two version catalogs are in play, and they are deliberately independent:

- `sharedLibs` — the shared `sharedcatalogs` version-catalog repository, one catalog per Minecraft branch,
  selected through `project.libs` in `gradle.properties`. It carries the **platform** versions (NeoForge,
  MinecraftForge, NeoForm, Fabric API, Mixin, …) and the Java toolchain version.
- `libs` — this checkout's `gradle/libs.versions.toml`. It pins only the **vendored upstream sources** (and the
  `forgegradle` plugin). The pins are independent of both the platform version and the Minecraft version on
  purpose: a vendored source may stay on an older build — even one published for another Minecraft version —
  until upstream publishes a build for the target.

| key | source artifacts | refresh from |
| --- | --- | --- |
| `neoforge` | `net.neoforged:neoforge:<version>:sources` | the NeoForge Maven versions API `https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge`: the highest `<mc>.*` build (e.g. `26.3.0.118`), or the GitHub Packages PR build for an unreleased Minecraft version |
| `minecraftforge` | `net.minecraftforge:forge:<version>:sources` and `net.minecraftforge:fmlcore:<version>:sources` | `https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml`: the `<mc>-<forge>` value (e.g. `26.3-66.1.9`); both artifacts must exist for the same value |
| `fancymodloader` | `net.neoforged.fancymodloader:loader:<version>:sources` | the FML version the pinned NeoForge build depends on (read from its POM / module metadata), **never** the latest FancyModLoader release |
| `forgegradle` | plugin `net.minecraftforge.gradle` | bump only when the platform build requires it |

Rules:

- A pin moves only once the matching `:sources` artifacts exist. Then run the owning module's
  `syncVendoredSources` and review the resulting `patches/lock` and patch delta; `checkVendoredSources` is part
  of every module's `check`.
- `neoforge` / `minecraftforge` mirror the shared catalog's version formats (`<mc>.<build>` / `<mc>-<forge>`),
  while the local key drops the `-version` suffix (`neoforge-version` → `neoforge`).
- Never put platform versions or `*-min` floors in the local catalog. `Forge/build.gradle.kts` keeps reading
  `sharedLibs.minecraftforge.forge`; the vendored pins are not a substitute for it.
- Do not bump a pin merely because the shared catalog moved. Decoupling the vendored sources from the platform
  version is exactly what the local pins are for.

## Vendored upstream sources

Three modules currently vendor upstream sources, each as its own self-contained sync unit:

- `Common-NeoForgeApi` — `net.neoforged.neoforge.common.{ModConfigSpec,TranslatableEnum}` and
  `net.neoforged.fml.config.IConfigSpec`.
- `Fabric` — `net.neoforged.fml.config.{ConfigTracker,ConfigWatcher,LoadedConfig,ModConfig,ModConfigs}`,
  `net.neoforged.neoforge.client.gui.ConfigurationScreen`, and the config-sync network classes
  `net.neoforged.neoforge.network.{ConfigSync,configuration.{ICustomConfigurationTask,SyncConfig},payload.ConfigFilePayload}`.
- `Common-ForgeApi` — `net.minecraftforge.common.ForgeConfigSpec` and
  `net.minecraftforge.fml.config.IConfigSpec` (MinecraftForge `forge` / `fmlcore` sources). Like
  `Common-NeoForgeApi` it is not relocated: these are the public `net.minecraftforge.*` API classes shipped to
  Fabric and NeoForge, and it must **not** be added to the `Forge` platform module.

`Common-NeoForgeApi` is shared by `Fabric` and `Forge`, so **it is not relocated**: these classes must keep
their exact upstream packages (`net.neoforged.*`) so mods can use the NeoForge/Forge API across loaders. That is
the whole point of this project. Consequences:

- **Never vendor an extra class just to avoid patching a call site** in this module. Adding upstream classes
  increases the chance of clashes with other mods that bundle the same classes. Patch the call sites instead.
- The `Fabric`-only classes **are relocated** out of `net.neoforged` into the loader's own namespace, keeping
  the upstream `fml` / `neoforge` split:
  - `net.neoforged.fml.*` → `fuzs.forgeconfigapiport.fabric.fml.*`
  - `net.neoforged.neoforge.*` → `fuzs.forgeconfigapiport.fabric.neoforge.*`

Relocation is **manifest-driven**: `VendoredSources.relocationMap` builds `old FQN -> new FQN` from the manifest
and rewrites exactly those references (plus each file's own `package` declaration) in every generated file.
Classes that stay behind (`IConfigSpec`, `ModConfigSpec`, `TranslatableEnum`) are never touched, and references
between sources (an `fml` file referencing a `neoforge` class) are handled as well. A patch may therefore need to
**add** an import for a class that stays in `net.neoforged.*` (e.g. `import net.neoforged.fml.config.IConfigSpec;`)
— a deliberate exception to the "do not add imports" rule below, because relocation moves the file out of the
shared package.

The sync is driven by `buildSrc` (`fuzs.multiloader.vendoredsources` package) and configured per module in
`<module>/build.gradle.kts` as a list of `SourceSpec`s (name, version, package root, `relocateTo` — the dot-form
target package, or `null` to keep the original package — sources jar). Sources configured:

- `neoforge` — `net.neoforged:neoforge:<version>:sources`, package root `net.neoforged.neoforge`.
- `fml` — `net.neoforged.fancymodloader:loader:<version>:sources`, package root `net.neoforged.fml`.
- `forge` — `net.minecraftforge:forge:<version>:sources`, package root `net.minecraftforge.common`.
- `fmlcore` — `net.minecraftforge:fmlcore:<version>:sources`, package root `net.minecraftforge.fml`.

All sync state lives in `<module>/patches/`:

- `patches/manifest` — the source of truth. Format: `<mode> <source> <path>` (or `local <path>`), where `<path>`
  is the **full package path** of the upstream file. Modes:
  - `generated` — fetched from the source's `:sources` artifact; if `patches/<path>.patch` exists it is applied.
    **Never edit these files by hand — edit the patch.**
  - `owned` — hand-maintained file that has an upstream counterpart. Upstream is fetched only to report drift.
  - `local` — hand-maintained file with no upstream counterpart.
- `patches/lock` — pinned source versions (`version.<source>=...`) and upstream hashes for `owned` files. Do not
  edit it by hand.
- `patches/<full/path>.patch` — patches, stored at the full package path (mirroring upstream).
- `patches/README.md` — the detailed operator guide for the sync pipeline (task output, patch authoring steps,
  troubleshooting). Read it before changing the pipeline.

Tasks (per configured module):

- `./gradlew :<module>:syncVendoredSources` — regenerate `generated` sources and update the lock.
- `./gradlew :<module>:checkVendoredSources` — regenerate into `build/`, compare, and fail on any drift.

Updating to a new upstream version:

1. Bump the version in the version catalog (and the matching `SourceSpec.version`).
2. `./gradlew :<module>:syncVendoredSources`
3. Review any patch failures and `owned` drift reports; port manually where needed.
4. `./gradlew :<module>:build`

## Patch conventions

Patches are authored against pristine upstream and stored at the full upstream path
(`patches/<full/path>.patch`, unified diff with `a/` `b/` labels). Keep them minimal and stable:

- **Minimize import changes.** Prefer fully-qualified references for `fuzs.*` helper types over adding imports;
  standard Fabric/vanilla/JDK types and `net.neoforged.*` types that stay in place may be imported.
- **Do not make javadoc/comment-only changes.** Dangling `@link`/`@value` warnings are acceptable.
- **Do not include pointless/equivalent rewrites.** Only patch what differs semantically; e.g. do not rewrite
  `Collections.unmodifiableList(...)` to `List.copyOf(...)`, or add a `this.` qualifier upstream does not have.
- **Add** an import for a `net.neoforged.*` class that stays in place when relocation moves the file out of the
  shared package (e.g. `IConfigSpec` in `Fabric`); otherwise only **remove** imports for types that do not exist
  on the target platform.
- **Prefer adding methods/classes over patching upstream call sites.** Adding is more stable. Existing examples:
  - `fuzs.forgeconfigapiport.fabric.impl.core.ModConfigEventsHelper` replaces NeoForge's `ModConfigEvent`
    event-bus dispatch.
  - `fuzs.forgeconfigapiport.fabric.impl.config.SpecValidator` hosts the spec validation that
    `ModConfigSpec` cannot perform on the common module.
  - Fabric's `net.fabricmc.loader.api.ModContainer` substitutes NeoForge's `net.neoforged.fml.ModContainer`
    (same simple name, so the upstream signatures are preserved; bodies use `getMetadata().getId()/getName()`).
  - `CommonConfig` mirrors `FMLConfig` (nested `ConfigValue<T>`, same entry names, ordered `ConfigSpec`), but
    reads through Fabric paths.
- **For large, self-contained removals, comment the block out with `/* ... */` instead of deleting it.** It
  yields a smaller patch whose hunks depend only on the block boundaries (not its body), so upstream edits
  inside the block do not break the patch. Do this only when the block contains no javadoc (`/** ... */`) —
  block comments cannot nest; delete outright in that case. The trade-off is that the generated file keeps the
  code as commented-out.

A new patch is created by diffing a pristine upstream copy against your edited copy, e.g.
`diff -u --label a/<full/path> --label b/<full/path> <upstream> <edited>`. Do not hand-write hunk headers.

## Status

- `Common-NeoForgeApi` (NeoForge API in common), `Fabric` and `Common-ForgeApi` (Forge API shim) are migrated
  to `generated` + patched.
- `Common-ForgeApi` resolves the MinecraftForge sources from plain Maven (`net.minecraftforge:forge` +
  `net.minecraftforge:fmlcore`), like the NeoForge ones; no ForgeGradle/mavenizer context is involved.

## Conventions and gotchas

- Do not edit `generated` files (listed as `generated` in the manifest); edit the patch and run
  `syncVendoredSources`.
- Do not commit generated output by hand — always let `syncVendoredSources` write it, then run
  `checkVendoredSources`.
- `ConfigurationScreen` only has the `ModContainer` constructors on this branch (26.4.x); the `String` overloads were removed as an accepted major-version break. See the `ConfigScreenFactoryRegistry` v6 TODO before changing the config-screen factory API.
- The relocated `Fabric` classes live in `fuzs.forgeconfigapiport.fabric.fml.*` / `...fabric.neoforge.*`. The
  `Common-NeoForgeApi` classes they reference (`IConfigSpec`, `ModConfigSpec`, `TranslatableEnum`) stay in
  `net.neoforged.*`, so call sites use both packages side by side.
- `ConfigRegistry` (`fuzs...fabric.api.v6`) is the public entry point and still takes a mod id; the
  `ModContainer` change is internal to the vendored classes.
