package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;

/** Uses the same geometry and atlas as the worn hat, in its neutral pose. */
public final class FurHatItemRenderer implements SpecialModelRenderer<Void> {
    private final ModelPart head;
    private final RenderType renderType;
    private final boolean fox;

    private FurHatItemRenderer(String kind) {
        head = TrophyFurModels.itemModel(kind);
        renderType = RenderTypes.entityCutout(TrophyFurModels.texture(kind));
        fox = kind.endsWith("fox");
    }

    private void place(PoseStack pose) {
        // Entity model coordinates run down and toward the back; item coordinates run up and forward.
        pose.translate(.5F, fox ? .44F : -.06F, fox ? .53F : .40F);
        pose.scale(1, -1, -1);
    }

    @Override public Void extractArgument(ItemStack stack) { return null; }

    @Override public void submit(Void unused, PoseStack pose, SubmitNodeCollector collector, int light, int overlay,
                                 boolean foil, int outline) {
        pose.pushPose();
        place(pose);
        collector.submitModelPart(head, pose, renderType, light, overlay, null, -1, outline);
        pose.popPose();
    }

    @Override public void getExtents(Consumer<Vector3fc> output) {
        var pose = new PoseStack();
        place(pose);
        head.getExtentsForGui(pose, output);
    }

    public record Unbaked(String kind) implements SpecialModelRenderer.Unbaked<Void> {
        public static final MapCodec<Unbaked> CODEC = Codec.STRING.fieldOf("kind").xmap(Unbaked::new, Unbaked::kind);
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public FurHatItemRenderer bake(SpecialModelRenderer.BakingContext context) { return new FurHatItemRenderer(kind); }
    }
}
