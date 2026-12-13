# Mob Cards

[中文说明](README.md) | English

Stackable cards that capture creatures and release them anywhere, with the full stored state. Cards reuse the creature data format and restoration logic of [Bottled Mobs](https://github.com/Civinar-Riley/bottledmobs), which is a required dependency.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.268 or later in the 21.1 line
- [Bottled Mobs](https://github.com/Civinar-Riley/bottledmobs) 1.4.7 or later
- Java 21

## How it works

- **Capturing:** right-click or left-click a creature with an empty card. The card takes one slot from the stack and keeps the creature's NBT, custom name, variant, baby state, and any riders as a single group.
- **Releasing:** right-click with a filled card. Right-clicking a block that has its own interaction keeps that interaction. The card only clears after every member of the group has entered the world.
- **Jar transfer:** right-click an empty Bottled Mobs jar with a filled card to move the creature (or the whole group) into the jar. The jar becomes a bottled-mob jar and the card returns as a blank.
- **Stacking:** blank cards stack to 64. A filled card is a single item.
- **Attacking:** a card in the main hand never deals a normal attack; filled cards block the hit without releasing. Cards in the off hand do nothing.

## Getting cards

- Craft four cards from paper and a copper ingot.
- Every player receives two blank cards the first time they join in survival or adventure mode.
- Dungeon and abandoned mineshaft chests have an 8% chance to add one or two cards.
- Cartographer apprentices sell two cards for four emeralds.

## Configuration

`config/mobcards-server.toml`:

| Key | Default | Meaning |
| --- | --- | --- |
| `capture.allowGroupCapture` | `true` | Capture a creature together with everything riding it |
| `starter.starterCards` | `2` | Blank cards given on first join, `0` disables |

## Building

The Bottled Mobs jar is not published to a public Maven, so the released jar lives in `libs/` and is compiled against but never bundled.

```
./gradlew build
```

Run the development client with `./gradlew runClient`, a development server with `./gradlew runServer`, and the game tests with `./gradlew runGameTest`.

## License

MIT. Creature capture data and restoration logic are provided by Bottled Mobs, also MIT.
