<img src="src/main/resources/assets/random-drops/icon.png" width="128" align="right" alt="Logo: a grass block with a question mark next to a diamond">

# Random Drops

Every block drops something else. Sand might drop diamonds, and diamond ore might drop cobblestone. Try to beat Minecraft anyway.

A Fabric mod for Minecraft 26.3 and newer. Only the server needs it, together with [Fabric API](https://modrinth.com/mod/fabric-api). It also works in singleplayer. Players who have a challenge mod installed see at the top right that it is on.

## How it works

- The same block always drops the same item, so you learn as you go.
- Every start shuffles everything again. What you learned last time is worth nothing. A server restart in the middle of a run changes nothing.
- The first time someone breaks a block, the screen says what it drops.
- Every block drops exactly one item. Blocks that need the right tool still need it.
- Dirt, grass block or short grass always gives a log, and so does sand, cactus or dead bush. So nobody is stuck without wood, but you have to find out which one.
- Items that survival players cannot get, such as spawn eggs and command blocks, never drop.
- Mobs, chests and crafting stay normal. Shulker boxes do too, so their contents are safe.

## Commands

It is off until an operator starts it.

| Command | What it does |
|---|---|
| `/challenge start random-drops` | A new run with new drops, for everyone |
| `/challenge start random-drops <players>` | For these players only |
| `/challenge stop random-drops` | Everything drops its normal items again |
| `/randomdrops` | What you all found out so far |
| `/randomdrops find <text>` | Searches it, for blocks and for items |
| `/randomdrops shuffle` | Shuffles in the middle of a run |

When it is on for everyone, blocks broken by explosions, water and pistons count too.

## Build

Needs Java 25. `./gradlew build` puts the mod in `build/libs`.

## More challenges

This mod is part of [Panic's Challenges](https://github.com/navaneethkrishna30/panics-challenges), a modpack with all of them.

## License

[MIT](LICENSE.txt). You can freely use, copy, change and share this mod, also in your own mods, modpacks and videos. In return, credit it with a link to this repository: <https://github.com/navaneethkrishna30/random-drops>. The license text has that link, so keep the text with every copy.
