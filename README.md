# Arcade Mod

Playable arcade machines for Minecraft 1.21.4, on Fabric, Forge, NeoForge and Quilt.

Place a machine, insert coins, play the game on its screen, and win tickets. Trade the tickets for prizes at the prize counter.

![The machines for Snake, Tetris, Pac-Man, Pong and Space Invaders, and the prize counter](docs/machines.png)

This is a fork of [KenLPham/ArcadeMod](https://github.com/KenLPham/ArcadeMod) by SuperHB, which ended with Minecraft 1.12.2.

## Download

The easiest way is an installer. It asks for your mod loader, downloads the right files, checks them, and puts them into your mods folder.

- **Windows.** Download [arcade-mod-installer.cmd](https://github.com/LoganHCDE/ArcadeMod/releases/latest/download/arcade-mod-installer.cmd) and double-click it. Windows may warn you about a downloaded script. Choose "Run", or "More info" and then "Run anyway".
- **Linux and macOS.** Run this in a terminal:

  ```sh
  curl -fsSLO https://github.com/LoganHCDE/ArcadeMod/releases/latest/download/arcade-mod-installer.sh
  sh arcade-mod-installer.sh
  ```

To install by hand, put the jar for your loader into the `mods` folder:

| Loader | Minimum version | File | Also needed |
| --- | --- | --- | --- |
| Fabric | 0.16.10 | [arcademod-fabric-1.21.4-3.0.0.jar](https://github.com/LoganHCDE/ArcadeMod/releases/download/v3.0.0/arcademod-fabric-1.21.4-3.0.0.jar) | [Fabric API](https://modrinth.com/mod/fabric-api/version/0.119.4+1.21.4) 0.119.4 |
| Quilt | 0.28.0 | [arcademod-quilt-1.21.4-3.0.0.jar](https://github.com/LoganHCDE/ArcadeMod/releases/download/v3.0.0/arcademod-quilt-1.21.4-3.0.0.jar) | [Fabric API](https://modrinth.com/mod/fabric-api/version/0.119.4+1.21.4) 0.119.4 |
| Forge | 54.1.0 | [arcademod-forge-1.21.4-3.0.0.jar](https://github.com/LoganHCDE/ArcadeMod/releases/download/v3.0.0/arcademod-forge-1.21.4-3.0.0.jar) | |
| NeoForge | 21.4.121 | [arcademod-neoforge-1.21.4-3.0.0.jar](https://github.com/LoganHCDE/ArcadeMod/releases/download/v3.0.0/arcademod-neoforge-1.21.4-3.0.0.jar) | |

On a server, the server and every player need the mod. The installers also work for servers: give them the server folder.

## The machines

| Machine | Coins per game | Tickets |
| --- | --- | --- |
| Snake | 1 | 1 for every 10 points |
| Tetris | 2 | 1 for every row |
| Pac-Man | 4 | 1 for every 200 points |
| Pong | 1 | 10 for a win |
| Space Invaders | 4 | 1 for every 200 points |

Games are free in creative mode. If you close the machine in the middle of a game, you get the tickets you won so far. If you close it before you start, you get your coins back. Disconnecting from the server or being kicked in the middle of a game pays nothing.

Use the arrow keys and Enter. Pong uses the mouse. You can change the keys in the controls menu, and the volume in the settings of the machine.

A machine that gets a redstone signal lights up. Server owners can make the signal a requirement, see below.

| | |
| --- | --- |
| ![Snake](docs/snake.png) | ![Tetris](docs/tetris.png) |
| ![Pac-Man](docs/pacman.png) | ![Pong](docs/pong.png) |
| ![Space Invaders](docs/space_invaders.png) | ![The prize counter](docs/prize_counter.png) |

## Recipes

All recipes are in the recipe book.

| Item | Recipe |
| --- | --- |
| Coin | 4 gold nuggets in a square |
| Snake | Black wool, 2 white wool at the sides, glass pane at the top, redstone at the bottom |
| Tetris | Blue wool, glass pane at the top, redstone at the bottom |
| Pac-Man | Yellow wool around an empty center, glass pane at the top, redstone at the bottom |
| Pong | Planks in the corners, a row of yellow wool, glass pane at the top, redstone at the bottom |
| Space Invaders | Blue wool, 2 black wool at the sides, glass pane at the top, redstone at the bottom |
| Prize counter | Iron ingots, glass pane in the center, redstone at the bottom |

## Configuration

The files are in `config/arcademod`. The mod creates them when it starts.

**config.json** has the rules of the world or server.

| Option | Default | Effect |
| --- | --- | --- |
| `disableCoins` | `false` | Games are free for everyone |
| `requireRedstone` | `false` | Machines only work with a redstone signal |

**prizelist.json** has the prizes. An entry needs an item and its price in tickets. `components` is optional and uses the same format as item components in recipes:

```json
{
	"prizes": [
		{"item": "minecraft:diamond", "cost": 128},
		{"item": "minecraft:diamond_sword", "components": {"minecraft:enchantments": {"levels": {"minecraft:sharpness": 5}}}, "cost": 500}
	]
}
```

**client.json** has the volume of the machines and `disableUpdateNotification`.

Restart the game or server after a change.

## What changed since 1.12.2

- Every machine and plushie is its own item, so recipes, commands and data packs can use them directly.
- The server takes the coins, limits the tickets by play time, and sells the prizes. The old version trusted whatever the client asked for.
- `requireRedstone` works. The old version had the option but ignored it.
- The Space Invaders machine has a recipe.
- Many bugs in the games are fixed. The [release notes](https://github.com/LoganHCDE/ArcadeMod/releases) list them.
- Worlds from 1.12.2 can't be upgraded. The blocks and items have new names.
- The unfinished Donkey Kong and Coin Pusher machines are gone. They were hidden in the old version.

## Building

You need JDK 21.

```sh
./gradlew build release
```

The jars and installers are in `build/release`. The code that all loaders share is in `common`, and each loader has a small module of its own. Quilt has no API of its own for 1.21.4, so its jar has the Fabric code with Quilt metadata.

The machine models are made from the OBJ files in `tools/models`. Run `node tools/convert-models.mjs` after you change one.

## Credits

- SuperHB (KenLPham) made the original mod.
- fredkotze made the Space Invaders machine.
- mcBegins2Snow translated it to Chinese.

The mod is licensed under the [GNU General Public License v3.0](LICENSE).
