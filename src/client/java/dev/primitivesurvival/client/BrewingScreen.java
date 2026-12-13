package dev.primitivesurvival.client;

import dev.primitivesurvival.brewing.BrewingMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BrewingScreen extends AbstractContainerScreen<BrewingMenu> {
    public BrewingScreen(BrewingMenu menu,Inventory inv,Component title){super(menu,inv,title,190,224);}
    @Override protected void init(){super.init();InventoryRecipeBook.attach(this);}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int x,int y){
        g.text(font,title,8,6,0xFF404040,false);
        g.text(font,Component.translatable("primitive.brewing.containers"),110,88,0xFF404040,false);
        int ticks=Math.max(0,menu.data.get(2)-menu.data.get(1));
        g.text(font,Component.translatable("primitive.brewing.status."+menu.data.get(3)),8,110,0xFF404040,false);
        if(menu.data.get(2)>0)g.text(font,Component.translatable("primitive.brewing.remaining",(ticks+19)/20),8,123,0xFF404040,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var s:menu.slots){g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,0xFF373737);g.fill(leftPos+s.x,topPos+s.y,leftPos+s.x+16,topPos+s.y+16,0xFF8B8B8B);}
        g.fill(leftPos+96,topPos+39,leftPos+121,topPos+45,0xFF888888);
        int fill=menu.data.get(2)==0?0:25*menu.data.get(1)/menu.data.get(2);g.fill(leftPos+96,topPos+39,leftPos+96+fill,topPos+45,0xFFE5BE76);
        var book=InventoryRecipeBook.get(this);if(book!=null)book.draw(g,mx,my);
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top){var book=InventoryRecipeBook.get(this);return(book==null||!book.contains(x,y))&&super.hasClickedOutside(x,y,left,top);}
}
