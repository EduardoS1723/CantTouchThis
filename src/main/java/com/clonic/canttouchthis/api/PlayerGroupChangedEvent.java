package com.clonic.canttouchthis.api;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.Event;

import java.util.UUID;

/**
 * Fired on {@code MinecraftForge.EVENT_BUS} (server side) after a player was added to or removed from a group,
 * whether by {@code /ctt group}, by {@code default_groups} on first join, or through {@link CantTouchThisApi}.
 * The player may be offline. Not cancelable: the change has already happened.
 */
public class PlayerGroupChangedEvent extends Event {

    private final MinecraftServer server;
    private final UUID playerId;
    private final String group;
    private final boolean added;

    public PlayerGroupChangedEvent(MinecraftServer server, UUID playerId, String group, boolean added) {
        this.server = server;
        this.playerId = playerId;
        this.group = group;
        this.added = added;
    }

    public MinecraftServer getServer() {
        return server;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    /** The group's name, as in groups.json. */
    public String getGroup() {
        return group;
    }

    /** True if the player joined the group, false if they left it. */
    public boolean isAdded() {
        return added;
    }
}
