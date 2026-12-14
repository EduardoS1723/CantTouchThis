package com.clonic.canttouchthis;

import com.clonic.canttouchthis.config.Group;
import com.clonic.canttouchthis.config.GroupConfig;
import com.clonic.canttouchthis.data.GroupMembership;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Answers "may this player use this thing?" and tells the player when they can't. */
public final class Restrictions {

    /** Minimum ticks between two "you can't use this" messages for one player. */
    private static final int MESSAGE_COOLDOWN = 20;
    private static final Map<UUID, Long> lastMessage = new HashMap<>();

    private Restrictions() {}

    /**
     * @param inTag says whether the thing is in the tag with this id (see {@link Group#blocks})
     * @return the group that blocks this id for the player, or null if it's allowed
     */
    @Nullable
    public static Group blockingGroup(ServerPlayer player, Group.Kind kind, @Nullable ResourceLocation id,
                                      Predicate<ResourceLocation> inTag) {
        if (id == null) {
            return null;
        }
        for (Group group : activeGroups(player)) {
            if (group.blocks(kind, id, inTag)) {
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

    /** The group blocking this item for the player, or null. Silent: tells the player nothing. */
    @Nullable
    public static Group blockingGroup(ServerPlayer player, ItemStack stack) {
        return stack.isEmpty() ? null
                : blockingGroup(player, Group.Kind.ITEM, ForgeRegistries.ITEMS.getKey(stack.getItem()), itemTags(stack));
    }

    /** A placed block: checks its block tags and, since some mods only tag the item, its item's tags too. Silent. */
    @Nullable
    public static Group blockingGroup(ServerPlayer player, BlockState state) {
        Item item = state.getBlock().asItem();
        Predicate<ResourceLocation> inTag = tag -> state.is(TagKey.create(Registries.BLOCK, tag))
                || (item != Items.AIR && item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, tag)));
        return blockingGroup(player, Group.Kind.BLOCK, ForgeRegistries.BLOCKS.getKey(state.getBlock()), inTag);
    }

    /** Silent. */
    @Nullable
    public static Group blockingGroup(ServerPlayer player, Entity entity) {
        return blockingGroup(player, Group.Kind.ENTITY, ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()),
                tag -> entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, tag)));
    }

    /** Checks the item and, if it's blocked, tells the player. @return true if blocked */
    public static boolean deny(ServerPlayer player, ItemStack stack) {
        return notifyIfBlocked(player, blockingGroup(player, stack), () -> ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    public static boolean deny(ServerPlayer player, BlockState state) {
        return notifyIfBlocked(player, blockingGroup(player, state), () -> ForgeRegistries.BLOCKS.getKey(state.getBlock()));
    }

    public static boolean deny(ServerPlayer player, Entity entity) {
        return notifyIfBlocked(player, blockingGroup(player, entity), () -> ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()));
    }

    /** @return true if blocked (group not null), after telling the player */
    private static boolean notifyIfBlocked(ServerPlayer player, @Nullable Group group, Supplier<ResourceLocation> id) {
        if (group == null) {
            return false;
        }
        notify(player, group, id.get());
        return true;
    }

    /**
     * Tag test for an item stack: its item tags and, for a block item, its block's tags too, so an item
     * and its placed block always agree. Shared with the client so X marks follow the same rules.
     */
    public static Predicate<ResourceLocation> itemTags(ItemStack stack) {
        Block block = stack.getItem() instanceof BlockItem blockItem ? blockItem.getBlock() : null;
        return tag -> stack.is(TagKey.create(Registries.ITEM, tag))
                || (block != null && block.defaultBlockState().is(TagKey.create(Registries.BLOCK, tag)));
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
