# Can't Touch This

A Minecraft Forge **1.20.1** mod for servers that decides **which players can use which mods**.

---

## How it works

1. **You make groups.** A group is a list of things its members can't use, for example "everything from Create".
2. **You put players in groups** with a command, or automatically when they join for the first time.
3. **That's it.** Players in a group **can still pick up and carry** blocked items, but they **can't use them in any way**:
   - can't right-click with them (eat, throw, use tools)
   - can't place or break their blocks
   - can't open or click that mod's machines
   - can't attack with them
   - can't wear them as armor (they go back into the inventory)
   - can't right-click that mod's creatures or vehicles

   When they try, a red message appears above their hotbar:
   > *Your group 'no_tech' can't use Create things*

**Who needs to install it?**
- **The server:** yes, always.
- **Players:** optional. Players who install it see a **red ✖ on restricted items** (in the hotbar and when hovering in the inventory) and a red line in the item's tooltip. Players without it can still join and are still restricted.

**Operators (admins)** ignore all restrictions by default. You can turn that off in the config.

---

## Commands

All commands need operator permission.

| Command | What it does |
|---|---|
| `/ctt group add <player> <group>` | Put a player in a group |
| `/ctt group remove <player> <group>` | Take a player out of a group |
| `/ctt group list <player>` | Show a player's groups |
| `/ctt groups` | Show all groups, and which ones new players get |
| `/ctt reload` | Reload the config file without restarting |

---

## The config file

Location: `config/canttouchthis/groups.json`. It's created automatically the first time the server starts.

```json
{
  "ops_bypass": true,
  "default_groups": ["newbie"],
  "groups": {
    "newbie": {
      "blocked_mods": ["create*"],
      "blocked_items": ["minecraft:tnt"],
      "allowed_items": ["create:wrench"]
    },
    "no_magic": {
      "blocked_mods": ["ars_nouveau", "botania"]
    }
  }
}
```

### Settings

| Setting | Meaning |
|---|---|
| `ops_bypass` | `true` = operators ignore all restrictions. `false` = operators are restricted too (useful for testing). |
| `default_groups` | Groups given to a player **the first time they ever join**. Existing players are not affected. If you remove someone from a group, they won't get it back. |
| `groups` | Your groups. The name (e.g. `newbie`) may only use `a-z`, `0-9` and `_`. |

### Inside a group

| Field | Meaning | Example |
|---|---|---|
| `blocked_mods` | Block **everything** from these mods (by mod id) | `"create"` |
| `blocked_items` | Block **single items** (or a whole **tag**) from any mod | `"minecraft:tnt"`, `"#minecraft:wool"` |
| `allowed_items` | Exceptions: these stay usable even if blocked above (ids or **tags**) | `"create:wrench"`, `"#minecraft:stairs"` |
| `cursedfate_non_sorcerer` | `true` = members can't be Cursed Fate sorcerers (see below) | `true` |
| `cursedfate_mastery_cap` | Highest level members can reach in each Cursed Fate mastery (see below) | `{"melee": 40}` |

### Wildcards (`*`)

`*` means "anything":
- `"create*"` blocks Create **and its add-ons** (`create_enchantment_industry`, `createaddition`, ...)
- `"minecraft:iron_*"` blocks every iron item (iron sword, iron pickaxe, iron helmet, ...)

### Tags (`#`)

Minecraft and mods sort their items and blocks into **tags**: named lists such as `#minecraft:stairs`, `#minecraft:slabs` or `#forge:glass`. Mods fill these in themselves, so a tag covers every mod's blocks of that kind without you knowing any ids. Use a tag in `blocked_items` or `allowed_items` by starting it with `#`.

**Allow a banned mod's building blocks.** The player can't use anything from Create except its stairs, slabs, walls and glass:

