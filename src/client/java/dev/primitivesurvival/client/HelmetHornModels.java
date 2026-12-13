package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.equipment.HelmetHorns;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import java.util.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

/** Reuse frozen animal UVs; broad root faces sit just inside each actual helmet shell. */
public final class HelmetHornModels {
    private static final Map<HumanoidModel<?>,Map<String,HornModel>> MODELS=new WeakHashMap<>();
    private static ModelPart empty(){return new ModelPart(List.of(),Map.of());}
    private static void bounds(ModelPart part,org.joml.Matrix4f matrix,float[] box){
        for(var cube:((ArmPartAccessor)(Object)part).primitive$cubes())for(var face:cube.polygons)for(var v:face.vertices()){
            var p=matrix.transformPosition(new org.joml.Vector3f(v.x(),v.y(),v.z()));
            box[0]=Math.min(box[0],p.x);box[1]=Math.min(box[1],p.y);box[2]=Math.min(box[2],p.z);
            box[3]=Math.max(box[3],p.x);box[4]=Math.max(box[4],p.y);box[5]=Math.max(box[5],p.z);
        }
        for(var child:((ArmPartAccessor)(Object)part).primitive$children().entrySet()){
            if(child.getKey().equals("hat"))continue; // Native skin-hat UVs are not the primary armor shell.
            var p=child.getValue().getInitialPose();var transform=new org.joml.Matrix4f(matrix).translate(p.x(),p.y(),p.z()).rotateZYX(p.zRot(),p.yRot(),p.xRot()).scale(p.xScale(),p.yScale(),p.zScale());bounds(child.getValue(),transform,box);
        }
    }
    static float[] shellBounds(HumanoidModel<?> armor){
        var box=new float[]{Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY};bounds(armor.head,new org.joml.Matrix4f(),box);
        if(!Float.isFinite(box[0]))box=new float[]{-4.5F,-8.5F,-4.5F,4.5F,.5F,4.5F};
        return box;
    }
    private static HornModel create(String kind,HumanoidModel<?> armor){
        boolean aurochs=kind.equals("aurochs");
        var box=shellBounds(armor);
        var source = switch (kind) {
            case "aurochs" -> AurochsModel.layer().bakeRoot().getChild("head");
            case "mouflon" -> null;
            default -> WildlifeModels.layer("deer").bakeRoot().getChild("head").getChild("antlers");
        };
        var children=new HashMap<String,ModelPart>();children.put("hat",empty());
        for(int side:new int[]{-1,1}){
            float edge = side < 0 ? -box[0] : box[3];
            if (kind.equals("mouflon")) {
                var horn = MouflonHornMesh.helmet(side);
                horn.setInitialPose(PartPose.offsetAndRotation(side * (edge - .06F), box[1] + 2.77F,
                    (box[2] + box[5]) / 2.0F - 1.88F, -(float)Math.toRadians(45), 0, 0).withScale(.88F));
                horn.resetPose();
                children.put("horn_"+side, horn);
                continue;
            }
            var horn=source.getChild((aurochs?"horn_":"beam_")+side);
            float scale=aurochs?.8F:.85F;
            horn.xRot=horn.zRot=0;horn.yRot=aurochs?-side*(float)Math.PI/2:0;
            horn.z=(box[2]+box[5])/2;
            if(aurochs){
                // The z=+1.5 cut face is parallel to the helmet side, not the animal's mounting angle.
                horn.x=side*(edge+1.5F*scale-.04F);horn.y=box[1]+2.3F;
            }else{
                // Keep the whole y=0 base on top, inset from both the side and the front edge.
                horn.x=side*(edge-scale-.12F);horn.y=box[1]+.04F;horn.z=box[2]+scale+.12F;
            }
            horn.setInitialPose(horn.storePose().withScale(scale));horn.resetPose();children.put("horn_"+side,horn);
        }
        var head=new ModelPart(List.of(),children);
        head.setInitialPose(armor.head.getInitialPose());head.resetPose();
        var root=new ModelPart(List.of(),Map.of("head",head,"body",empty(),"right_arm",empty(),"left_arm",empty(),"right_leg",empty(),"left_leg",empty()));root.setInitialPose(armor.root().getInitialPose());root.resetPose();return new HornModel(root,armor instanceof ArmorStandArmorModel);
    }
    private static final class HornModel extends HumanoidModel<HumanoidRenderState> {
        private final boolean standPose;
        HornModel(ModelPart root,boolean standPose){super(root);this.standPose=standPose;}
        @Override public void setupAnim(HumanoidRenderState state){super.setupAnim(state);if(standPose&&state instanceof ArmorStandRenderState stand){head.xRot=stand.headPose.x()*(float)(Math.PI/180);head.yRot=stand.headPose.y()*(float)(Math.PI/180);head.zRot=stand.headPose.z()*(float)(Math.PI/180);}}
    }
    public static void submit(PoseStack pose,SubmitNodeCollector collector,int light,HumanoidRenderState state,HumanoidModel<?> armor){
        var kind=HelmetHorns.kind(state.headEquipment);if(kind.isEmpty()||!HumanoidArmorLayer.shouldRender(state.headEquipment,EquipmentSlot.HEAD))return;
        var model=MODELS.computeIfAbsent(armor,key->new HashMap<>()).computeIfAbsent(kind+state.isBaby,key->create(kind,armor));
        var texture = Identifier.parse("primitive_survival:textures/entity/"
            + (kind.equals("mouflon") ? "helmet_horns/mouflon" : kind) + ".png");
        // Submit a full animated model: head animation is evaluated by the native render queue,
        // rather than reading a shared parent model's stale pose during submission.
        collector.submitModel(model,state,pose,RenderTypes.entityCutout(texture),light,OverlayTexture.NO_OVERLAY,state.outlineColor);
    }
    private HelmetHornModels(){}
}
