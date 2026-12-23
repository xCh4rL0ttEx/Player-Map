<img src="images/banner.png" alt="Player Map: a minimap for the corner of your screen">

# Player Map

A minimap for Minecraft Java 26.3. It sits in the corner of your screen and shows the land around you, other players, mobs and caves.

There are two parts, and each works without the other:

| | Who it's for | What it does |
|---|---|---|
| **Mod** | Players using Fabric | Shows the map |
| **Plugin** | Servers running Paper | Chooses what the map can show there |

The plugin doesn't show a map by itself. Players need the mod for that.

<img src="images/minimap.png" alt="The minimap in the top left corner, with coordinates under it">

This is a drawn preview, so it may look slightly different in the game.

## What it does

- Shows the ground around you, with hills shaded and deep water darker
- Turns as you turn, or stays with north at the top
- Switches to a cave map when you're underground or in the Nether
- Mobs show as small pictures of their face, taken from your game, so resource packs change them too
- The edge of each face tells you what it is: hostile (red), boss (purple, and bigger), water animal (cyan) or other animal (yellow)
- White dots for other players
- Pick the colour of your own arrow
- Five zoom levels, from 32 to 128 blocks across
- Your coordinates underneath

Fish, horses and camels are shown from the side, because that's where their eyes are. A mob from another mod shows as a coloured dot if its face can't be made.

Players who are sneaking or invisible don't show on the map.

## Installing the mod

You need Minecraft Java 26.3 and Java 25.

1. Install [Fabric](https://fabricmc.net/use/installer/) and put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder
2. Download `Player-Map-Mod` from [Releases](https://github.com/xCh4rL0ttEx/Player-Map/releases)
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
| `J` | Change the colour of your arrow |

## Settings

Your choices are saved in `config/player-map.json`. Two things can only be changed in there: `size` (60 to 160) and `showCoords`. `J` goes through nine arrow colours, but `arrowColour` in there takes any hex colour, like `"#8a5bc0"`. Restart the game after editing it.

## Playing on servers

Some servers don't allow maps that show players, mobs or caves. Check the rules first, and press `H` and `V` to turn those off.

## The server plugin

For servers running Paper 26.3 and Java 25. Download `Player-Map-Plugin` from [Releases](https://github.com/xCh4rL0ttEx/Player-Map/releases), put it in your `plugins` folder and restart.

Everything is allowed until you block it. Changes reach players' maps straight away.

| Command | What it does |
|---|---|
| `/playermap` | Opens a menu to allow or block the map, players, mobs and caves |
| `/playermap who` | Lists players online with the mod |
| `/playermap reload` | Reloads the config |

You can give a world its own rules in `config.yml`:

```yaml
worlds:
  pvp:
    players: false
    caves: false
```

| Permission | What it's for | Who has it |
|---|---|---|
| `playermap.admin` | Using `/playermap` | Operators |
| `playermap.see.all` | Seeing everything, whatever the server blocks | Nobody |

This only works on the Player Map mod. It can't control other map mods, and someone could change the mod to ignore it, so don't rely on it to stop cheaters.

## Building it

Both parts are written in Kotlin and Java. Kotlin is packed inside the mod, and the server downloads it for the plugin.

You need Java 25.

```
./gradlew build
```

The `.jar` files will be in `plugin/build/libs` and `mod/build/libs`.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

See [LICENSE](LICENSE) for what you can do with the code.
