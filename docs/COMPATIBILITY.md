# Compatibility with other mods

[← Back to the README](../README.md)

Can't Touch This works with **any mod** that adds items, blocks or creatures: just put its mod id in `blocked_mods` (see [The config file](../README.md#the-config-file)). This page covers mods that need a tip or have extra settings.

**Contents**
- [Roundabout (JoJo)](#roundabout-jojo)
- [Cursed Fate (JJK)](#cursed-fate-jjk)
  - [Making players not sorcerers](#making-players-not-sorcerers)
  - [Capping masteries](#capping-masteries)
- [Curios](#curios)
- [What is not blocked](#what-is-not-blocked)

---

## Roundabout (JoJo)

📄 Example: [08-roundabout.json](examples/08-roundabout.json)

Making players "not worthy" of a Stand.

In Roundabout, players get a Stand by using a Stand Arrow or a Stand Disc. To stop a group from getting Stands, block those items:

```json
"unworthy": {
  "blocked_items": ["roundabout:stand_arrow", "roundabout:stand_beetle_arrow", "roundabout:*_disc"]
}
```

Players can still carry arrows and discs, but can't use them on themselves. By default Roundabout doesn't let players shoot Stand Arrows at other players (`can_awaken_other_players_with_arrows: false`), so leave that setting off. Since a Stand can only be gained through these items, blocking them is all that's needed.

## Cursed Fate (JJK)

📄 Example: [07-cursed-fate.json](examples/07-cursed-fate.json)

### Making players not sorcerers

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

### Capping masteries

`cursedfate_mastery_cap` sets the highest level members can reach in each mastery. Cursed Fate's maximum is 100, so the cap works like a percentage. Allowed caps are `0`, `20`, `40`, `60`, `80` and `100`, where `0` means none at all.

| Name            | What it caps                                                     |
| --------------- | ---------------------------------------------------------------- |
| `level`         | The main Cursed Fate level, and so the extra max health it gives |
| `melee`         | Melee (strength) mastery                                         |
| `weapon`        | Weapon mastery                                                   |
| `cursed_energy` | Cursed energy mastery and its extra max cursed energy            |
| `innate`        | Technique (innate) mastery                                       |
| `*`             | Every mastery above; named ones override it                      |

```json
"apprentice": {
  "cursedfate_mastery_cap": { "*": 40, "melee": 60, "innate": 20 }
}
```

This apprentice group can reach level 40 in everything, except melee (60) and technique mastery (20).

- A player **above the cap** is brought down to it when they join the group. Below it, they keep levelling normally until they reach it.
- In **several groups**, the **lowest** cap wins.
- It works with or without `cursedfate_non_sorcerer`. A non-sorcerer is always kept at level 0.

## Curios

📄 Example: [09-curios.json](examples/09-curios.json)

Rings, necklaces, belts and other worn accessories, e.g. from Artifacts.

Blocked items **can't be worn in curio slots**, just like blocked armor: equipping them is refused, and ones already worn are moved back to the inventory. A curio only works while worn, so its effects stop. Cosmetic slots are not affected, since they give no effects. Works for every mod that uses Curios (e.g. Artifacts); just block its items or mod as usual.

## What is not blocked

- **Crafting** is allowed on purpose: a player can craft an item they can't use, e.g. to give it to a friend.
- Effects that work just from **having an item anywhere in the inventory** (some passive charms). These will be handled per mod if one turns up (see the [roadmap](../ROADMAP.md)).
