package dev.primitivesurvival.client;

import dev.primitivesurvival.metallurgy.DistillerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class DistillerScreen extends AbstractContainerScreen<DistillerMenu> {
    public DistillerScreen(DistillerMenu menu,Inventory inventory,Component title){super(menu,inventory,title,176,166);}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int x,int y){
        g.text(font,title,8,6,0xFF404040,false);
        g.text(font,Component.translatable("primitive.distiller.output"),105,23,0xFF404040,false);
        g.text(font,Component.translatable("primitive.distiller.heat"),8,61,0xFF404040,false);
        g.text(font,playerInventoryTitle,8,73,0xFF404040,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var s:menu.slots){g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,0xFF373737);g.fill(leftPos+s.x,topPos+s.y,leftPos+s.x+16,topPos+s.y+16,0xFF8B8B8B);}
        if(!menu.getSlot(0).hasItem())SlotHints.bottle(g,leftPos+menu.getSlot(0).x,topPos+menu.getSlot(0).y);
        g.text(font,"→",leftPos+80,topPos+39,0xFF555555,false);
    }
}
