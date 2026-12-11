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
| `blocked_items` | Block **single items** from any mod | `"minecraft:tnt"` |
| `allowed_items` | Exceptions: these stay usable even if blocked above | `"create:wrench"` |

### Wildcards (`*`)

`*` means "anything":
- `"create*"` blocks Create **and its add-ons** (`create_enchantment_industry`, `createaddition`, ...)
- `"minecraft:iron_*"` blocks every iron item (iron sword, iron pickaxe, iron helmet, ...)

### Good to know

- A player in **several groups** gets all of their restrictions combined.
- **Finding ids:** press `F3 + H` in game to show item ids in tooltips (e.g. `create:cogwheel`). The part before `:` is the mod id.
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

Players can still carry arrows and discs, but can't use them on themselves. By default Roundabout doesn't let players shoot Stand Arrows at other players (`can_awaken_other_players_with_arrows: false`), so leave that setting off.

*A dedicated one-switch option (`"roundabout_unworthy": true`) is planned. See [ROADMAP.md](ROADMAP.md).*

### Cursed Fate JJK
*Planned:* stop a group from becoming a sorcerer. See [ROADMAP.md](ROADMAP.md).

### Things this mod does **not** block (yet)
- **Crafting** blocked items
- Effects that work just from **having an item in the inventory** (e.g. passive charms or curios)
