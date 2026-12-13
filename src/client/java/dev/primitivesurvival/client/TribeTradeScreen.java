package dev.primitivesurvival.client;

import dev.primitivesurvival.tribes.TradeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Four distinct inventories; only qualitative judgement is shown, never per-item prices. */
public final class TribeTradeScreen extends AbstractContainerScreen<TradeMenu> {
    private Button accept,recruit;
    public TribeTradeScreen(TradeMenu menu,Inventory inventory,Component title){super(menu,inventory,title,390,226);}
    public void update(String json){/* Native container slots/data already synchronize all real stock. */}
    @Override protected void init(){
        super.init();
        recruit=addRenderableWidget(Button.builder(Component.translatable("primitive.mercenary.title"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,3)).bounds(leftPos+292,topPos+198,90,20).build());
        accept=addRenderableWidget(Button.builder(Component.translatable("primitive.trade.accept"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)).bounds(leftPos+114,topPos+198,78,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1)).bounds(leftPos+200,topPos+198,78,20).build());
        addRenderableWidget(Button.builder(Component.literal("↻"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,2)).bounds(leftPos+174,topPos+17,22,15).build());
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        g.text(font,title,8,6,0xff403a30,false);
        g.text(font,Component.translatable(menu.page()==0?"primitive.trade.own_stock":"primitive.trade.pouch",menu.page()),8,22,0xff403a30,false);
        g.text(font,Component.translatable("primitive.trade.their_stock"),246,22,0xff403a30,false);
        g.text(font,Component.translatable("primitive.trade.you_receive"),40,118,0xff324a64,false);
        g.text(font,Component.translatable("primitive.trade.they_receive"),250,118,0xff645032,false);
        g.text(font,Component.literal("⇄"),190,141,0xff554b3b,false);
        g.text(font,Component.translatable("primitive.trade.judgement."+menu.status()),8,175,judgementColor(menu.status()),false);
        g.text(font,Component.translatable("primitive.trade.controls"),8,186,0xff605b50,false);
        if(recruit!=null)recruit.visible=menu.canRecruit();
        if(accept!=null)accept.active=menu.status()==1&&menu.getCarried().isEmpty();
    }
    public static int judgementColor(int status){return status==8?0xffffff55:status==1||status==6?0xff405c32:0xff784a32;}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(int i=0;i<menu.slots.size();i++){var slot=menu.slots.get(i);if(!slot.isActive())continue;
            int border=i>=TradeMenu.TAKE_START?0xff426685:i>=TradeMenu.GIVE_START?0xff8a6938:0xff373737;
            g.fill(leftPos+slot.x-1,topPos+slot.y-1,leftPos+slot.x+17,topPos+slot.y+17,border);g.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+16,0xff8b8b8b);
        }
    }
}
