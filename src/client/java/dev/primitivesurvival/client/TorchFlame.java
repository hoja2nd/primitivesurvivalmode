package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.fire.Torches;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.*;

/** Each submitted item captures its own remaining flame; lantern flames keep their original renderer. */
public final class TorchFlame implements SpecialModelRenderer<TorchFlame.Frame> {
    public record Frame(float phase,float amount){}
    private final HeldCandleFlame flame;
    // Center of opaque source texel (25,5), on the cap's x-y=20 edge.
    private static final Vector3fc TIP=new Vector3f(25.5F/32,26.5F/32,.5F);
    public TorchFlame(boolean first){flame=new HeldCandleFlame(first,HeldCandleFlame.ROOT,HeldCandleFlame.WIDTH,HeldCandleFlame.HEIGHT);}
    @Override public Frame extractArgument(ItemStack stack){var c=Minecraft.getInstance();c.getTextureManager().getTexture(HeldCandleFlame.TEXTURE);long now=dev.primitivesurvival.fire.LightingClock.now(),deadline=stack.getOrDefault(ModComponents.TORCH_DEADLINE,Long.MAX_VALUE);return new Frame(c.level==null?0:c.level.getGameTime()%1000,Torches.flame(deadline,now));}
    @Override public void submit(Frame frame,PoseStack pose,SubmitNodeCollector collector,int light,int overlay,boolean foil,int outline){
        if(frame==null)return;
        // Keep the full-size approved anchor; a dwindling flame emerges at the exposed cap.
        var anchor=new Vector3f(HeldCandleFlame.ROOT).lerp(TIP,1-frame.amount());
        flame.submitScaledAt(frame.phase(),frame.amount(),anchor,pose,collector,light,overlay,foil,outline);
    }
    @Override public void getExtents(Consumer<Vector3fc> out){flame.getExtents(out);}
    public record Unbaked(boolean firstPerson) implements SpecialModelRenderer.Unbaked<Frame>{
        public static final MapCodec<Unbaked> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.BOOL.optionalFieldOf("first_person",false).forGetter(Unbaked::firstPerson)).apply(i,Unbaked::new));
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public TorchFlame bake(SpecialModelRenderer.BakingContext context){return new TorchFlame(firstPerson);}
    }
}
