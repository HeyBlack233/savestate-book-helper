# savestate-book-helper

## Overview

This project is a Fabric client-side mod that helps to generate high-entropy books
for vanilla 1.16.5 servers.

Note that it **ONLY** supports 1.16.5 servers, the other client versions are only
for cross-version convenience.

## Dependencies

The mod requires [Fabric API](https://modrinth.com/mod/fabric-api), and optional
config menu via [Mod Menu](https://modrinth.com/mod/modmenu) and [Cloth Config API](https://modrinth.com/mod/cloth-config).

## Usage

Book writing is triggered by commands:

- `/bookhelper run <seed>` writes a book in your hotbar with the given seed.
- `/bookhelper run <seed> <count>` starts a batch task that writes book
continuously until the count is reached, or the task cancelled.
- `/bookhelper cancel` cancels running batch task.
- `/bookhelper status` shows the status of running batch task.

## Configuration

Settings can be edited in-game via Mod Menu (with Cloth Config) or in `config/savestate-book-helper.json`:

- `charsetPreset` (default: `HIGH_DENSITY_3BYTE`): Character pool for
deterministic generation (`HIGH_DENSITY_3BYTE`, `COMMON_CJK`, `FULL_BMP_SAFE`,
`ASCII`, or `CUSTOM`).
- `customCharset` (default: `""`): Custom character pool used when
`charsetPreset` is `CUSTOM`.
- `pageCount` (default: `100`): Number of pages generated per book (`1`–`100`).
- `charsPerPage` (default: `1024`): Characters generated per page (must fit
within 1.16.5 `writeUTF` and packet limits).
- `pollIntervalTicks` (default: `20`): Client ticks between batch polling attempts.
- `autoSign` (default: `true`): Sign written books immediately using the seed
as the title.
- `dropAfterWrite` (default: `false`): Drop the written book from its slot after
writing.
- `pauseWhenScreenOpen` (default: `true`): Pause batch polling while any GUI
screen is open.

## License

[MIT](LICENSE)
