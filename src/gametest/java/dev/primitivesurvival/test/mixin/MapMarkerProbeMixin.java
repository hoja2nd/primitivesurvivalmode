package dev.primitivesurvival.test.mixin;
import dev.primitivesurvival.client.map.MapMarkers;
import dev.primitivesurvival.test.Map277ClientTest;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MapMarkers.class)
public abstract class MapMarkerProbeMixin {
    @Inject(method="draw",at=@At("TAIL"))
    private static void submitted(GuiGraphicsExtractor graphics,int x,int y,int w,int h,double cx,double cz,double scale,int size,CallbackInfo ci){Map277ClientTest.drawn(x,y,w,h,cx,cz,scale,size);}
}
