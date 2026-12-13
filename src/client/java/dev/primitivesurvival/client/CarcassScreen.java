package dev.primitivesurvival.client;
import dev.primitivesurvival.carcass.CarcassMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
public final class CarcassScreen extends AbstractContainerScreen<CarcassMenu> {
    public CarcassScreen(CarcassMenu menu,Inventory inventory,Component title){super(menu,inventory,title,176,186);}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        g.text(font,title,8,6,0xFF404040,false);
        g.text(font,Component.translatable("container.inventory"),8,92,0xFF404040,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var slot:menu.slots){g.fill(leftPos+slot.x-1,topPos+slot.y-1,leftPos+slot.x+17,topPos+slot.y+17,0xFF373737);g.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+16,0xFF8B8B8B);}
    }
}
