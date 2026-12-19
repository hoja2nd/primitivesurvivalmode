package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.equipment.BraceletGems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

/** One cutout per occupied face. The native left arm animates the band and the inlay together. */
public final class BraceletGemLayer {
    private static final Identifier[] MASKS = java.util.stream.Stream.of("front","back","left","right")
        .map(face->Identifier.parse("primitive_survival:textures/entity/equipment/humanoid/bracelet_"+face+".png"))
        .toArray(Identifier[]::new);
    private static final HumanoidModel<HumanoidRenderState> MODEL =
        GreekUpperArmorModels.create(EquipmentSlot.FEET,true);

    private static int tint(String id) {
        return switch (id) {
            case "primitive_survival:rough_ruby" -> 0xffff365a;
            case "primitive_survival:rough_sapphire" -> 0xff4072ff;
            case "primitive_survival:rough_garnet" -> 0xffad183d;
            case "primitive_survival:rough_opal" -> 0xffa5ffef;
            case "minecraft:diamond" -> 0xff4dedff;
            case "minecraft:emerald" -> 0xff35ee74;
            case "minecraft:lapis_lazuli" -> 0xff304bb5;
            case "minecraft:amethyst_shard" -> 0xffca8bff;
            case "minecraft:quartz" -> 0xfffff8eb;
            default -> 0;
        };
    }

    public static void submit(PoseStack pose, SubmitNodeCollector collector, int light, HumanoidRenderState state) {
        if (state.isBaby) return;
        var gems = BraceletGems.stones(state.feetEquipment);
        for (int face=0; face<gems.size(); face++) {
            int color = tint(gems.get(face));
            if (color!=0) collector.submitModel(MODEL,state,pose,RenderTypes.entityCutout(MASKS[face]),
                light,OverlayTexture.NO_OVERLAY,color,null,state.outlineColor);
        }
    }

    private BraceletGemLayer() {}
}
