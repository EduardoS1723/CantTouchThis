package com.clonic.canttouchthis;

import com.clonic.canttouchthis.compat.CuriosCompat;
import com.clonic.canttouchthis.compat.CursedFateCompat;
import com.clonic.canttouchthis.config.GroupConfig;
import com.clonic.canttouchthis.config.ModListFile;
import com.clonic.canttouchthis.network.Network;
import com.mojang.logging.LogUtils;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkConstants;
import org.slf4j.Logger;

/**
 * Can't Touch This: puts players into groups that can't use items/blocks from chosen mods.
 * Required on the server only. Clients may install it too, to see X marks on restricted items.
 */
@Mod(CantTouchThis.MODID)
public class CantTouchThis {

    public static final String MODID = "canttouchthis";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CantTouchThis(FMLJavaModLoadingContext context) {
        // Server-only: don't require clients to have this mod.
        context.registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true));
        Network.register();
        if (ModList.get().isLoaded(CursedFateCompat.MODID)) {
            CursedFateCompat.init();
            LOGGER.info("Cursed Fate found, enabling cursedfate_non_sorcerer");
        }
        if (ModList.get().isLoaded(CuriosCompat.MODID)) {
            CuriosCompat.init();
            LOGGER.info("Curios found, blocked items can't be worn in curio slots");
        }
    }

    @Mod.EventBusSubscriber(modid = MODID)
    public static final class ServerEvents {
        @SubscribeEvent
        public static void onServerAboutToStart(ServerAboutToStartEvent event) {
            ModListFile.write();
            try {
                GroupConfig.load();
            } catch (Exception e) {
                LOGGER.error("Could not load {}: {}. No restrictions are active until it is fixed and /ctt reload is run.",
                        GroupConfig.file(), e.getMessage());
            }
        }
    }
}
