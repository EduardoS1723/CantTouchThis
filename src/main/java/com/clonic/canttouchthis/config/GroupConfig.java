package com.clonic.canttouchthis.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** Loads config/canttouchthis/groups.json. */
public final class GroupConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Pattern GROUP_NAME = Pattern.compile("[a-z0-9_]+");

    private static volatile boolean opsBypass = true;
    private static volatile Map<String, Group> groups = Map.of();
    private static volatile List<String> defaultGroups = List.of();
    /** Goes up on every successful load, so client syncs know the rules changed. */
    private static volatile int generation = 0;

    private GroupConfig() {}

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("canttouchthis").resolve("groups.json");
    }

    public static boolean opsBypass() {
        return opsBypass;
    }

    public static int generation() {
        return generation;
    }

    /** Groups given to players on their first ever join. */
    public static List<String> defaultGroups() {
        return defaultGroups;
    }

    public static Map<String, Group> groups() {
        return groups;
    }

    /**
     * Reads the file, creating a default one if it doesn't exist.
     * On error the previous config stays active and the error is thrown for the caller to report.
     *
     * @return warnings (e.g. unknown mod ids), never fatal
     */
    public static List<String> load() throws IOException, IllegalArgumentException {
        Path file = file();
        if (Files.notExists(file)) {
            writeDefault(file);
        }

        JsonObject root;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("groups.json must contain a JSON object");
            }
            root = parsed.getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid JSON in groups.json: " + e.getMessage(), e);
        }

        List<String> warnings = new ArrayList<>();
        boolean newOpsBypass = !root.has("ops_bypass") || root.get("ops_bypass").getAsBoolean();

        Map<String, Group> newGroups = new LinkedHashMap<>();
        JsonObject groupsJson = root.has("groups") ? root.getAsJsonObject("groups") : new JsonObject();
        for (Map.Entry<String, JsonElement> entry : groupsJson.entrySet()) {
            String name = entry.getKey().toLowerCase(Locale.ROOT);
            if (!GROUP_NAME.matcher(name).matches()) {
                throw new IllegalArgumentException("Group name '" + entry.getKey() + "' may only use a-z, 0-9 and _");
            }
            if (!entry.getValue().isJsonObject()) {
                throw new IllegalArgumentException("Group '" + name + "' must be a JSON object");
            }
            JsonObject g = entry.getValue().getAsJsonObject();
            List<String> mods = strings(g, "blocked_mods", name);
            for (String mod : mods) {
                if (!mod.contains("*") && !ModList.get().isLoaded(mod)) {
                    warnings.add("Group '" + name + "': mod '" + mod + "' is not installed");
                }
            }
            boolean nonSorcerer = bool(g, "cursedfate_non_sorcerer", name);
            Set<String> noMastery = new HashSet<>();
            for (String mastery : strings(g, "cursedfate_no_mastery", name)) {
                if (mastery.equals("*")) {
                    noMastery.addAll(Group.CURSEDFATE_MASTERIES);
                } else if (Group.CURSEDFATE_MASTERIES.contains(mastery)) {
                    noMastery.add(mastery);
                } else {
                    throw new IllegalArgumentException("Group '" + name + "': unknown mastery '" + mastery
                            + "' in cursedfate_no_mastery. Use: " + String.join(", ", new TreeSet<>(Group.CURSEDFATE_MASTERIES)) + " or *");
                }
            }
            if ((nonSorcerer || !noMastery.isEmpty()) && !ModList.get().isLoaded("cursedfate")) {
                warnings.add("Group '" + name + "': has Cursed Fate settings but Cursed Fate is not installed");
            }
            newGroups.put(name, new Group(name, mods, strings(g, "blocked_items", name), strings(g, "allowed_items", name),
                    nonSorcerer, noMastery));
        }

        List<String> newDefaults = new ArrayList<>();
        if (root.has("default_groups")) {
            if (!root.get("default_groups").isJsonArray()) {
                throw new IllegalArgumentException("'default_groups' must be a list");
            }
            for (JsonElement e : root.getAsJsonArray("default_groups")) {
                String name = e.getAsString().trim().toLowerCase(Locale.ROOT);
                if (newGroups.containsKey(name)) {
                    newDefaults.add(name);
                } else {
                    warnings.add("default_groups: group '" + name + "' is not defined, ignoring it");
                }
            }
        }

        opsBypass = newOpsBypass;
        groups = Collections.unmodifiableMap(newGroups);
        defaultGroups = List.copyOf(newDefaults);
        generation++;
        warnings.forEach(LOGGER::warn);
        LOGGER.info("Loaded {} group(s) from {}", newGroups.size(), file);
        return warnings;
    }

    private static boolean bool(JsonObject obj, String key, String group) {
        if (!obj.has(key)) {
            return false;
        }
        JsonElement e = obj.get(key);
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Group '" + group + "': '" + key + "' must be true or false");
        }
        return e.getAsBoolean();
    }

    private static List<String> strings(JsonObject obj, String key, String group) {
        if (!obj.has(key)) {
            return List.of();
        }
        if (!obj.get(key).isJsonArray()) {
            throw new IllegalArgumentException("Group '" + group + "': '" + key + "' must be a list");
        }
        List<String> out = new ArrayList<>();
        for (JsonElement e : obj.getAsJsonArray(key)) {
            out.add(e.getAsString().trim().toLowerCase(Locale.ROOT));
        }
        return out;
    }

    private static void writeDefault(Path file) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("ops_bypass", true);
        root.add("default_groups", array());

        JsonObject example = new JsonObject();
        example.add("blocked_mods", array("create"));
        example.add("blocked_items", array("minecraft:tnt"));
        example.add("allowed_items", array());

        JsonObject groupsJson = new JsonObject();
        groupsJson.add("example_group", example);
        root.add("groups", groupsJson);

        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
        LOGGER.info("Created default {}", file);
    }

    private static JsonArray array(String... values) {
        JsonArray a = new JsonArray();
        for (String v : values) {
            a.add(v);
        }
        return a;
    }
}
