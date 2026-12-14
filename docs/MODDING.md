# For mod developers

[← Back to the README](../README.md)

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

## Working on Can't Touch This itself

The integrations (`compat/`) use classes from Cursed Fate and Curios. So that the project builds without those mods, it compiles against small **stubs** in `src/stubs/java`: placeholder copies of only the classes and fields it uses. They are never put in the mod jar; in game the real mods provide the real classes.

If you use something new from one of those mods, add it to the stubs with **exactly** the same signature as the real mod (class or interface, static or not, field and parameter types). A mismatch still compiles, but crashes in game. To check, compile the `compat/` classes once against the real jars and compare the output of `javap -c`.

To try the integrations in game, put the mods' jars in `libs/` (see [Building from source](../README.md#building-from-source)).
