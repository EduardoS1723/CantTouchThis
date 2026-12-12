package com.clonic.canttouchthis;

import com.clonic.canttouchthis.config.Group;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The client's copy of the groups restricting the local player, as last sent by the server.
 * Only used for visuals; the server still enforces everything.
 */
public final class ClientRestrictions {

    private static volatile List<Group> groups = List.of();

    private ClientRestrictions() {}

    public static void set(List<Group> newGroups) {
        groups = List.copyOf(newGroups);
    }

    public static void clear() {
        groups = List.of();
    }

    /** @return the group blocking this item for the local player, or null */
    @Nullable
    public static Group blockingGroup(ItemStack stack) {
        if (stack.isEmpty() || groups.isEmpty()) {
            return null;
        }
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) {
            return null;
        }
        // Tags come from the server when joining, so they match what the server enforces.
        var inTag = Restrictions.itemTags(stack);
        for (Group group : groups) {
            if (group.blocks(Group.Kind.ITEM, id, inTag)) {
                return group;
            }
        }
        return null;
    }
}
