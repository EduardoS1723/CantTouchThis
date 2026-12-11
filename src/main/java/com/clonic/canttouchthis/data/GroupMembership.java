package com.clonic.canttouchthis.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Which players are in which groups. Saved in the world (data/canttouchthis_groups.dat). */
public class GroupMembership extends SavedData {

    private static final String NAME = "canttouchthis_groups";

    private final Map<UUID, Set<String>> members = new HashMap<>();

    public static GroupMembership get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GroupMembership::load, GroupMembership::new, NAME);
    }

    public Set<String> groupsOf(UUID player) {
        return members.getOrDefault(player, Set.of());
    }

    /** @return false if the player was already in the group */
    public boolean add(UUID player, String group) {
        boolean changed = members.computeIfAbsent(player, k -> new LinkedHashSet<>()).add(group);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    /** @return false if the player wasn't in the group */
    public boolean remove(UUID player, String group) {
        Set<String> set = members.get(player);
        if (set == null || !set.remove(group)) {
            return false;
        }
        if (set.isEmpty()) {
            members.remove(player);
        }
        setDirty();
        return true;
    }

    private static GroupMembership load(CompoundTag tag) {
        GroupMembership data = new GroupMembership();
        CompoundTag players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            Set<String> set = new LinkedHashSet<>();
            for (Tag t : players.getList(key, Tag.TAG_STRING)) {
                set.add(t.getAsString());
            }
            if (!set.isEmpty()) {
                data.members.put(UUID.fromString(key), set);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag players = new CompoundTag();
        members.forEach((uuid, set) -> {
            ListTag list = new ListTag();
            set.forEach(g -> list.add(StringTag.valueOf(g)));
            players.put(uuid.toString(), list);
        });
        tag.put("players", players);
        return tag;
    }
}
