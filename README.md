<div align="center">

# Motd

**A server list entry that is really centered, for Velocity.**

[![CI](https://github.com/SopaNetwork/motd/actions/workflows/ci.yml/badge.svg)](https://github.com/SopaNetwork/motd/actions/workflows/ci.yml)
![Velocity 3.5.1+](https://img.shields.io/badge/Velocity-3.5.1+-3776ab)
[![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-2ea44f)](LICENSE)

<img src="docs/preview.png" alt="Three server list entries with centered lines: online, under maintenance with a gray icon, and seen from an old version" width="760">

</div>

Motd is a Velocity plugin for the server list: two lines in MiniMessage, icons, the list under the player
count and a maintenance mode. It measures every letter as the game draws it, so centered lines are centered,
bold and accents included.

We wrote it at [SopaNetwork](https://github.com/SopaNetwork) for our own network.

## Install

Build the jar with Java 21 or newer and put it in the `plugins/` folder of the proxy:

```bash
git clone https://github.com/SopaNetwork/motd
cd motd
./gradlew shadowJar
```

It ends up in `build/libs/`.

## What it does

| Feature | How it works |
|---|---|
| **Centered lines** | Uses the letter widths of the game's own font, including Cyrillic, Greek and accents |
| **Several MOTDs** | Each ping shows one of them at random |
| **Icons** | PNGs of any size, fitted into 64x64 without stretching. Fixed, random or in order |
| **Player count** | `<online>` and `<max>` work in every text, and the list under the count is yours |
| **Maintenance** | Its own MOTD and a gray icon. Only the players you allow can join, and it survives a restart |
| **Old versions** | Tells an outdated client which version to use, in place of the player count |
| **Player heads** | `<skin:name>` draws a head in the MOTD on 1.21.9 to 1.21.11. Other versions get a line without it, centered again |

The texts are prepared when the settings load, so a ping does almost no work.

## Use

| Command | Permission | What it does |
|---|---|---|
| `/motd reload` | `motd.reload` | Reads `config.toml` and the icons again |
| `/maintenance on`, `off` | `motd.maintenance` | Closes or opens the network |
| `/maintenance allow`, `deny` `<player>` | `motd.maintenance` | Changes who can join during maintenance |
| `/maintenance status` | `motd.maintenance` | Shows the state and the list |

Players with `motd.maintenance.bypass` can always join.

Every text can be changed in [`config.toml`](src/main/resources/config.toml), without a restart. If the file
has an error, the reload is refused and the previous settings stay.

The list of allowed players goes by name, so keep `online-mode` on or use a login plugin.

## Tested on

Velocity 3.5.1 and 4.4.1. The image is drawn from real answers of the plugin on 3.5.1.

A resource pack that changes the font also changes the letter widths, and the game does not tell the proxy.

## Develop

```bash
./gradlew build
./gradlew spotlessApply
```

If a line looks off center, [open an issue](https://github.com/SopaNetwork/motd/issues/new) with the text.

## License

Copyright (C) 2026 SopaNetwork. Released under the [GNU AGPL 3.0](LICENSE): if you distribute a
modified version, or offer one as an online service, you must share its source.

Not affiliated with Mojang, Microsoft or PaperMC.
