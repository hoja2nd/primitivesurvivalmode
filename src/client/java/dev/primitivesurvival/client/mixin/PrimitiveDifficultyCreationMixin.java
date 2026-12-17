package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab")
public abstract class PrimitiveDifficultyCreationMixin {
    @Unique private CycleButton<Difficulty> primitive$button;

    // The native listener assigns the base difficulty tooltip after setValue.
    @Inject(method="<init>",at=@At("TAIL"))
    private void primitive$description(CreateWorldScreen screen,CallbackInfo ci){
        screen.getUiState().addListener(ui->PrimitiveDifficultyClient.tooltip(primitive$button));
        PrimitiveDifficultyClient.tooltip(primitive$button);
    }
    @WrapOperation(method="<init>",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/components/CycleButton$Builder;create(IIIILnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/CycleButton$OnValueChange;)Lnet/minecraft/client/gui/components/CycleButton;",ordinal=1))
    private CycleButton<Difficulty> primitive$choice(CycleButton.Builder<Difficulty> builder,int x,int y,int width,int height,Component name,CycleButton.OnValueChange<Difficulty> change,Operation<CycleButton<Difficulty>> original,CreateWorldScreen screen){
        return primitive$button=PrimitiveDifficultyClient.worldCreation(original.call(builder,x,y,width,height,name,change),screen.getUiState());
    }
}
