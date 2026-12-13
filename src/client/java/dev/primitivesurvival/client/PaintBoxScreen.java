package dev.primitivesurvival.client;
import dev.primitivesurvival.painting.PaintBoxes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
public final class PaintBoxScreen extends AbstractContainerScreen<PaintBoxes.Menu>{
    public PaintBoxScreen(PaintBoxes.Menu m,Inventory i,Component title){super(m,i,title,176,166);}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int x,int y){g.text(font,title,8,6,0xff404040,false);g.text(font,Component.translatable("container.inventory"),8,73,0xff404040,false);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float delta){InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);for(var s:menu.slots){g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,0xff373737);g.fill(leftPos+s.x,topPos+s.y,leftPos+s.x+16,topPos+s.y+16,0xff8b8b8b);}}
}
