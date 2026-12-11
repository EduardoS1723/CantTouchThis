package com.clonic.canttouchthis.compat;

import com.clonic.canttouchthis.Restrictions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioEquipEvent;

/**
 * Curios integration: blocked items can't be worn in curio slots (rings, necklaces, belts...),
 * the same way blocked armor can't be worn. A curio only works while it's in a slot, so this
 * switches off its effects (attributes, abilities, ticking).
 *
 * <p>Cosmetic slots are left alone: items there are only for looks and give no effects.
 *
 * <p>Only loaded when Curios is installed: nothing outside this package may touch Curios classes.
 */
public final class CuriosCompat {

    public static final String MODID = "curios";

    /** How often (in ticks) equipped curios are checked, same as armor. */
    private static final int CHECK_INTERVAL = 10;

    private CuriosCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(CuriosCompat.class);
    }

    /** Putting a blocked item into a curio slot by any means (clicking, shift-click, right-click to equip). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEquip(CurioEquipEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !event.getSlotContext().cosmetic()
                && Restrictions.deny(player, event.getStack())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** Takes off blocked curios worn before the player was restricted, and puts them in the inventory. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || player.tickCount % CHECK_INTERVAL != 0
                || Restrictions.activeGroups(player).isEmpty()) {
            return;
        }
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            IItemHandlerModifiable equipped = curios.getEquippedCurios(); // functional slots only, not cosmetic
            for (int i = 0; i < equipped.getSlots(); i++) {
                ItemStack worn = equipped.getStackInSlot(i);
                if (!worn.isEmpty() && Restrictions.deny(player, worn)) {
                    equipped.setStackInSlot(i, ItemStack.EMPTY);
                    if (!player.getInventory().add(worn)) {
                        player.drop(worn, false);
                    }
                }
            }
        });
    }
}
