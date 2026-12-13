package dev.primitivesurvival.client;
import dev.primitivesurvival.carcass.CorpseInventoryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
public final class CorpseInventoryScreen extends AbstractContainerScreen<CorpseInventoryMenu> {
    private Button tooth;
    public CorpseInventoryScreen(CorpseInventoryMenu menu,Inventory inventory,Component title){super(menu,inventory,title,176,186);}
    @Override protected void init(){super.init();var slot=menu.getSlot(CorpseInventoryMenu.TOOTH_CELL);tooth=addRenderableWidget(new Button(leftPos+slot.x,topPos+slot.y,16,16,Component.translatable("primitive.molar.name"),b->Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId,CorpseInventoryMenu.TOOTH_BUTTON),supplier->supplier.get()){
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta){if(isHoveredOrFocused())g.fill(getX(),getY(),getX()+16,getY()+16,0x60ffffff);MolarDisplay.icon(g,getX(),getY());g.text(font,"1",getX()+10,getY()+8,0xff404040,false);}
    });tooth.visible=menu.hasTooth();tooth.active=tooth.visible;}
    @Override protected void containerTick(){super.containerTick();if(tooth!=null){tooth.visible=menu.hasTooth();tooth.active=menu.hasTooth();String status=menu.hasHammer()?"primitive.molar.extract":"primitive.molar.need_hammer";tooth.setTooltip(Tooltip.create(Component.translatable("primitive.molar.name").append("\n").append(Component.translatable(status))));}}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(event.button()==3&&tooth!=null&&tooth.visible&&tooth.active&&event.x()>=tooth.getX()&&event.x()<tooth.getX()+16&&event.y()>=tooth.getY()&&event.y()<tooth.getY()+16){
            Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId,CorpseInventoryMenu.TOOTH_BUTTON);
            return true;
        }
        return super.mouseClicked(event,twice);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){g.text(font,title,8,6,0xff404040,false);g.text(font,Component.translatable("container.inventory"),8,92,0xff404040,false);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){InventoryRecipeBook.panel(g,leftPos,topPos,imageWidth,imageHeight);for(var s:menu.slots){g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,0xff373737);g.fill(leftPos+s.x,topPos+s.y,leftPos+s.x+16,topPos+s.y+16,0xff8b8b8b);}}
}
