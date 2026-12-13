package dev.primitivesurvival.client;

import dev.primitivesurvival.storage.MaterialPouchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class MaterialPouchScreen extends AbstractContainerScreen<MaterialPouchMenu> {
    public MaterialPouchScreen(MaterialPouchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, InventoryTabs.WIDTH, InventoryTabs.HEIGHT);
    }
    @Override protected void init() {
        super.init();
        leftPos = InventoryTabs.left(width);
        InventoryTabs.attach(this, true);
        for(int page = 0; page < 2; page++) {
            int target = page;
            addRenderableWidget(Button.builder(Component.literal(Integer.toString(page + 1)), b -> {
                ((dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)this).primitive$skipRelease(true);
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, target);
            }).bounds(leftPos + 147 + page * 18, topPos + 3, 16, 13).build());
        }
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title.copy().append(" " + (menu.page() + 1) + "/2"), 8, 6, 0xFF404040, false);
        g.text(font, Component.translatable("primitive.inventory"), 8, 73, 0xFF404040, false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        InventoryRecipeBook.panel(g, leftPos, topPos, imageWidth, imageHeight);
        for(var slot : menu.slots) {
            if(!slot.isActive()) continue;
            g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFF373737);
            g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF8B8B8B);
        }
    }
}
