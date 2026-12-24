package dev.primitivesurvival.client;
import dev.primitivesurvival.tribes.MercenaryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
public final class MercenaryScreen extends AbstractContainerScreen<MercenaryMenu> {
    private Button hire,attack,defend,dismiss;
    public MercenaryScreen(MercenaryMenu menu,Inventory inventory,Component title){super(menu,inventory,title,320,153);}
    private Button button(String key,int y,int id){return addRenderableWidget(Button.builder(Component.translatable(key),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id)).bounds(leftPos+10,topPos+y,300,17).build());}
    @Override protected void init(){super.init();hire=button("primitive.mercenary.hire",52,0);attack=button("primitive.mercenary.attack_only",83,1);defend=button("primitive.mercenary.defend",102,2);dismiss=button("primitive.mercenary.dismiss",121,3);refreshActions();}
    private void refreshActions(){
        if(hire==null)return;
        boolean available=menu.state()==0, owned=menu.state()==1;
        hire.visible=available;
        hire.active=available&&menu.count()<3;
        attack.visible=defend.visible=dismiss.visible=owned;
        attack.active=owned&&menu.mode()!=0;
        defend.active=owned&&menu.mode()!=1;
        dismiss.active=owned;
    }
    @Override protected void containerTick(){super.containerTick();refreshActions();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float delta){refreshActions();super.extractRenderState(g,x,y,delta);}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int x,int y){
        g.text(font,title,10,8,0xff403a30,false);
        if(menu.state()>=0){
            g.text(font,Component.translatable("primitive.mercenary.count",menu.count()),10,24,0xff403a30,false);
            g.text(font,Component.translatable("primitive.mercenary.price",menu.price()),10,40,0xff403a30,false);
        }
        if(menu.state()==1){
            g.text(font,Component.translatable("primitive.mercenary.inventory"),MercenaryMenu.MERCENARY_X,8,0xff403a30,false);
        }
        if(menu.status()>0)g.text(font,Component.translatable("primitive.mercenary.status."+menu.status()),10,menu.state()==1?67:76,menu.status()==2||menu.status()==3||menu.status()==4||menu.status()==6?0xff803030:0xff305030,false);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float delta){
        InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var slot:menu.slots)if(slot.isActive()){
            int sx=leftPos+slot.x, sy=topPos+slot.y;
            g.fill(sx-1,sy-1,sx+17,sy+17,0xff373737);
            g.fill(sx,sy,sx+16,sy+16,0xff8b8b8b);
        }
    }
}
