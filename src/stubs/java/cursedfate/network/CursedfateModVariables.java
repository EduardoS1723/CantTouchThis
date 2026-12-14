// Compile-only stub, NOT shipped in the mod jar: lets Can't Touch This build without the real mod installed.
// It only declares what compat/ uses; at runtime the real mod provides the real class. Must match the real
// signatures exactly (checked against the real jars, see "Building from source" in README.md).
package cursedfate.network;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.Capability;

public class CursedfateModVariables {
    public static final Capability<PlayerVariables> PLAYER_VARIABLES_CAPABILITY = null;

    public static class PlayerVariables {
        public String Technique;
        public boolean PerfectBody;
        public double Level;
        public double xp;
        public double xpMaxLevel;
        public double StrengthMastery;
        public double MeleeMasteryXp;
        public double WeaponMastery;
        public double WeaponMasteryXp;
        public double InnateMastery;
        public double InnateMasteryXp;
        public double InnateXPReworked;
        public double CEMastery;
        public double CEMasteryXp;
        public double CursedEnegry;
        public double CursedEnegryMax;

        public void syncPlayerVariables(Entity entity) {
            throw new UnsupportedOperationException("stub");
        }
    }
}
