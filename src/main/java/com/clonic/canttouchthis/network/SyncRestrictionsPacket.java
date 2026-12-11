package com.clonic.canttouchthis.network;

import com.clonic.canttouchthis.ClientRestrictions;
import com.clonic.canttouchthis.config.Group;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** Server → client: the groups that currently restrict this player (empty if none, or if they bypass). */
public record SyncRestrictionsPacket(List<Group> groups) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeCollection(groups, (b, g) -> g.write(b));
    }

    public static SyncRestrictionsPacket decode(FriendlyByteBuf buf) {
        return new SyncRestrictionsPacket(buf.readList(Group::read));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        // Runs on the client's main thread (consumerMainThread). ClientRestrictions has no client-only imports.
        ClientRestrictions.set(groups);
        ctx.get().setPacketHandled(true);
    }
}
