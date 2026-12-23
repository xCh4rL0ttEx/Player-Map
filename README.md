<img src="images/banner.png" alt="Player Map: a minimap for the corner of your screen">

# Player Map

A minimap for Minecraft Java 26.3. It sits in the corner of your screen and shows the land around you, other players, mobs and caves.

This is the mod, for players using Fabric. A plugin for servers is coming next.

<img src="images/minimap.png" alt="The minimap in the top left corner, with coordinates under it">

This is a drawn preview, so it may look slightly different in the game.

## What it does

- Shows the ground around you, with hills shaded and deep water darker
- Turns as you turn, or stays with north at the top
- Switches to a cave map when you're underground or in the Nether
- Dots for other players (white), hostile mobs (red) and other mobs (green)
- Five zoom levels, from 32 to 128 blocks across
- Your coordinates underneath

Players who are sneaking or invisible don't show on the map.

## Installing

You need Minecraft Java 26.3 and Java 25.

1. Install [Fabric](https://fabricmc.net/use/installer/) and put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder
2. Download the `.jar` from [Releases](https://github.com/xCh4rL0ttEx/Player-Map/releases)
3. Put it in your `mods` folder and start the game

## Keys

You can change these in Options, Controls, Key Binds, under Player Map.

| Key | What it does |
|---|---|
| `M` | Show or hide the map |
| `=` and `-` | Zoom in and out |
| `B` | Move to the next corner |
| `N` | Turn with you, or keep north up |
| `H` | Players and mobs, players only, or neither |
| `V` | Cave map on or off |

## Settings

Your choices are saved in `config/player-map.json`. Two things can only be changed in there: `size` (60 to 160) and `showCoords`. Restart the game after editing it.

## Playing on servers

Some servers don't allow maps that show players, mobs or caves. Check the rules first, and press `H` and `V` to turn those off.

The Player Map plugin will let servers turn off players, mobs, caves or the whole map for everyone using this mod.

## Building it

The mod is written in Kotlin and Java. Kotlin is packed inside the `.jar`, so players don't need to install it.

You need Java 25.

```
./gradlew build
```

The `.jar` will be in `mod/build/libs`.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

See [LICENSE](LICENSE) for what you can do with the code.