```json
"no_create": {
  "blocked_mods": ["create"],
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
- **Finding item ids:** press `F3 + H` in game to show item ids in tooltips (e.g. `create:cogwheel`). The part before `:` is the mod id.
- After editing the file, run `/ctt reload`. If the file has a mistake, the old groups stay active and the command tells you what's wrong.
- Group members are saved in the world, so they stay after restarts.

---

## Compatibility with other mods

Works with **any mod** that adds items, blocks or creatures. Nothing special is needed: just put its mod id in `blocked_mods`.

### Create
Machines keep running on their own; only players are restricted. Blocking `create:wrench` (or the whole mod) is enough to stop a player from building or changing contraptions.

### Roundabout (JoJo mod), making players "not worthy"
In Roundabout, players get a Stand by using a Stand Arrow or a Stand Disc. To stop a group from getting Stands, block those items:

```json
"unworthy": {
  "blocked_items": ["roundabout:stand_arrow", "roundabout:stand_beetle_arrow", "roundabout:*_disc"]
}
```

Players can still carry arrows and discs, but can't use them on themselves. By default Roundabout doesn't let players shoot Stand Arrows at other players (`can_awaken_other_players_with_arrows: false`), so leave that setting off. Since a Stand can only be gained through these items, blocking them is all that's needed.

### Cursed Fate JJK, making players "not sorcerers"
Add `"cursedfate_non_sorcerer": true` to a group:

```json
"non_sorcerer": {
  "cursedfate_non_sorcerer": true
}
```

Players in that group:
- **get no technique**: the technique Cursed Fate rolls on join is removed, and so is one given by a command
- **gain no Cursed Fate XP or levels**, so they don't get the extra max health from levelling (XP or levels they already had are reset)
- can still do everything else in Cursed Fate

If a player **leaves** the group, they roll a new technique right away, like a new player.

Put the group in `default_groups` to stop new players from ever getting a technique.

#### Capping masteries
`cursedfate_mastery_cap` sets the highest level members can reach in each mastery. Cursed Fate's maximum is 100, so the cap works like a percentage. Allowed caps are `0`, `20`, `40`, `60`, `80` and `100`, where `0` means none at all.

| Name | What it caps |
|---|---|
| `level` | The main Cursed Fate level, and so the extra max health it gives |
| `melee` | Melee (strength) mastery and its melee damage bonus |
| `weapon` | Weapon mastery and its weapon damage bonus |
| `cursed_energy` | Cursed energy mastery and its extra max cursed energy |
| `innate` | Technique (innate) mastery and its technique damage bonus |
| `*` | Every mastery above; named ones override it |

```json
"apprentice": {
  "cursedfate_mastery_cap": { "*": 40, "melee": 60, "innate": 20 }
}
```

This apprentice group can reach level 40 in everything, except melee (60) and technique mastery (20).

- A player **above the cap** is brought down to it when they join the group. Below it, they keep levelling normally until they reach it.
- In **several groups**, the **lowest** cap wins.
- It works with or without `cursedfate_non_sorcerer`. A non-sorcerer is always kept at level 0.

### Curios (rings, necklaces, belts...)
Blocked items **can't be worn in curio slots**, just like blocked armor: equipping them is refused, and ones already worn are moved back to the inventory. A curio only works while worn, so its effects stop. Cosmetic slots are not affected, since they give no effects. Works for every mod that uses Curios (e.g. Artifacts); just block its items or mod as usual.

### Things this mod does **not** block
- **Crafting** is allowed on purpose: a player can craft an item they can't use, e.g. to give it to a friend.
- Effects that work just from **having an item anywhere in the inventory** (some passive charms). These will be handled per mod if one turns up. See [ROADMAP.md](ROADMAP.md).

---

## For mod developers

Can't Touch This has a small, stable API in `com.clonic.canttouchthis.api`. Everything outside that package is internal.

**Checking a player** (server side; silent, cached and cheap, honours `ops_bypass`):

```java
if (ModList.get().isLoaded("canttouchthis") && !CantTouchThisApi.canUse(player, stack)) {
    return; // this player's groups don't allow the item
}
```

| Method | What it does |
|---|---|
| `canUse(player, ItemStack / BlockState / Entity)` | Can this player use it? |
| `blockingGroup(player, stack)` | Which group blocks the item, if any |
| `definedGroups()` | Every group in `groups.json` |
| `groupsOf(server, uuid)` | Groups a player is saved in (works offline) |
| `activeGroups(player)` | Groups currently restricting an online player (empty for bypassing ops) |
| `isInGroup(server, uuid, group)` | Is the player saved in this group? |
| `addToGroup(server, uuid, group)` / `removeFromGroup(...)` | Same as `/ctt group add/remove` |

**Reacting to changes:** `PlayerGroupChangedEvent` fires on the Forge event bus whenever a player joins or leaves a group, whether by command, `default_groups` or the API.

Since most mods will treat Can't Touch This as optional, keep calls to the API in a class that's only loaded when `ModList.get().isLoaded("canttouchthis")` is true.

---

## Building from source

The integrations compile against other mods, which are **not** included in this repository. Download these Forge 1.20.1 jars into a `libs/` folder next to `build.gradle`:

- **Cursed Fate** and its dependencies: GeckoLib, Photon, LDLib, Kleiders Custom Renderer API, playerAnimator
- **Curios API**

Then run `./gradlew build`. Every jar in `libs/` is also loaded by `./gradlew runClient` / `runServer` for testing, so any mod you add there for testing (e.g. Artifacts) needs its own dependencies in `libs/` too.

All integrations are optional. To check that Can't Touch This works on its own, start without the `libs/` mods: `./gradlew runServer -PwithoutLibs`.
