package dev.primitivesurvival.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Map the installed gold block's shade order onto the ingot palette before mip generation. */
@Mixin(SpriteContents.class)
abstract class GoldBlockColorMixin {
    @Shadow @Final private Identifier name;
    @Shadow @Final private NativeImage originalImage;
    @Unique private static final int[] PRIMITIVE_GOLD={
        0x805324,0x986324,0xac792c,0xb78735,0xc5973e,0xd7ab4b,0xf0cd70,0xfff1b5
    };

    @Unique private static int primitive$light(int color) {
        return 3*((color>>16)&255)+6*((color>>8)&255)+(color&255);
    }

    @Inject(method="<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V",at=@At("TAIL"))
    private void primitive$gold(CallbackInfo ci) {
        if(!name.getNamespace().equals("minecraft") || !name.getPath().equals("block/gold_block")) return;
        var image=originalImage;
        int[] shades=Arrays.stream(image.getPixels()).filter(c->(c>>>24)!=0)
            .map(c->primitive$light(c)).distinct().sorted().toArray();
        if(shades.length<2) return;
        for(int y=0;y<image.getHeight();y++) for(int x=0;x<image.getWidth();x++) {
            int c=image.getPixel(x,y);
            if((c>>>24)==0) continue;
            int shade=Arrays.binarySearch(shades,primitive$light(c));
            int index=Math.round(shade*7F/(shades.length-1));
            image.setPixel(x,y,(c&0xff000000)|PRIMITIVE_GOLD[index]);
        }
    }
}
