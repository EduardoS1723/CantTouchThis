package com.clonic.canttouchthis.api;

import com.clonic.canttouchthis.Restrictions;
import com.clonic.canttouchthis.config.Group;
import com.clonic.canttouchthis.config.GroupConfig;
import com.clonic.canttouchthis.data.GroupChanges;
import com.clonic.canttouchthis.data.GroupMembership;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Public API of Can't Touch This, for other mods. Everything outside the {@code api} package is internal
 * and may change without notice; this class and {@link PlayerGroupChangedEvent} are kept stable.
 *
 * <p>All methods are server side. The checks are silent (the player is not told anything) and honour
 * the {@code ops_bypass} setting, exactly like the mod's own checks. They're cached, so they're cheap
 * enough to call every tick.
 *
 * <p>Since Can't Touch This is optional for most mods, check {@code ModList.get().isLoaded("canttouchthis")}
 * before touching this class.
 */
public final class CantTouchThisApi {

    public static final String MODID = "canttouchthis";

    private CantTouchThisApi() {}

    // ---- Checks ----

    /** True if the player's groups allow them to use this item. Empty stacks are always allowed. */
    public static boolean canUse(ServerPlayer player, ItemStack stack) {
        return Restrictions.blockingGroup(player, stack) == null;
    }

    /** True if the player's groups allow them to use (interact with, break) this placed block. */
    public static boolean canUse(ServerPlayer player, BlockState state) {
        return Restrictions.blockingGroup(player, state) == null;
    }

    /** True if the player's groups allow them to interact with this entity (by its entity type). */
    public static boolean canUse(ServerPlayer player, Entity entity) {
        return Restrictions.blockingGroup(player, entity) == null;
    }

    /** The name of the group blocking this item for the player, if any. */
    public static Optional<String> blockingGroup(ServerPlayer player, ItemStack stack) {
        return Optional.ofNullable(Restrictions.blockingGroup(player, stack)).map(Group::name);
    }

    // ---- Groups ----

    /** Names of every group defined in groups.json. */
    public static Set<String> definedGroups() {
        return GroupConfig.groups().keySet();
    }

    /**
     * Groups the player is saved in, including ones no longer defined in groups.json.
     * Works for offline players. Doesn't consider ops_bypass; see {@link #activeGroups}.
     */
    public static Set<String> groupsOf(MinecraftServer server, UUID player) {
        return Set.copyOf(GroupMembership.get(server).groupsOf(player));
    }

    /**
     * Groups that currently restrict this online player: only defined ones, and none at all if the
     * player is an op and ops_bypass is on.
     */
    public static List<String> activeGroups(ServerPlayer player) {
        return Restrictions.activeGroups(player).stream().map(Group::name).toList();
    }

    /** True if the player is saved in this group (whether or not ops_bypass currently exempts them). */
    public static boolean isInGroup(MinecraftServer server, UUID player, String group) {
        return GroupMembership.get(server).groupsOf(player).contains(group);
    }

    // ---- Changes ----

    /**
     * Adds a player (online or offline) to a group, like {@code /ctt group add}. Saved in the world,
     * synced to their client, and fires {@link PlayerGroupChangedEvent}.
     *
     * @return false if they were already in it
     * @throws IllegalArgumentException if the group isn't defined in groups.json
     */
    public static boolean addToGroup(MinecraftServer server, UUID player, String group) {
        if (!GroupConfig.groups().containsKey(group)) {
            throw new IllegalArgumentException("Can't Touch This has no group '" + group + "'");
        }
        return GroupChanges.add(server, player, group);
    }

    /**
     * Removes a player (online or offline) from a group, like {@code /ctt group remove}.
     * Fires {@link PlayerGroupChangedEvent}.
     *
     * @return false if they weren't in it
     */
    public static boolean removeFromGroup(MinecraftServer server, UUID player, String group) {
        return GroupChanges.remove(server, player, group);
    }
}
