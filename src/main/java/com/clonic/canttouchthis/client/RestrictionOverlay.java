package com.clonic.canttouchthis.client;

import com.clonic.canttouchthis.CantTouchThis;
import com.clonic.canttouchthis.ClientRestrictions;
import com.clonic.canttouchthis.config.Group;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws a red X over restricted items: the hovered inventory slot and the selected hotbar slot. */
@Mod.EventBusSubscriber(modid = CantTouchThis.MODID, value = Dist.CLIENT)
public final class RestrictionOverlay {

    private static final int X_COLOR = 0xFFE02020;
    private static final int SHADOW_COLOR = 0xB0000000;
    /** Above the item icons, which render around z = 150-250. */
    private static final float Z = 300;

    private RestrictionOverlay() {}

    /** Hovered slot in any inventory/container screen (incl. creative). */
    @SubscribeEvent
    public static void onContainerForeground(ContainerScreenEvent.Render.Foreground event) {
        Slot slot = event.getContainerScreen().getSlotUnderMouse();
        if (slot != null && ClientRestrictions.blockingGroup(slot.getItem()) != null) {
            // The pose is already moved to the container's top-left corner here, so slot.x/y work directly.
            drawX(event.getGuiGraphics(), slot.x, slot.y);
        }
    }

    /** Selected hotbar slot. */
    @SubscribeEvent
    public static void onHotbar(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.options.hideGui) {
            return;
        }
        int selected = mc.player.getInventory().selected;
        ItemStack stack = mc.player.getInventory().getItem(selected);
        if (ClientRestrictions.blockingGroup(stack) == null) {
            return;
        }
        // Same position vanilla uses for hotbar item icons.
        int x = event.getWindow().getGuiScaledWidth() / 2 - 90 + selected * 20 + 2;
        int y = event.getWindow().getGuiScaledHeight() - 16 - 3;
        drawX(event.getGuiGraphics(), x, y);
    }

    /** Adds a red "Restricted" line to the item's tooltip. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Group group = ClientRestrictions.blockingGroup(event.getItemStack());
        if (group != null) {
            event.getToolTip().add(Component.literal("✖ Restricted for group '" + group.name() + "'")
                    .withStyle(ChatFormatting.RED));
        }
    }

    /** Forget the last server's rules when leaving it. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientRestrictions.clear();
    }

    /** A 2px-thick X across a 16x16 item slot, with a dark shadow so it shows on any item. */
    private static void drawX(GuiGraphics g, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(0, 0, Z);
        drawCross(g, x + 1, y + 1, SHADOW_COLOR);
        drawCross(g, x, y, X_COLOR);
        g.pose().popPose();
    }

    private static void drawCross(GuiGraphics g, int x, int y, int color) {
        for (int i = 0; i < 15; i++) {
            g.fill(x + i, y + i, x + i + 2, y + i + 2, color);           // top-left → bottom-right
            g.fill(x + 14 - i, y + i, x + 16 - i, y + i + 2, color);     // top-right → bottom-left
        }
    }
}
