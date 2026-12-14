// Compile-only stub, NOT shipped in the mod jar: lets Can't Touch This build without the real mod installed.
// It only declares what compat/ uses; at runtime the real mod provides the real class. Must match the real
// signatures exactly (checked against the real jars, see "Building from source" in README.md).
package cursedfate.procedures;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;

public class DamageValuesRegisterProcedure {
    public static void execute(LevelAccessor world, Entity entity) {
        throw new UnsupportedOperationException("stub");
    }
}
