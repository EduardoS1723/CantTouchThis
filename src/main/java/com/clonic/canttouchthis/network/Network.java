package com.clonic.canttouchthis.network;

import com.clonic.canttouchthis.CantTouchThis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The mod's network channel. Either side may lack the mod (acceptMissingOr),
 * so the client install stays optional; packets are only sent to clients that have it.
 */
public final class Network {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CantTouchThis.MODID, "main"),
            () -> VERSION,
            NetworkRegistry.acceptMissingOr(VERSION),
            NetworkRegistry.acceptMissingOr(VERSION));

    private Network() {}

    public static void register() {
        CHANNEL.messageBuilder(SyncRestrictionsPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncRestrictionsPacket::encode)
                .decoder(SyncRestrictionsPacket::decode)
                .consumerMainThread(SyncRestrictionsPacket::handle)
                .add();
    }

    /** True if this player's client has the mod installed. */
    public static boolean hasMod(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    public static void send(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
