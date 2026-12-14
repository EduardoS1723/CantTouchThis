package com.clonic.canttouchthis.config;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Writes config/canttouchthis/mods.txt: every installed mod, alphabetically by name, with the mod id to
 * put in blocked_mods and how many items it adds. Rewritten on every server start, so it's always current.
 */
public final class ModListFile {

    private static final Logger LOGGER = LogUtils.getLogger();

    private ModListFile() {}

    public static Path file() {
        return GroupConfig.file().resolveSibling("mods.txt");
    }

    public static void write() {
        Map<String, Integer> itemCounts = new HashMap<>();
        for (ResourceLocation id : ForgeRegistries.ITEMS.getKeys()) {
            itemCounts.merge(id.getNamespace(), 1, Integer::sum);
        }

        List<IModInfo> mods = ModList.get().getMods().stream()
                .sorted(Comparator.comparing((IModInfo m) -> m.getDisplayName().toLowerCase(Locale.ROOT))
                        .thenComparing(IModInfo::getModId))
                .toList();

        int nameWidth = "Mod name".length();
        int idWidth = "Mod id (for blocked_mods)".length();
        for (IModInfo mod : mods) {
            nameWidth = Math.max(nameWidth, mod.getDisplayName().length());
            idWidth = Math.max(idWidth, mod.getModId().length());
        }
        String row = "%-" + nameWidth + "s   %-" + idWidth + "s   %s%n";

        StringBuilder out = new StringBuilder();
        out.append("# Installed mods, written by Can't Touch This on every server start (your edits will be lost).\n");
        out.append("# Put a mod id in a group's \"blocked_mods\" in groups.json to block everything from that mod.\n");
        out.append('\n');
        out.append(String.format(row, "Mod name", "Mod id (for blocked_mods)", "Items"));
        out.append(String.format(row, "-".repeat(nameWidth), "-".repeat(idWidth), "-----"));
        for (IModInfo mod : mods) {
            out.append(String.format(row, mod.getDisplayName(), mod.getModId(), itemCounts.getOrDefault(mod.getModId(), 0)));
        }
        out.append('\n').append(mods.size()).append(" mods\n");

        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, out, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Could not write {}: {}", file, e.getMessage());
        }
    }
}
