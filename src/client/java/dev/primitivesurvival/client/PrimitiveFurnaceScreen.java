package dev.primitivesurvival.client;

import dev.primitivesurvival.furnace.PrimitiveFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class PrimitiveFurnaceScreen extends AbstractContainerScreen<PrimitiveFurnaceMenu> {
    public PrimitiveFurnaceScreen(PrimitiveFurnaceMenu menu, Inventory inventory, Component title) { super(menu, inventory, title, 190, 210); }
    @Override protected void init() {
        super.init(); topPos = Math.max(22, topPos); InventoryRecipeBook.attach(this);
        InventoryTabs.attachFurnace(this, 126);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, 8, 6, 0xFF404040, false);
        g.text(font, Component.translatable("primitive.furnace.fuels"), 8, 54, 0xFF404040, false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        InventoryRecipeBook.panel(g, leftPos, topPos, imageWidth, imageHeight);
        for(var slot : menu.slots) {
            if(!slot.isActive()) continue;
            g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFF373737);
            g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF8B8B8B);
        }
        g.fill(leftPos + 79, topPos + 29, leftPos + 103, topPos + 37, 0xFF888888);
        g.fill(leftPos + 79, topPos + 29, leftPos + 79 + menu.progress(), topPos + 37, 0xFFEEEEEE);
        g.text(font, menu.lit() ? "●" : "○", leftPos + 154, topPos + 74, menu.lit() ? (menu.soulHeat()?0xFF30DDF5:0xFFEE8822) : 0xFF555555, false);
        var book = InventoryRecipeBook.get(this); if(book != null) book.draw(g, mx, my);
    }
    @Override protected boolean hasClickedOutside(double x, double y, int left, int top) {
        var book = InventoryRecipeBook.get(this);
        return (book == null || !book.contains(x, y)) && super.hasClickedOutside(x, y, left, top);
    }
}
