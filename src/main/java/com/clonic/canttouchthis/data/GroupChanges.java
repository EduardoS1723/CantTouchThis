package com.clonic.canttouchthis.data;

import com.clonic.canttouchthis.api.PlayerGroupChangedEvent;
import com.clonic.canttouchthis.network.RestrictionSync;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;

import java.util.UUID;

/**
 * The one way group membership changes (command, default groups, API): saves it, updates the player's
 * client if they're online, and fires {@link PlayerGroupChangedEvent}.
 */
public final class GroupChanges {

    private GroupChanges() {}

    /** @return false if the player was already in the group */
    public static boolean add(MinecraftServer server, UUID player, String group) {
        return change(server, player, group, true);
    }

    /** @return false if the player wasn't in the group */
    public static boolean remove(MinecraftServer server, UUID player, String group) {
        return change(server, player, group, false);
    }

    private static boolean change(MinecraftServer server, UUID player, String group, boolean add) {
        GroupMembership data = GroupMembership.get(server);
        boolean changed = add ? data.add(player, group) : data.remove(player, group);
        if (!changed) {
            return false;
        }
        // Write it to disk now instead of waiting for the next world save: a server that is killed, crashes or
        // loses power before its autosave (every 5 minutes) would otherwise forget the change. Changes are rare,
        // so this costs nothing noticeable.
        server.overworld().getDataStorage().save();
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null) {
            RestrictionSync.sync(online);
        }
        MinecraftForge.EVENT_BUS.post(new PlayerGroupChangedEvent(server, player, group, add));
        return true;
    }
}
