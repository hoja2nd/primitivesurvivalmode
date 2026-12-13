package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.mounts.Mounts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractMountInventoryScreen.class)
public abstract class MountScreenMixin<T extends AbstractMountInventoryMenu> extends AbstractContainerScreen<T> {
    @Shadow @Final protected LivingEntity mount;
    protected MountScreenMixin(T m,Inventory i,Component t){super(m,i,t);}
    @Inject(method="extractBackground",at=@At("TAIL"))
    private void primitive$reinsFrame(GuiGraphicsExtractor g,int mx,int my,float delta,CallbackInfo ci){
        if(!Mounts.supports(mount))return;
        var horse=(net.minecraft.world.entity.animal.equine.AbstractHorse)mount;
        if(horse.isTamed()){
            g.blitSprite(RenderPipelines.GUI_TEXTURED,net.minecraft.resources.Identifier.withDefaultNamespace("container/slot"),leftPos+7,topPos+35,18,18);
            if(menu.getSlot(1).getItem().isEmpty())g.blit(RenderPipelines.GUI_TEXTURED,net.minecraft.resources.Identifier.parse("primitive_survival:textures/item/rope.png"),leftPos+8,topPos+36,0F,0F,16,16,32,32,32,32,0x66ffffff);
        }
        if(horse.getInventoryColumns()==6){
            // Preserve the first fifteen native cargo slots; extend the panel for the extra column.
            g.fill(leftPos+176,topPos+13,leftPos+192,topPos+76,0xffc6c6c6);
        }
    }
}
