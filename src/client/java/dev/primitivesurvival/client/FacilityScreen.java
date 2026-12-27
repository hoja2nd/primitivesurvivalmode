package dev.primitivesurvival.client;
import dev.primitivesurvival.metallurgy.FacilityMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
public final class FacilityScreen extends AbstractContainerScreen<FacilityMenu> {
    public FacilityScreen(FacilityMenu menu,Inventory inventory,Component title) { super(menu,inventory,title,190,224); }
    @Override protected void init() { super.init(); InventoryRecipeBook.attach(this); InventoryTabs.attachFurnace(this,140); }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int x,int y) {
        g.text(font,Component.translatable("block.primitive_survival."+menu.stationName()),8,6,0xFF404040,false);
        if(menu.brewingPot()){g.text(font,Component.translatable("primitive.pot.mash_gauge"),103,17,0xFF404040,false);g.text(font,Component.translatable(menu.vinegarStage()?"primitive.pot.vinegar_gauge":"primitive.pot.ferment_gauge"),103,53,0xFF404040,false);}
        g.text(font,Component.translatable("primitive.hearth.fuels"),26,72,0xFF404040,false);
        if(menu.getSlot(21).isActive())g.text(font,Component.translatable("primitive.hearth.legacy_tool"),126,122,0xFF404040,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var s:menu.slots) { if(!s.isActive())continue; g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,0xFF373737); g.fill(leftPos+s.x,topPos+s.y,leftPos+s.x+16,topPos+s.y+16,0xFF8B8B8B); }
        if(menu.large()&&!menu.getSlot(20).hasItem())SlotHints.bellows(g,leftPos+menu.getSlot(20).x,topPos+menu.getSlot(20).y);
        if(menu.brewingPot()){
            g.fill(leftPos+103,topPos+29,leftPos+151,topPos+33,0xFF888888);g.fill(leftPos+103,topPos+29,leftPos+103+menu.mashProgress(),topPos+33,0xFFD39B45);
            g.fill(leftPos+103,topPos+65,leftPos+151,topPos+69,0xFF888888);g.fill(leftPos+103,topPos+65,leftPos+103+(menu.vinegarStage()?menu.vinegarProgress():menu.fermentProgress()),topPos+69,menu.vinegarStage()?0xFFD9B26C:0xFF87A952);
        }else{
            int x=leftPos+menu.getSlot(4).x+(menu.large()?37:41),y=topPos+43;
            boolean parallel=menu.large()&&menu.cellGauge(4)>=0;
            int fill=parallel?18:menu.progress()*18/24;
            g.fill(x,y-2,x+18,y+2,0xFF888888);
            g.fill(x,y-2,x+fill,y+2,parallel?0xFF555555:0xFFEEEEEE);
            for(int i=0;i<5;i++)g.fill(x+18+i,y-5+i,x+19+i,y+5-i,0xFF777777);
            if(parallel)for(int i=0;i<9;i++){
                int amount=menu.cellGauge(i);
                if(amount<=0)continue;
                var slot=menu.getSlot(menu.resultIndex(i));
                int sx=leftPos+slot.x,sy=topPos+slot.y+14;
                g.fill(sx,sy,sx+16,sy+2,0xFF44382B);
                g.fill(sx,sy,sx+amount,sy+2,menu.soulHeat()?0xFF5BEDFF:0xFFFFC45E);
            }
        }
        g.text(font,menu.lit()?"●":"○",leftPos+124,topPos+86,menu.lit()?(menu.soulHeat()?0xFF30DDF5:0xFFEE8822):0xFF555555,false);
        var book=InventoryRecipeBook.get(this); if(book!=null) book.draw(g,mx,my);
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top) {
        var book=InventoryRecipeBook.get(this); return (book==null || !book.contains(x,y)) && super.hasClickedOutside(x,y,left,top);
    }
}
