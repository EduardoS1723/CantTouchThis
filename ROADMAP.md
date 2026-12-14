# Can't Touch This: roadmap

## Done
- **Groups** in `groups.json` blocking whole mods, single items, wildcards (`*`) and exceptions
- **Everything a player could do with a blocked thing**: using, placing, breaking, attacking, interacting, wearing armor
- **Commands** (`/ctt`), with members saved in the world
- **`default_groups`** given to new players on their first join
- **Optional client install** with red X marks and tooltips on restricted items
- **Tags** (`#minecraft:stairs`) in `blocked_items` and `allowed_items`
- **Curios**: blocked items can't be worn in curio slots
- **Cursed Fate (JJK)**: `cursedfate_non_sorcerer` (no technique, no levels) and `cursedfate_mastery_cap` (per-mastery caps)
- **`mods.txt`** next to `groups.json`: every installed mod A to Z, with its id and item count
- **Builds with no other mods downloaded** (compile-only stubs), docs split into README, [Compatibility](docs/COMPATIBILITY.md) and [For mod developers](docs/MODDING.md)
- **Java API** for other mods (`CantTouchThisApi`, `PlayerGroupChangedEvent`)
- **Performance**: cached checks and texture-drawn X marks (≈0.01% server, ≈0.24% client in the worst case, measured with spark)

## Decided against
- **Blocking crafting.** Players may craft items they can't use, e.g. to give them to a friend.
- **A dedicated Roundabout switch.** Stands are only gained through Stand Arrows and Discs, so blocking those items is enough (see [Compatibility](docs/COMPATIBILITY.md#roundabout-jojo)).

## On hold (will be made if someone asks)
- **LuckPerms / permissions**: put players in groups through permission nodes like `canttouchthis.group.newbie`.
- **Passive inventory items**: items that work just from being anywhere in the inventory. Will be handled per mod when one turns up.

## Ideas, low priority
- **Per-action rules**: choose which actions a group blocks (e.g. may place a block but not use it).
