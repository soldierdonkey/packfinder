# Changelog

## 1.1.0 - Anchors

Minecraft 1.20.1, Forge 47+.

### Added
- Anchors in the order files: an `@<pack id>` entry places the packs listed before it directly below that pack, so they can load among vanilla's, mods' and a world's packs instead of above all of them. Files without anchors work as before.
- A warning, with the list of available pack IDs, when an anchor names no pack.

## 1.0.0 - First release

Minecraft 1.20.1, Forge 47+.

### Added
- Loads every pack in `resourcepacks/` and `datapacks/` as an always-enabled pack, ordered by `config/packfinder/`.
