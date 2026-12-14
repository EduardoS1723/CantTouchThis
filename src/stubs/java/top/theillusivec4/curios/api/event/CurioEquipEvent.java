// Compile-only stub, NOT shipped in the mod jar: lets Can't Touch This build without the real mod installed.
// It only declares what compat/ uses; at runtime the real mod provides the real class. Must match the real
// signatures exactly (checked against the real jars, see "Building from source" in README.md).
package top.theillusivec4.curios.api.event;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;
import top.theillusivec4.curios.api.SlotContext;

public class CurioEquipEvent extends LivingEvent {
    public CurioEquipEvent(ItemStack stack, SlotContext slotContext) {
        super(slotContext.entity());
        throw new UnsupportedOperationException("stub");
    }

    public SlotContext getSlotContext() {
        throw new UnsupportedOperationException("stub");
    }

    public ItemStack getStack() {
        throw new UnsupportedOperationException("stub");
    }
}
