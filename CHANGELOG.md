# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [v26.4.4-mc26.4.x] - 2026-12-20

### Fixed

- Re-generate in-game config screen translations

## [v26.4.3-mc26.4.x] - 2026-12-20

### Changed

- Update to Minecraft 26.4.1

## [v26.4.2-mc26.4.x] - 2026-12-12

### Added

- Add back the Minecraft Forge platform, now that Minecraft Forge is available for Minecraft 26.4.x

## [v26.4.1-mc26.4.x] - 2026-12-08

### Fixed

- Fix outdated configuration screen language keys

## [v26.4.0-mc26.4.x] - 2026-12-08

### Added

- Add `ConfigScreenFactoryRegistry::register` for registering NeoForge's default `ConfigurationScreen` without a custom
  factory

### Changed

- Update to Minecraft 26.4.x
- Bump the API to v6, moving `fuzs.forgeconfigapiport.fabric.api.v5` to `fuzs.forgeconfigapiport.fabric.api.v6`
- Move `fuzs.forgeconfigapiport.neoforge.api.v5.ForgeConfigRegistry` to
  `fuzs.forgeconfigapiport.neoforge.api.v6.ForgeConfigRegistry`
- Move the NeoForge classes bundled on Fabric from `net.neoforged.fml` and `net.neoforged.neoforge` to
  `fuzs.forgeconfigapiport.fabric.fml` and `fuzs.forgeconfigapiport.fabric.neoforge`, while `IConfigSpec`,
  `ModConfigSpec` and `TranslatableEnum` stay in `net.neoforged`
- Pass a `ModContainer` instead of the mod id to factories registered via `ConfigScreenFactoryRegistry::register`
- Rename `ModConfig.Type.COMMON` to `LOCAL` and `ModConfig.Type.SERVER` to `SYNCED`, including the default `-local`
  and `-synced` config file suffixes
- Load synced configs from the global config directory with a world's `syncedconfig` directory as override, replacing
  the `serverconfig` directory
- Rename the `defaultConfigsPath` option in `forgeconfigapiport.toml` to `defaultConfigPath`

### Removed

- Remove the Minecraft Forge platform, which is not available for Minecraft 26.4.x yet
- Remove the `/config showfile` client command
- Remove the deprecated `ConfigurationScreen` constructors taking a mod id on Fabric
