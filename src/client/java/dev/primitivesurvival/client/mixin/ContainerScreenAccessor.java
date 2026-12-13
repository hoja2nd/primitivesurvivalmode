package dev.primitivesurvival.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos") int primitive$getLeft();
    @Accessor("topPos") int primitive$getTop();
    @Accessor("imageWidth") int primitive$getWidth();
    @Accessor("imageHeight") int primitive$getHeight();
    @Accessor("leftPos") void primitive$setLeft(int x);
    @org.spongepowered.asm.mixin.Mutable @Accessor("imageWidth") void primitive$setWidth(int width);
    @Accessor("skipNextRelease") void primitive$skipRelease(boolean skip);
}
