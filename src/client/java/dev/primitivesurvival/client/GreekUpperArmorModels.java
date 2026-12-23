package dev.primitivesurvival.client;

import com.google.gson.*;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** User-authored fitted shells, retaining native bone animation, UVs and equipment rendering. */
public final class GreekUpperArmorModels {
    private static final Set<String> ASSETS=Set.of("bronze","brass","greek_iron","greek_gold","meteoric_iron","meteoric_iron_etched");
    public static boolean applies(ItemStack item,EquipmentSlot slot){
        if(slot!=EquipmentSlot.HEAD&&slot!=EquipmentSlot.CHEST)return false;
        var equipped=item.get(DataComponents.EQUIPPABLE);
        if(equipped==null||equipped.slot()!=slot||equipped.assetId().isEmpty())return false;
        var id=equipped.assetId().orElseThrow().identifier();
        return id.equals(Identifier.withDefaultNamespace("netherite"))
            || id.getNamespace().equals("primitive_survival")&&ASSETS.contains(id.getPath());
    }
    public static HumanoidModel<HumanoidRenderState> create(EquipmentSlot slot){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        for(String bone:new String[]{"head","body","right_arm","left_arm","right_leg","left_leg"}){
            var part=root.addOrReplaceChild(bone,CubeListBuilder.create(),PartPose.ZERO);
            if(bone.equals("head"))part.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
        }
        if (slot==EquipmentSlot.LEGS) {
            // Fit each shin to its own leg pivot. Leave the thigh and foot uncovered.
            for (int side : new int[]{-1,1}) {
                // Raise the entire piece by one texel without moving the animated hip pivot.
                var leg=root.addOrReplaceChild(side<0?"right_leg":"left_leg", CubeListBuilder.create(),
                    PartPose.offset(side*1.9f,12,0));
                var shell = CubeListBuilder.create()
                    // A front plate and two flanges, with no metal across the back of the calf.
                    .texOffs(0,0).addBox(-2, 5, -2.66f, 4, 6, 1, new CubeDeformation(.31f,.02f,-.32f))
                    .texOffs(0,18).addBox(-2.66f, 5, -1.82f, 1, 6, 4, new CubeDeformation(-.35f,.02f,.16f))
                    .texOffs(0,18).addBox(1.66f, 5, -1.82f, 1, 6, 4, new CubeDeformation(-.35f,.02f,.16f))
                    .texOffs(0,10).addBox(-2, 4, -3, 4, 3, 1, new CubeDeformation(.16f,.06f,-.04f))
                    .texOffs(10,10).addBox(-1, 3, -3, 2, 1, 1)
                    .texOffs(10,12).addBox(-1, 7, -3, 2, 4, 1, new CubeDeformation(-.1f,0,-.17f));
                // Keep the inner fasteners on their own leg, even in the resting pose.
                // The return folds sit at different depths where the two flanges meet.
                for (int height : new int[]{6,10}) {
                    for (float x : new float[]{side*2.06f, -side*1.54f}) {
                        shell.texOffs(10,26).addBox(x-.5f, height-.5f, 1.86f, 1, 1, 1,
                            new CubeDeformation(-.19f,.02f,-.08f));
                    }
                    shell.texOffs(10,26).addBox(-side*1.93f-.5f, height-.5f, 1.67f+side*.08f, 1, 1, 1,
                        new CubeDeformation(-.21f,-.14f,-.43f));
                }
                var greave=leg.addOrReplaceChild("greave",shell,PartPose.offset(0,-1,0));
                // Both ends terminate inside the fasteners. The two straps occupy separate depth ranges.
                float halfSpan=1.8f, halfRise=2;
                float angle=(float)Math.atan2(halfSpan,halfRise);
                float halfLength=(float)Math.hypot(halfSpan,halfRise);
                for (int slope : new int[]{-1,1}) {
                    var tie=CubeListBuilder.create().texOffs(10,18)
                        .addBox(-.5f,-3,-.5f,1,6,1,new CubeDeformation(-.18f,halfLength-3,-.43f));
                    greave.addOrReplaceChild(slope<0?"inner_tie":"outer_tie",tie,
                        PartPose.offsetAndRotation(side*.26f,8,2.48f+slope*.1f,0,0,slope*angle));
                }
            }
            return new HumanoidModel<>(LayerDefinition.create(mesh,16,32).bakeRoot());
        }
        if(slot==EquipmentSlot.FEET) {
            // The native equipment index stays FEET, while the band follows the left wrist.
            // Reuse the bright first UV row for both rims. Omit both faces at the shared seam.
            var band = CubeListBuilder.create().texOffs(0,0)
                .addBox(-2,-1.5f,-2,4,2,4,
                    Set.of(Direction.UP,Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST))
                .texOffs(0,0).addBox(-2,.5f,-2,4,1,4,
                    Set.of(Direction.DOWN,Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST));
            var arm=root.addOrReplaceChild("left_arm",CubeListBuilder.create(),PartPose.offset(5,2,0));
            arm.addOrReplaceChild("bracelet",band,PartPose.ZERO.scaled(1.16f,1,1.16f).translated(1,7,0));
            return new HumanoidModel<>(LayerDefinition.create(mesh,16,8).bakeRoot());
        }
        String bone=slot==EquipmentSlot.HEAD?"head":"body";
        try(var reader=Minecraft.getInstance().getResourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:armor_models/greek_upper.json")).openAsReader()){
            var data=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("parts").getAsJsonObject(bone);
            var from=vector(data,"base_from");var size=vector(data,"base_size");var low=vector(data,"target_from");var high=vector(data,"target_to");
            float[] scale=new float[3],offset=new float[3];
            for(int i=0;i<3;i++){scale[i]=(high[i]-low[i])/size[i];offset[i]=low[i]-from[i]*scale[i];}
            var uv=data.getAsJsonArray("uv");
            var cube=CubeListBuilder.create().texOffs(uv.get(0).getAsInt(),uv.get(1).getAsInt()).addBox(from[0],from[1],from[2],size[0],size[1],size[2]);
            // Scale a child shell, not the animated bone: the wearer's head/body pivot stays native.
            root.getChild(bone).addOrReplaceChild("user_shell",cube,new PartPose(offset[0],offset[1],offset[2],0,0,0,scale[0],scale[1],scale[2]));
        }catch(Exception e){throw new IllegalStateException("Cannot load user armor shape",e);}
        return new HumanoidModel<>(LayerDefinition.create(mesh,64,32).bakeRoot());
    }
    private static float[] vector(JsonObject data,String key){var a=data.getAsJsonArray(key);return new float[]{a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()};}
    private GreekUpperArmorModels(){}
}
