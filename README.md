<img src="images/banner.png" alt="Player Map: a minimap for the corner of your screen">

# Player Map

A minimap for Minecraft Java 26.3. It sits in the corner of your screen and shows the land around you, other players, mobs and caves.

There are two parts, and each works without the other:

| | Who it's for | What it does |
|---|---|---|
| **Mod** | Players using Fabric | Shows the map |
| **Plugin** | Servers running Paper | Chooses what the map can show there, and tells it where your bed and homes are |

The plugin doesn't show a map by itself. Players need the mod for that.

<img src="images/minimap.png" alt="The minimap in the top left corner, with a compass and a clock beside it and coordinates under it">

This is a drawn preview, so it may look slightly different in the game.

## What it does

- Shows the ground around you, with hills shaded and deep water darker
- Turns as you turn, or stays with north at the top
- Switches to a cave map when you're underground or in the Nether
- Mobs show as small pictures of their face, taken from your game, so resource packs change them too
- The edge of each face tells you what it is: hostile (red), boss (purple, and bigger), water animal (cyan) or other animal (yellow)
- White dots for other players
- Your homes, on servers with [Player Homes](https://github.com/xCh4rL0ttEx/Player-Homes)
- Your waypoints, if you have the [Player Waypoints](https://github.com/xCh4rL0ttEx/Player-Waypoints) mod
- Pick the colour of your own arrow
- Five zoom levels, from 32 to 128 blocks across
- Your coordinates underneath
- A compass and a clock beside the map
- The compass can point to world spawn or to your bed

Fish, horses and camels are shown from the side, because that's where their eyes are. A mob from another mod shows as a coloured dot if its face can't be made.

Players who are sneaking or invisible don't show on the map.

## The compass and clock

They're the game's own compass and clock, so resource packs change them too. You don't need to carry either item. Press `U` to choose where the compass points, and `I` to turn the clock on or off.

- **World spawn** works everywhere.
- **Your bed** (or respawn anchor) works in single player, and on servers with the Player Map plugin. On other servers, the map remembers your bed the next time you set your spawn there with the mod on.

The compass spins when it has nowhere to point, like when you don't have a bed or it's in another dimension. The clock spins in the Nether and the End, like the normal one.

They sit next to the top of the map. When the map is on the right of your screen, they move to its left side.

## Homes and waypoints

A little house marks each of your homes. The server needs Player Homes 0.2.0 or newer and the Player Map plugin for that, and only you see yours.

Waypoints show as a coloured square with a letter. They come from the Player Waypoints mod.

Anything too far away sits on the edge of the map, so you know which way to go. Press `R` to choose which ones you see.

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
| `U` | Compass to world spawn, to your bed, or off |
| `I` | Clock on or off |
| `R` | Homes and waypoints, only one of them, or neither |

## Settings

Your choices are saved in `config/player-map.json`. Two things can only be changed in there: `size` (60 to 160) and `showCoords`. `J` goes through nine arrow colours, but `arrowColour` in there takes any hex colour, like `"#8a5bc0"`. `compass` can be `spawn`, `bed` or `off`, and `clock` can be `true` or `false`. If you've set your spawn on a server without the plugin, `beds` keeps where it was. Restart the game after editing it.

## Playing on servers

Some servers don't allow maps that show players, mobs or caves. Check the rules first, and press `H` and `V` to turn those off.

## The server plugin

For servers running Paper 26.3 and Java 25. Download `Player-Map-Plugin` from [Releases](https://github.com/xCh4rL0ttEx/Player-Map/releases), put it in your `plugins` folder and restart.

Everything is allowed until you block it. Changes reach players' maps straight away.

| Command | What it does |
|---|---|
| `/playermap` | Opens a menu to allow or block the map, players, mobs, caves, compass, clock, homes and waypoints |
| `/playermap who` | Lists players online with the mod |
| `/playermap reload` | Reloads the config |

It also tells each player's map where their own bed and homes are. Nobody else's map gets it.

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
