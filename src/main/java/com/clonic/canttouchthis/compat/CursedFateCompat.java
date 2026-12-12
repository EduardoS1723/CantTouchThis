package com.clonic.canttouchthis.compat;

import com.clonic.canttouchthis.CantTouchThis;
import com.clonic.canttouchthis.Restrictions;
import cursedfate.network.CursedfateModVariables;
import cursedfate.network.CursedfateModVariables.PlayerVariables;
import cursedfate.procedures.DamageValuesRegisterProcedure;
import cursedfate.procedures.SetTechniqueProcedure;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;

/**
 * Cursed Fate (JJK) integration: players in a group with {@code "cursedfate_non_sorcerer": true}
 * are not sorcerers. They get no technique (the first-join roll is undone, and techniques given by
 * commands are taken away) and they gain no Cursed Fate XP or levels, so no extra max health.
 * They can still do everything else in the mod.
 *
 * <p>Separately, {@code "cursedfate_mastery_cap": {"melee": 40, "level": 20}} stops those masteries at that
 * level (Cursed Fate's max is 100, so 40 = 40%). Each mastery's bonus (damage, max cursed energy, or max
 * health for the main level) comes from its level, so it's capped too. A cap of 0 means none at all.
 *
 * <p>When a player leaves such a group they roll a fresh technique, like a new player does.
 *
 * <p>Only loaded when Cursed Fate is installed: nothing outside this package may touch Cursed Fate classes.
 */
public final class CursedFateCompat {

    public static final String MODID = "cursedfate";

    /** How often (in ticks) players are checked; catches XP from kills, commands and group changes. */
    private static final int CHECK_INTERVAL = 10;
    /** Cursed Fate's defaults for a fresh player. */
    private static final double DEFAULT_XP_MAX_LEVEL = 100.0;
    private static final double BASE_HEALTH = 20.0;
    private static final double PERFECT_BODY_HEALTH = 30.0;
    private static final double HEALTH_PER_LEVEL = 0.6;
    private static final double BASE_CURSED_ENERGY_MAX = 100.0;
    private static final double CURSED_ENERGY_PER_CE_MASTERY = 65.0;
    /** Saved on the player: we took their technique away, so give them one back when they're freed. */
    private static final String STRIPPED_TAG = CantTouchThis.MODID + ":cursedfate_stripped";

    private CursedFateCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(CursedFateCompat.class);
    }

    /** LOWEST: run after Cursed Fate has rolled the technique on join, and after default groups are given. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            apply(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            apply(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END
                && event.player instanceof ServerPlayer player
                && player.tickCount % CHECK_INTERVAL == 0) {
            apply(player);
        }
    }

    /** Makes the player's Cursed Fate state match their groups. Cheap when nothing needs to change. */
    public static void apply(ServerPlayer player) {
        boolean restricted = Restrictions.isCursedFateNonSorcerer(player);
        Map<String, Integer> caps = Restrictions.cursedFateMasteryCaps(player);
        CompoundTag data = player.getPersistentData();
        player.getCapability(CursedfateModVariables.PLAYER_VARIABLES_CAPABILITY).ifPresent(vars -> {
            if (!caps.isEmpty() && capMasteries(player, vars, caps)) {
                vars.syncPlayerVariables(player);
            }
            if (restricted) {
                boolean changed = false;
                if (!vars.Technique.isEmpty()) {
                    vars.Technique = "";
                    changed = true;
                }
                if (vars.Level != 0 || vars.xp != 0) {
                    vars.Level = 0;
                    vars.xp = 0;
                    vars.xpMaxLevel = DEFAULT_XP_MAX_LEVEL;
                    setMaxHealth(player, vars);
                    changed = true;
                }
                if (changed) {
                    data.putBoolean(STRIPPED_TAG, true);
                    vars.syncPlayerVariables(player);
                }
            } else if (data.getBoolean(STRIPPED_TAG)) {
                // Left the group (or became an op): roll a technique like Cursed Fate does for new players.
                data.remove(STRIPPED_TAG);
                if (vars.Technique.isEmpty()) {
                    SetTechniqueProcedure.execute(player); // sets Technique and syncs it to the client
                }
            }
        });
    }

    /**
     * Brings each capped mastery down to its cap. At the cap its XP is kept at 0, so it can't level up past it.
     * @return true if anything changed
     */
    private static boolean capMasteries(ServerPlayer player, PlayerVariables vars, Map<String, Integer> caps) {
        boolean damageChanged = false;
        boolean changed = false;

        Integer cap = caps.get("melee");
        if (cap != null && vars.StrengthMastery >= cap && (vars.StrengthMastery > cap || vars.MeleeMasteryXp != 0)) {
            vars.StrengthMastery = cap;
            vars.MeleeMasteryXp = 0;
            damageChanged = true;
        }
        cap = caps.get("weapon");
        if (cap != null && vars.WeaponMastery >= cap && (vars.WeaponMastery > cap || vars.WeaponMasteryXp != 0)) {
            vars.WeaponMastery = cap;
            vars.WeaponMasteryXp = 0;
            damageChanged = true;
        }
        cap = caps.get("innate");
        if (cap != null && vars.InnateMastery >= cap
                && (vars.InnateMastery > cap || vars.InnateMasteryXp != 0 || vars.InnateXPReworked != 0)) {
            vars.InnateMastery = cap;
            vars.InnateMasteryXp = 0;
            vars.InnateXPReworked = 0;
            damageChanged = true;
        }
        cap = caps.get("cursed_energy");
        if (cap != null && vars.CEMastery >= cap && (vars.CEMastery > cap || vars.CEMasteryXp != 0)) {
            vars.CEMastery = cap;
            vars.CEMasteryXp = 0;
            // Cursed Fate recalculates this every tick; set it now so it's right straight away.
            vars.CursedEnegryMax = BASE_CURSED_ENERGY_MAX + cap * CURSED_ENERGY_PER_CE_MASTERY;
            vars.CursedEnegry = Math.min(vars.CursedEnegry, vars.CursedEnegryMax);
            changed = true;
        }
        cap = caps.get("level");
        if (cap != null && vars.Level >= cap && (vars.Level > cap || vars.xp != 0)) {
            boolean lowered = vars.Level > cap;
            vars.Level = cap;
            vars.xp = 0;
            if (lowered) {
                setMaxHealth(player, vars);
            }
            changed = true;
        }

        if (damageChanged) {
            // Cursed Fate works out melee/weapon/technique damage from the mastery levels; redo it now.
            DamageValuesRegisterProcedure.execute(player.level(), player);
        }
        return changed || damageChanged;
    }

    /** Same formula as Cursed Fate: base (more with Perfect Body) + Level * 0.6. */
    private static void setMaxHealth(ServerPlayer player, PlayerVariables vars) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        double base = vars.PerfectBody ? PERFECT_BODY_HEALTH : BASE_HEALTH;
        maxHealth.setBaseValue(base + vars.Level * HEALTH_PER_LEVEL);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
