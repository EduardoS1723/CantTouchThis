package com.clonic.canttouchthis.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * One group from groups.json. Patterns support '*' as a wildcard.
 * In blocked_items / allowed_items, an entry starting with '#' is a tag, e.g. "#minecraft:stairs".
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
    private final List<ResourceLocation> blockedTags;
    private final List<ResourceLocation> allowedTags;
    /** Server-only, not sent to clients: Cursed Fate players in this group get no technique and no level ups. */
    private final boolean cursedFateNonSorcerer;
    /** Server-only: highest level members may reach in each Cursed Fate mastery (names from {@link #CURSEDFATE_MASTERIES}). */
    private final Map<String, Integer> cursedFateMasteryCap;

    /** What kind of thing an id names. Items, blocks and entities can share an id (e.g. minecraft:minecart). */
    public enum Kind { ITEM, BLOCK, ENTITY }

    /**
     * Remembered answers, per kind, so each id is only matched once: the answer depends only on the id and
     * its tags, which change only on a config reload (new Group objects) or a tag reload ({@link #tagsChanged}).
     */
    private final EnumMap<Kind, Map<ResourceLocation, Boolean>> cache = new EnumMap<>(Kind.class);
    private int cacheTagEpoch = tagEpoch;
    private static volatile int tagEpoch;

    /** Valid names for "cursedfate_mastery_cap". "level" is the main Cursed Fate level (extra max health). */
    public static final Set<String> CURSEDFATE_MASTERIES = Set.of("level", "melee", "weapon", "cursed_energy", "innate");
    /** Caps go in steps of this many levels (Cursed Fate's max is 100, so 20 = 20%). */
    public static final int CURSEDFATE_CAP_STEP = 20;
    public static final int CURSEDFATE_MAX_LEVEL = 100;

    /**
     * @param name         group id, e.g. "no_tech"
     * @param blockedMods  mod id patterns, e.g. "create", "create*"
     * @param blockedItems item id patterns, e.g. "minecraft:tnt", "create:*_casing"
     * @param allowedItems item id patterns exempt from this group's blocks
     * @param cursedFateNonSorcerer true = members can't be Cursed Fate sorcerers (see compat.CursedFateCompat)
     * @param cursedFateMasteryCap  highest level per Cursed Fate mastery, e.g. "melee" -> 40
     */
    public Group(String name, List<String> blockedMods, List<String> blockedItems, List<String> allowedItems,
                 boolean cursedFateNonSorcerer, Map<String, Integer> cursedFateMasteryCap) {
        this.name = name;
        this.blockedModsRaw = List.copyOf(blockedMods);
        this.blockedItemsRaw = List.copyOf(blockedItems);
        this.allowedItemsRaw = List.copyOf(allowedItems);
        this.blockedMods = blockedMods.stream().map(Group::glob).toList();
        this.blockedItems = ids(blockedItems);
        this.allowedItems = ids(allowedItems);
        this.blockedTags = tags(blockedItems);
        this.allowedTags = tags(allowedItems);
        this.cursedFateNonSorcerer = cursedFateNonSorcerer;
        this.cursedFateMasteryCap = Map.copyOf(cursedFateMasteryCap);
        for (Kind kind : Kind.values()) {
            cache.put(kind, new ConcurrentHashMap<>());
        }
    }

    /** Tags were reloaded (datapack /reload, or joining a server): forget every group's remembered answers. */
    public static void tagsChanged() {
        tagEpoch++;
    }

    public String name() {
        return name;
    }

    public boolean cursedFateNonSorcerer() {
        return cursedFateNonSorcerer;
    }

    public Map<String, Integer> cursedFateMasteryCap() {
        return cursedFateMasteryCap;
    }

    /**
     * True if this group forbids the thing with this registry id. Remembered per id, so only the first
     * check of each item/block/entity does the matching.
     *
     * @param inTag says whether the thing is in the tag with this id
     */
    public boolean blocks(Kind kind, ResourceLocation id, Predicate<ResourceLocation> inTag) {
        int epoch = tagEpoch;
        if (epoch != cacheTagEpoch) {
            cache.values().forEach(Map::clear);
            cacheTagEpoch = epoch;
        }
        Map<ResourceLocation, Boolean> answers = cache.get(kind);
        Boolean known = answers.get(id);
        if (known != null) {
            return known;
        }
        boolean blocked = match(id, inTag);
        answers.put(id, blocked);
        return blocked;
    }

    private boolean match(ResourceLocation id, Predicate<ResourceLocation> inTag) {
        String full = id.toString();
        if (matchesAny(allowedItems, full) || anyTag(allowedTags, inTag)) {
            return false;
        }
        return matchesAny(blockedMods, id.getNamespace()) || matchesAny(blockedItems, full) || anyTag(blockedTags, inTag);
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
                false, Map.of()); // server-only settings, clients don't need them
    }

    /** True if the entry names a tag ("#namespace:path") rather than an id. */
    public static boolean isTag(String entry) {
        return entry.startsWith("#");
    }

    private static List<Pattern> ids(List<String> entries) {
        return entries.stream().filter(e -> !isTag(e)).map(Group::glob).toList();
    }

    /** Tag entries without the '#'. Invalid ones are skipped (GroupConfig reports them on the server). */
    private static List<ResourceLocation> tags(List<String> entries) {
        return entries.stream()
                .filter(Group::isTag)
                .map(e -> ResourceLocation.tryParse(e.substring(1)))
                .filter(Objects::nonNull)
                .toList();
    }

    private static boolean anyTag(List<ResourceLocation> tags, Predicate<ResourceLocation> inTag) {
        for (ResourceLocation tag : tags) {
            if (inTag.test(tag)) {
                return true;
            }
        }
        return false;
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
