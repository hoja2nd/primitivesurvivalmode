package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.core.Direction;
import java.util.Set;
import dev.primitivesurvival.equipment.BraceletGems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.util.ARGB;

/** Fill one face at a time in wearer-relative order. Each stone uses one quad on the moving wrist. */
public final class BraceletGemLayer {
    private static final Identifier INLAY =
        Identifier.parse("primitive_survival:textures/entity/equipment/humanoid/bracelet_inlay.png");
    private static final HumanoidModel<HumanoidRenderState> MODEL =
        GreekUpperArmorModels.create(EquipmentSlot.FEET);
    // Model north is forward, positive X is the wearer's left.
    private static final int[] YAW = {0,180,-90,90};
    private static final ModelPart[] STONES = stones();

    private static ModelPart[] stones() {
        var mesh=new MeshDefinition();
        for(int column=0;column<4;column++){
            // Sample the existing four shades independently of the physical row.
            var pixel=CubeListBuilder.create().texOffs(4+column,4+column%2)
                .addBox(-.5f,-.5f,0,1,1,0,Set.of(Direction.NORTH));
            mesh.getRoot().addOrReplaceChild("pixel"+column,pixel,PartPose.ZERO);
        }
        var root=LayerDefinition.create(mesh,16,8).bakeRoot();
        return new ModelPart[]{root.getChild("pixel0"),root.getChild("pixel1"),
            root.getChild("pixel2"),root.getChild("pixel3")};
    }

    // Keep the common inlay shading, with a white highlight and cooler shadows.
    private static final int[] DIAMOND_TINTS = {0xffffffff, 0xffe5f5ff, 0xffeff9ff, 0xfff7fcff};

    private static int tint(String id, int column) {
        return switch (id) {
            case "primitive_survival:rough_ruby" -> 0xffff365a;
            case "primitive_survival:rough_sapphire" -> 0xff4072ff;
            case "primitive_survival:rough_garnet" -> 0xff7e0e2a;
            case "primitive_survival:rough_opal" -> 0xffa5ffef;
            case "minecraft:diamond" -> DIAMOND_TINTS[column];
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
        if(gems.isEmpty())return;
        MODEL.setupAnim(state);
        pose.pushPose();
        MODEL.root().translateAndRotate(pose);
        MODEL.leftArm.translateAndRotate(pose);
        MODEL.leftArm.getChild("bracelet").translateAndRotate(pose);
        // Render only the occupied quads with the same moving foil as etched armor.
        var layer=MeteoricArmorGlint.fused(INLAY);
        for(int i=0;i<gems.size();i++){
            String stone=gems.get(i);
            int face=i/4, column=i%4;
            int color=tint(stone,column);
            if(color==0)continue;
            int shade=column;
            if(stone.equals("minecraft:quartz")){
                // Quartz keeps its warm tint but narrows the shadow range from 255/152/204/234 to 255/204/219/234.
                if(column==1)shade=2;
                if(column==2){
                    shade=0;
                    color=ARGB.scaleRGB(color,219f/255f);
                }
            }
            pose.pushPose();
            pose.rotateDegrees(Axis.YP,YAW[face]);
            // Four adjacent pixels in the center row, just above the metal surface.
            pose.translate((column-1.5f)/16f,0,-2.035f/16f);
            collector.submitModelPart(STONES[shade],pose,layer,light,OverlayTexture.NO_OVERLAY,
                null,color,state.outlineColor);
            pose.popPose();
        }
        pose.popPose();
    }

    private BraceletGemLayer() {}
}
