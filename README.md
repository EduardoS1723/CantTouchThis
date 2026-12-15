<img src="src/main/resources/logo.png" alt="Can't Touch This logo" width="160" align="right">

# Can't Touch This

A Minecraft Forge **1.20.1** mod for servers that decides **which players can use which mods**.

**More docs:** [Compatibility with other mods](docs/COMPATIBILITY.md) · [For mod developers](docs/MODDING.md) · [Roadmap](ROADMAP.md)

---

## How it works

1. **You make groups.** A group is a list of things its members can't use, for example "everything from Ice And Fire".
2. **You put players in groups** with a command, or automatically when they join for the first time.
3. **That's it.** Players in a group **can still pick up and carry** blocked items, but they **can't use them in any way**:
   - can't right-click with them (eat, throw, use tools)
   - can't place or break their blocks
   - can't open or click that mod's machines
   - can't attack with them
   - can't wear them as armor (they go back into the inventory)
Don't worry you can customize this part and create exceptions!

   When they try, a red message appears above their hotbar:
   > *Your group 'newbie' can't use Ice and Fire things*

**Who needs to install it?**
- **The server:** yes, always.
- **Players:** optional. Players who install it see a **red ✖ on restricted items** (in the hotbar and when hovering in the inventory) and a red line in the item's tooltip. Players without it can still join and are still restricted.

**Operators (admins)** are restricted like everyone else by default, so you can test your groups yourself. To let them ignore all restrictions, set `"ops_bypass": true` in the config.

---

## Commands

All commands need operator permission.

| Command                              | What it does                                    |
| ------------------------------------ | ----------------------------------------------- |
| `/ctt group add <player> <group>`    | Put a player in a group                         |
| `/ctt group remove <player> <group>` | Take a player out of a group                    |
| `/ctt group list <player>`           | Show a player's groups                          |
| `/ctt groups`                        | Show all groups, and which ones new players get |
| `/ctt reload`                        | Reload the config file without restarting       |

---

## The config file

Location: `config/canttouchthis/groups.json`. It's created automatically the first time the server starts.

```json
{
  "ops_bypass": false,
  "default_groups": ["newbie"],
  "groups": {
    "newbie": {
      "blocked_mods": ["iceandfire*"],
      "blocked_items": ["minecraft:tnt"],
      "allowed_items": ["iceandfire:dragonbone_sword_fire"]
    },
    "no_iron": {
      "blocked_items": ["minecraft:iron_*", "minecraft:raw_iron*", "minecraft:*_iron_ore", "#forge:ingots/iron"],
      "allowed_items": ["minecraft:iron_bars", "minecraft:iron_door", "minecraft:iron_trapdoor"]
    }
  }
}
```

What the two groups do:
- **`newbie`** can't use anything from Ice and Fire or its add-ons (`iceandfire*`), or TNT. The one exception is the fire dragonbone sword.
- **`no_iron`** can't use iron: every `minecraft:iron_...` item (tools, armor, ingots, blocks...), raw iron and iron ore, plus any mod's iron ingot through the `#forge:ingots/iron` tag. Iron bars, doors and trapdoors stay allowed, so the group can still build with them.

### Ready-to-use examples

Prefer to learn by looking? Each file below is a complete `groups.json` you can copy into `config/canttouchthis/` and run `/ctt reload`. Each group's `"_about"` line explains what it does; Can't Touch This ignores those lines.

| Example | Shows how to |
| --- | --- |
| [01-block-one-mod.json](docs/examples/01-block-one-mod.json) | Block everything from one mod |
| [02-new-players.json](docs/examples/02-new-players.json) | Restrict every new player automatically (`default_groups`) |
| [03-exceptions.json](docs/examples/03-exceptions.json) | Block a mod but allow a few of its items |
| [04-wildcards.json](docs/examples/04-wildcards.json) | Cover many items or mods at once with `*` |
| [05-tags.json](docs/examples/05-tags.json) | Use `#tags`: allow building blocks, block all swords |
| [06-ranks.json](docs/examples/06-ranks.json) | Unlock mods rank by rank |
| [07-cursed-fate.json](docs/examples/07-cursed-fate.json) | Cursed Fate: non-sorcerers and mastery caps |
| [08-roundabout.json](docs/examples/08-roundabout.json) | Roundabout: keep a group from getting Stands |
| [09-curios.json](docs/examples/09-curios.json) | Curios: block worn accessories, with an exception |

### Settings

| Setting          | Meaning                                                                                                                                                    |
| ---------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `ops_bypass`     | `false` (default) = operators are restricted like everyone else. `true` = operators ignore all restrictions.                                               |
| `default_groups` | Groups given to a player **the first time they ever join**. Existing players are not affected. If you remove someone from a group, they won't get it back. |
| `groups`         | Your groups. The name (e.g. `newbie`) may only use `a-z`, `0-9` and `_`.                                                                                   |

