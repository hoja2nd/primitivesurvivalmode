package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.primitivesurvival.client.DelayedHearts;
import net.minecraft.client.gui.*;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class DelayedHeartsMixin {
    @Inject(method="extractHearts",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/Hud;extractHeart(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Hud$HeartType;IIZZZ)V",ordinal=3,shift=At.Shift.AFTER))
    private void primitive$pendingDamage(GuiGraphicsExtractor graphics,Player player,int xLeft,int yBase,int rowHeight,int offset,float maxHealth,int health,int oldHealth,int absorption,boolean blink,CallbackInfo ci,@Local(name="containerIndex") int index,@Local(name="xo") int x,@Local(name="yo") int y,@Local(name="isHardcore") boolean hardcore){
        DelayedHearts.draw(graphics,player,health,index,x,y,hardcore);
    }
}
