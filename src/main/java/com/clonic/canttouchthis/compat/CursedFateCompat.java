package com.clonic.canttouchthis.compat;

import com.clonic.canttouchthis.CantTouchThis;
import com.clonic.canttouchthis.Restrictions;
import cursedfate.network.CursedfateModVariables;
import cursedfate.network.CursedfateModVariables.PlayerVariables;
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

import java.util.Set;

/**
 * Cursed Fate (JJK) integration: players in a group with {@code "cursedfate_non_sorcerer": true}
 * are not sorcerers. They get no technique (the first-join roll is undone, and techniques given by
 * commands are taken away) and they gain no Cursed Fate XP or levels, so no extra max health.
 * They can still do everything else in the mod.
 *
 * <p>Separately, {@code "cursedfate_no_mastery": ["melee", "weapon", "cursed_energy", "innate"]} keeps those
 * masteries at level 0, which also removes the bonus each one gives (damage, or max cursed energy).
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
    private static final double BASE_CURSED_ENERGY_MAX = 100.0;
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
        Set<String> noMastery = Restrictions.cursedFateNoMastery(player);
        CompoundTag data = player.getPersistentData();
        player.getCapability(CursedfateModVariables.PLAYER_VARIABLES_CAPABILITY).ifPresent(vars -> {
            if (!noMastery.isEmpty() && resetMasteries(vars, noMastery)) {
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
                    resetMaxHealth(player, vars.PerfectBody);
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
     * Puts the listed masteries back to level 0 with no XP. Cursed Fate works out the bonuses from the levels,
     * but we zero them too so they're gone right away. @return true if anything changed
     */
    private static boolean resetMasteries(PlayerVariables vars, Set<String> masteries) {
        boolean changed = false;
        if (masteries.contains("melee") && (vars.StrengthMastery != 0 || vars.MeleeMasteryXp != 0)) {
            vars.StrengthMastery = 0;
            vars.MeleeMasteryXp = 0;
            vars.MeleeDamageBoost = 0;
            changed = true;
        }
        if (masteries.contains("weapon") && (vars.WeaponMastery != 0 || vars.WeaponMasteryXp != 0)) {
            vars.WeaponMastery = 0;
            vars.WeaponMasteryXp = 0;
            vars.WeaponDamageBoost = 0;
            changed = true;
        }
        if (masteries.contains("cursed_energy") && (vars.CEMastery != 0 || vars.CEMasteryXp != 0)) {
            vars.CEMastery = 0;
            vars.CEMasteryXp = 0;
            vars.CursedEnegryMax = BASE_CURSED_ENERGY_MAX; // Cursed Fate: 100 + CEMastery * 65
            vars.CursedEnegry = Math.min(vars.CursedEnegry, BASE_CURSED_ENERGY_MAX);
            changed = true;
        }
        if (masteries.contains("innate")
                && (vars.InnateMastery != 0 || vars.InnateMasteryXp != 0 || vars.InnateXPReworked != 0)) {
            vars.InnateMastery = 0;
            vars.InnateMasteryXp = 0;
            vars.InnateXPReworked = 0;
            vars.InnateDamageBoost = 0;
            changed = true;
        }
        return changed;
    }

    /** Cursed Fate sets max health to base + Level * 0.6; with Level 0 that's just the base. */
    private static void resetMaxHealth(ServerPlayer player, boolean perfectBody) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        maxHealth.setBaseValue(perfectBody ? PERFECT_BODY_HEALTH : BASE_HEALTH);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
