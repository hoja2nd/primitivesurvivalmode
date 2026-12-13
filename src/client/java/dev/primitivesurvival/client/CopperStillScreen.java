package dev.primitivesurvival.client;

import dev.primitivesurvival.brewing.CopperStillMenu;
import dev.primitivesurvival.brewing.BrewingBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class CopperStillScreen extends AbstractContainerScreen<CopperStillMenu> {
    public CopperStillScreen(CopperStillMenu m,Inventory i,Component t){super(m,i,t,176,201);}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int x,int y){
        g.text(font,title,8,6,0xFF404040,false);
        String drink = switch (menu.data.get(3)) {
            case 1 -> "primitive.still.beer";
            case 2 -> "primitive.still.mead";
            case 3 -> "primitive.still.cane_wine";
            default -> "primitive.still.empty";
        };
        g.text(font,Component.translatable(menu.data.get(2)==0?"primitive.still.empty":drink),80,68,0xFF404040,false);
        g.text(font,Component.translatable("primitive.still.amount",menu.data.get(2)),80,80,0xFF404040,false);
        if(menu.data.get(4)==2)g.text(font,Component.translatable("primitive.pot.small_hearth"),8,51,0xFF885522,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float d){
        InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);for(var s:menu.slots){g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,0xFF373737);g.fill(leftPos+s.x,topPos+s.y,leftPos+s.x+16,topPos+s.y+16,0xFF8B8B8B);}
        SlotHints.pot(g,leftPos+menu.getSlot(0).x,topPos+menu.getSlot(0).y);
        if(!menu.getSlot(1).hasItem())SlotHints.bottle(g,leftPos+menu.getSlot(1).x,topPos+menu.getSlot(1).y);
        int fill=menu.data.get(1)==0?0:24*menu.data.get(0)/menu.data.get(1);g.fill(leftPos+76,topPos+31,leftPos+100,topPos+37,0xFF777777);g.fill(leftPos+76,topPos+31,leftPos+76+fill,topPos+37,0xFFE2C895);
        if(menu.data.get(2)>0)g.fill(leftPos+66,topPos+73,leftPos+72,topPos+90,BrewingBlockEntity.liquidColor(menu.data.get(3)));
    }
}
