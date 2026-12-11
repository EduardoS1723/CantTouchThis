package com.clonic.canttouchthis.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * One group from groups.json. Patterns support '*' as a wildcard.
 * Keeps the original strings so the group can be sent to clients.
 */
public final class Group {

    private final String name;
    private final List<String> blockedModsRaw;
    private final List<String> blockedItemsRaw;
    private final List<String> allowedItemsRaw;
    private final List<Pattern> blockedMods;
    private final List<Pattern> blockedItems;
    private final List<Pattern> allowedItems;
    /** Server-only, not sent to clients: Cursed Fate players in this group get no technique and no level ups. */
    private final boolean cursedFateNonSorcerer;
    /** Server-only: Cursed Fate masteries members can't level up (names from {@link #CURSEDFATE_MASTERIES}). */
    private final Set<String> cursedFateNoMastery;

    /** Valid names for "cursedfate_no_mastery". */
    public static final Set<String> CURSEDFATE_MASTERIES = Set.of("melee", "weapon", "cursed_energy", "innate");

    /**
     * @param name         group id, e.g. "no_tech"
     * @param blockedMods  mod id patterns, e.g. "create", "create*"
     * @param blockedItems item id patterns, e.g. "minecraft:tnt", "create:*_casing"
     * @param allowedItems item id patterns exempt from this group's blocks
     * @param cursedFateNonSorcerer true = members can't be Cursed Fate sorcerers (see compat.CursedFateCompat)
     * @param cursedFateNoMastery   Cursed Fate masteries members can't level up, e.g. "melee"
     */
    public Group(String name, List<String> blockedMods, List<String> blockedItems, List<String> allowedItems,
                 boolean cursedFateNonSorcerer, Set<String> cursedFateNoMastery) {
        this.name = name;
        this.blockedModsRaw = List.copyOf(blockedMods);
        this.blockedItemsRaw = List.copyOf(blockedItems);
        this.allowedItemsRaw = List.copyOf(allowedItems);
        this.blockedMods = blockedMods.stream().map(Group::glob).toList();
        this.blockedItems = blockedItems.stream().map(Group::glob).toList();
        this.allowedItems = allowedItems.stream().map(Group::glob).toList();
        this.cursedFateNonSorcerer = cursedFateNonSorcerer;
        this.cursedFateNoMastery = Set.copyOf(cursedFateNoMastery);
    }

    public String name() {
        return name;
    }

    public boolean cursedFateNonSorcerer() {
        return cursedFateNonSorcerer;
    }

    public Set<String> cursedFateNoMastery() {
        return cursedFateNoMastery;
    }

    /** True if this group forbids the thing with this registry id (item, block or entity). */
    public boolean blocks(ResourceLocation id) {
        String full = id.toString();
        if (matchesAny(allowedItems, full)) {
            return false;
        }
        return matchesAny(blockedMods, id.getNamespace()) || matchesAny(blockedItems, full);
    }

    /** True if the id's whole mod is blocked (as opposed to just this one item). */
    public boolean blocksWholeMod(ResourceLocation id) {
        return matchesAny(blockedMods, id.getNamespace());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(name);
        buf.writeCollection(blockedModsRaw, FriendlyByteBuf::writeUtf);
        buf.writeCollection(blockedItemsRaw, FriendlyByteBuf::writeUtf);
        buf.writeCollection(allowedItemsRaw, FriendlyByteBuf::writeUtf);
    }

    public static Group read(FriendlyByteBuf buf) {
        return new Group(
                buf.readUtf(),
                buf.readList(FriendlyByteBuf::readUtf),
                buf.readList(FriendlyByteBuf::readUtf),
                buf.readList(FriendlyByteBuf::readUtf),
                false, Set.of()); // server-only settings, clients don't need them
    }

    private static boolean matchesAny(List<Pattern> patterns, String value) {
        for (Pattern p : patterns) {
            if (p.matcher(value).matches()) {
                return true;
            }
        }
        return false;
    }

    /** Turns "create*" into a regex that matches the whole string, with '*' meaning "anything". */
    public static Pattern glob(String glob) {
        StringBuilder regex = new StringBuilder();
        for (String part : glob.split("\\*", -1)) {
            if (!regex.isEmpty()) {
                regex.append(".*");
            }
            regex.append(Pattern.quote(part));
        }
        return Pattern.compile(regex.toString());
    }
}
