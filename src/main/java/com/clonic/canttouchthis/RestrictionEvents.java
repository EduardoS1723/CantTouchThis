package com.clonic.canttouchthis;

import com.clonic.canttouchthis.config.Group;
import com.clonic.canttouchthis.config.GroupConfig;
import com.clonic.canttouchthis.data.GroupMembership;
import com.clonic.canttouchthis.network.RestrictionSync;
import com.mojang.logging.LogUtils;
import net.minecraft.stats.Stats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.List;

/**
 * Cancels every way a restricted player could use a blocked item or block.
 * Server side only: the client predicts some actions, so after cancelling we resend
 * the player's inventory to undo what the client already showed.
 */
@Mod.EventBusSubscriber(modid = CantTouchThis.MODID)
public final class RestrictionEvents {

    /** How often (in ticks) worn armor is checked. */
    private static final int ARMOR_CHECK_INTERVAL = 10;

    private static final Logger LOGGER = LogUtils.getLogger();

    private RestrictionEvents() {}

    /** Right-click with an item in the air (eat, throw, use a tool...). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && Restrictions.deny(player, event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            resync(player);
        }
    }

    /** Right-click on a block: using the held item on it (incl. placing) and opening/using the block itself. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean blockDenied = Restrictions.deny(player, event.getLevel().getBlockState(event.getPos()));
        boolean itemDenied = Restrictions.deny(player, event.getItemStack());
        if (blockDenied && itemDenied) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        } else if (blockDenied) {
            event.setUseBlock(Event.Result.DENY);
        } else if (itemDenied) {
            event.setUseItem(Event.Result.DENY);
        }
        if (blockDenied || itemDenied) {
            resync(player);
        }
    }

    /** Right-click on an entity, with a blocked item or on an entity from a blocked mod. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (Restrictions.deny(player, event.getItemStack()) || Restrictions.deny(player, event.getTarget()))) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            resync(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (Restrictions.deny(player, event.getItemStack()) || Restrictions.deny(player, event.getTarget()))) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            resync(player);
        }
    }

    /** Left-click on a block: starting to mine with a blocked tool, or hitting a blocked block. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (Restrictions.deny(player, event.getItemStack())
                    || Restrictions.deny(player, event.getLevel().getBlockState(event.getPos())))) {
            event.setCanceled(true);
        }
    }

    /** Actually breaking a block (catches anything the left-click check missed). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player
                && (Restrictions.deny(player, player.getMainHandItem()) || Restrictions.deny(player, event.getState()))) {
            event.setCanceled(true);
        }
    }

    /** Placing a block from a blocked mod, however it happened. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Restrictions.deny(player, event.getPlacedBlock())) {
            event.setCanceled(true);
            resync(player);
        }
    }

    /** Attacking with a blocked weapon. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Restrictions.deny(player, player.getMainHandItem())) {
            event.setCanceled(true);
        }
    }

    /** Backup for items "used" over time (bows, food, shields) started some other way. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStartUsing(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player && Restrictions.deny(player, event.getItem())) {
            event.setCanceled(true);
        }
    }

    /** Takes off blocked armor and puts it back in the inventory (or drops it if full). */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || player.tickCount % ARMOR_CHECK_INTERVAL != 0) {
            return;
        }
        // Cheap (only sends on change); catches op status changes, which have no event.
        RestrictionSync.sync(player);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack worn = player.getItemBySlot(slot);
            if (!worn.isEmpty() && Restrictions.deny(player, worn)) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                if (!player.getInventory().add(worn)) {
                    player.drop(worn, false);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            giveDefaultGroups(player);
            RestrictionSync.sync(player);
        }
    }

    /** Datapack /reload on the server, or tags received when a client joins: remembered answers may be stale. */
    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        Group.tagsChanged();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Restrictions.forget(event.getEntity().getUUID());
        RestrictionSync.forget(event.getEntity().getUUID());
    }

    /**
     * New players (zero play time, i.e. first ever join) get the default_groups.
     * Existing players are never touched, and a group removed later is not given back.
     */
    private static void giveDefaultGroups(ServerPlayer player) {
        List<String> defaults = GroupConfig.defaultGroups();
        if (defaults.isEmpty() || player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 0) {
            return;
        }
        GroupMembership data = GroupMembership.get(player.server);
        for (String group : defaults) {
            if (data.add(player.getUUID(), group)) {
                LOGGER.info("New player {} added to default group '{}'", player.getGameProfile().getName(), group);
            }
        }
    }

    private static void resync(Player player) {
        player.inventoryMenu.sendAllDataToRemote();
        player.containerMenu.sendAllDataToRemote();
    }
}