### Inside a group

| Field                     | Meaning                                                                 | Example                                                   |
| ------------------------- | ----------------------------------------------------------------------- | --------------------------------------------------------- |
| `blocked_mods`            | Block **everything** from these mods (by mod id)                        | `"create"`                                                |
| `blocked_items`           | Block **single items** (or a whole **tag**) from any mod                | `"minecraft:tnt"`, `"#minecraft:wool"`                    |
| `allowed_items`           | Exceptions: these stay usable even if blocked above (ids or **tags**)   | `"iceandfire:dragonbone_sword_fire"`, `"#minecraft:stairs"` |

Some mods get extra settings (e.g. Cursed Fate). These are described in [Compatibility with other mods](docs/COMPATIBILITY.md).

### Wildcards (`*`)

`*` means "anything":
- `"iceandfire*"` blocks iceandfire 
- `"minecraft:iron_*"` blocks every iron item (iron sword, iron pickaxe, iron helmet, ...)

### Tags (`#`)

Minecraft and mods sort their items and blocks into **tags**: named lists such as `#minecraft:stairs`, `#minecraft:slabs` or `#forge:glass`. Mods fill these in themselves, so a tag covers every mod's blocks of that kind without you knowing any ids. Use a tag in `blocked_items` or `allowed_items` by starting it with `#`.

**Allow a banned mod's building blocks.** The player can't use anything from Ice and Fire except its stairs, slabs, walls and glass:

```json
"no_iceandfire": {
  "blocked_mods": ["iceandfire"],
  "allowed_items": ["#minecraft:stairs", "#minecraft:slabs", "#minecraft:walls", "#forge:glass"]
}
```

**Block a kind of item from every mod.** This blocks all swords, vanilla and modded:

```json
"pacifist": {
  "blocked_items": ["#minecraft:swords"]
}
```

Good to know:
- A tag matches items, placed blocks (by their block tags **and** their item's tags) and creatures (entity tags). An item and its placed block always give the same answer.
- `allowed_items` wins over everything, tags included.
- **Finding tags:** press `F3` and look at a placed block: its block tags are listed on the right (lines starting with `#`). For items, a recipe viewer such as JEI shows tags, or look in the mod's jar under `data/<mod>/tags/`.
- If a mod's block isn't in any tag, list its id in `allowed_items` instead, or make your own tag with a small datapack (e.g. `data/myserver/tags/items/building.json`) and use `"#myserver:building"`.
- `*` doesn't work inside tags, and tags don't go in `blocked_mods` (it holds mod ids). Both give an error on `/ctt reload`.

### Good to know

- A player in **several groups** gets all of their restrictions combined.
- **Finding mod ids:** open `config/canttouchthis/mods.txt`. It lists every installed mod A to Z with its mod id and how many items it adds, and is rewritten on every server start.
- **Finding item ids:** press `F3 + H` in game to show item ids in tooltips. The part before `:` is the mod id.
- After editing the file, run `/ctt reload`. If the file has a mistake, the old groups stay active and the command tells you what's wrong.
- Group members are saved in the world, so they stay after restarts.

---

## Compatibility with other mods

Works with **any mod** that adds items, blocks or creatures. Some mods have tips or extra settings, e.g. Roundabout, Cursed Fate and Curios: see **[Compatibility with other mods](docs/COMPATIBILITY.md)**.

---

## Building from source

```
./gradlew build
```

That's all: no other mods need to be downloaded. The mod jar is in `build/libs/`.

Gradle itself needs **Java 17 or 21** to run (Gradle 8.8, used by Forge 1.20.1, doesn't run on newer Java). If your default Java is newer, point Gradle at an older one in your personal `~/.gradle/gradle.properties`, e.g. `org.gradle.java.home=/usr/lib/jvm/java-21-openjdk-amd64`. The mod itself is compiled with Java 17, which Gradle downloads automatically.

> **Testing with other mods:** `./gradlew runClient` / `runServer` start the game with only Can't Touch This. To try it together with other mods (e.g. to test the Cursed Fate or Curios support), put their Forge 1.20.1 jars **and those mods' own dependencies** in a `libs/` folder next to `build.gradle`. Every jar there is loaded into the test game, but never into the mod jar. To test without them again, add `-PwithoutLibs` (e.g. `./gradlew runServer -PwithoutLibs`).
>
> Why: the integrations use code from those mods, but building only needs small placeholder copies of it, kept in the repository (see [For mod developers](docs/MODDING.md#working-on-cant-touch-this-itself)). Actually running the integrations needs the real mods.

---

## License

Can't Touch This is free and open source software under the **[GNU General Public License v3.0 or later](LICENSE)**: you may use, study, change and share it, as long as anything you share that's based on it stays open source under the same license.
