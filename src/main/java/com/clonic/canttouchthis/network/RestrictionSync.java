package com.clonic.canttouchthis.network;

import com.clonic.canttouchthis.Restrictions;
import com.clonic.canttouchthis.config.Group;
import com.clonic.canttouchthis.config.GroupConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Keeps each modded client's copy of its restrictions up to date.
 * Only sends when something changed (groups, config reload, or op status).
 */
public final class RestrictionSync {

    private static final Map<UUID, String> lastSent = new HashMap<>();

    private RestrictionSync() {}

    public static void sync(ServerPlayer player) {
        if (!Network.hasMod(player)) {
            return;
        }
        List<Group> groups = Restrictions.activeGroups(player);
        String key = GroupConfig.generation() + "|" + groups.stream().map(Group::name).collect(Collectors.joining(","));
        if (key.equals(lastSent.get(player.getUUID()))) {
            return;
        }
        lastSent.put(player.getUUID(), key);
        Network.send(player, new SyncRestrictionsPacket(groups));
    }

    public static void syncAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(RestrictionSync::sync);
    }

    public static void forget(UUID player) {
        lastSent.remove(player);
    }
}
