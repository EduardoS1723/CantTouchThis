package com.clonic.canttouchthis;

import com.clonic.canttouchthis.config.Group;
import com.clonic.canttouchthis.config.GroupConfig;
import com.clonic.canttouchthis.data.GroupMembership;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Answers "may this player use this thing?" and tells the player when they can't. */
public final class Restrictions {

    /** Minimum ticks between two "you can't use this" messages for one player. */
    private static final int MESSAGE_COOLDOWN = 20;
    private static final Map<UUID, Long> lastMessage = new HashMap<>();

    private Restrictions() {}

    /** @return the group that blocks this id for the player, or null if it's allowed */
    @Nullable
    public static Group blockingGroup(ServerPlayer player, @Nullable ResourceLocation id) {
        if (id == null) {
            return null;
        }
        for (Group group : activeGroups(player)) {
            if (group.blocks(id)) {
                return group;
            }
        }
        return null;
    }

    /** The defined groups this player is in; empty if they bypass (op). */
    public static List<Group> activeGroups(ServerPlayer player) {
        if (GroupConfig.opsBypass() && player.hasPermissions(2)) {
            return List.of();
        }
        Map<String, Group> defined = GroupConfig.groups();
        List<Group> out = new ArrayList<>();
        for (String name : GroupMembership.get(player.server).groupsOf(player.getUUID())) {
            Group group = defined.get(name);
            if (group != null) {
                out.add(group);
            }
        }
        return out;
    }

    /** True if one of the player's groups says they can't be a Cursed Fate sorcerer (ops bypass applies). */
    public static boolean isCursedFateNonSorcerer(ServerPlayer player) {
        for (Group group : activeGroups(player)) {
            if (group.cursedFateNonSorcerer()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Highest level the player may reach in each capped Cursed Fate mastery. In several groups,
     * the lowest cap wins. Masteries not in the map are uncapped. Ops bypass applies.
     */
    public static Map<String, Integer> cursedFateMasteryCaps(ServerPlayer player) {
        Map<String, Integer> out = new HashMap<>();
        for (Group group : activeGroups(player)) {
            group.cursedFateMasteryCap().forEach((mastery, cap) -> out.merge(mastery, cap, Math::min));
        }
        return out;
    }

    /** Checks the item and, if it's blocked, tells the player. @return true if blocked */
    public static boolean deny(ServerPlayer player, ItemStack stack) {
        return !stack.isEmpty() && deny(player, ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    public static boolean deny(ServerPlayer player, BlockState state) {
        return deny(player, ForgeRegistries.BLOCKS.getKey(state.getBlock()));
    }

    public static boolean deny(ServerPlayer player, Entity entity) {
        return deny(player, ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()));
    }

    public static boolean deny(ServerPlayer player, @Nullable ResourceLocation id) {
        Group group = blockingGroup(player, id);
        if (group == null) {
            return false;
        }
        notify(player, group, id);
        return true;
    }

    private static void notify(ServerPlayer player, Group group, ResourceLocation id) {
        long now = player.level().getGameTime();
        Long last = lastMessage.get(player.getUUID());
        if (last != null && now - last < MESSAGE_COOLDOWN && now >= last) {
            return;
        }
        lastMessage.put(player.getUUID(), now);
        String what = group.blocksWholeMod(id)
                ? ModList.get().getModContainerById(id.getNamespace())
                        .map(c -> c.getModInfo().getDisplayName())
                        .orElse(id.getNamespace()) + " things"
                : id.toString();
        // Plain text, not translation keys: clients don't have this mod's language files.
        player.displayClientMessage(Component.literal("Your group '" + group.name() + "' can't use " + what)
                .withStyle(ChatFormatting.RED), true);
    }

    public static void forget(UUID player) {
        lastMessage.remove(player);
    }
}
