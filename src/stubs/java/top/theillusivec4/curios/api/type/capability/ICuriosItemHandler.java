// Compile-only stub, NOT shipped in the mod jar: lets Can't Touch This build without the real mod installed.
// It only declares what compat/ uses; at runtime the real mod provides the real class. Must match the real
// signatures exactly (checked against the real jars, see "Building from source" in README.md).
package top.theillusivec4.curios.api.type.capability;

import net.minecraftforge.items.IItemHandlerModifiable;

public interface ICuriosItemHandler {
    IItemHandlerModifiable getEquippedCurios();
}
