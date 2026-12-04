# Changelog

All notable user-visible changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.0.0]

### Release Date

Unreleased

### Highlights

- TBD

### Details

- Added estimated uncompressed 1.16.5 NBT book size reporting (`B` / `KB` / `MB`) to chat feedback for single-book writes and the first completed write of batch tasks.

### Contributors

- #1: feat: show estimated book size in chat feedback (@HeyBlack233)

## [0.1.0]

### Release Date

2026-12-03

### Highlights

- Initial release

### Details

- Added `/bookhelper run <seed>` for deterministic single-book writing and optional signing.
- Added `/bookhelper run <seed> <count>`, `/bookhelper cancel`, and `/bookhelper status` for batch polling tasks with silent restock waiting and disconnect cleanup.
- Added cross-version deterministic content generation across Minecraft `1.16.5`, `1.18.2`, and `1.21.4` with `1.16.5` vanilla protocol safety validation (`writeUTF`, title length, and packet size bounds).
- Added Cloth Config settings screen and Mod Menu integration with `en_us` and `zh_cn` translations.
- Added the `Drop Book After Writing` (`dropAfterWrite`) configuration option to immediately drop written books from their slot after writing.
