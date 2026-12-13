package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets="net.minecraft.client.gui.screens.WorldOptionsScreen$DifficultyButtons")
public abstract class PrimitiveDifficultyOptionsMixin {
    @WrapOperation(method="create",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/components/CycleButton$Builder;create(IIIILnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/CycleButton$OnValueChange;)Lnet/minecraft/client/gui/components/CycleButton;"))
    private static CycleButton<Difficulty> primitive$choice(CycleButton.Builder<Difficulty> builder,int x,int y,int width,int height,Component name,CycleButton.OnValueChange<Difficulty> change,Operation<CycleButton<Difficulty>> original,Minecraft client,Level level,WorldOptionsScreen screen){
        return PrimitiveDifficultyClient.inGame(original.call(builder,x,y,width,height,name,change),screen);
    }
}
