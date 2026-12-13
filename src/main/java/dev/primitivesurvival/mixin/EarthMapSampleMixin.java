package dev.primitivesurvival.mixin;

import com.thedeathlycow.novoatlas.impl.image.MapImage;
import com.thedeathlycow.novoatlas.impl.image.MapInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** NovoAtlas repeats both image axes by default; Earth repeats longitude and clamps latitude. */
@Mixin(value=MapImage.class,remap=false)
public abstract class EarthMapSampleMixin {
    @ModifyVariable(method="sample",at=@At("HEAD"),argsOnly=true,ordinal=1)
    private int primitive$clampLatitude(int z,int x,int originalZ,MapInfo info) {
        var id=info.heightMap().identifier();
        if(!id.getNamespace().equals("primitive_survival")||!id.getPath().startsWith("earth"))return z;
        double scale=info.horizontalScale().value(),height=((MapImage)(Object)this).height();
        return Math.clamp(z,(int)Math.ceil(-height*.5*scale),(int)Math.floor((height*.5-1)*scale));
    }
}
