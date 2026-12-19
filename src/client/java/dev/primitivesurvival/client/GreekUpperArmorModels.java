package dev.primitivesurvival.client;

import com.google.gson.*;
import java.util.Set;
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
        return id.getNamespace().equals("primitive_survival")&&ASSETS.contains(id.getPath());
    }
    public static HumanoidModel<HumanoidRenderState> create(EquipmentSlot slot){
        return create(slot, false);
    }
    static HumanoidModel<HumanoidRenderState> create(EquipmentSlot slot, boolean setting){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        for(String bone:new String[]{"head","body","right_arm","left_arm","right_leg","left_leg"}){
            var part=root.addOrReplaceChild(bone,CubeListBuilder.create(),PartPose.ZERO);
            if(bone.equals("head"))part.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
        }
        if (slot==EquipmentSlot.LEGS) {
            // Fit each shin to its own leg pivot. Leave the thigh and foot uncovered.
            for (int side : new int[]{-1,1}) {
                var shell = CubeListBuilder.create()
                    .texOffs(0,0).addBox(-2, 5, -2, 4, 6, 4, new CubeDeformation(.31f,.02f,.34f))
                    .texOffs(0,10).addBox(-2, 4, -3, 4, 3, 1, new CubeDeformation(.16f,.06f,-.04f))
                    .texOffs(10,10).addBox(-1, 3, -3, 2, 1, 1)
                    .texOffs(10,12).addBox(-1, 7, -3, 2, 4, 1, new CubeDeformation(-.1f,0,-.17f));
                root.addOrReplaceChild(side<0?"right_leg":"left_leg", shell, PartPose.offset(side*1.9f,12,0));
            }
            return new HumanoidModel<>(LayerDefinition.create(mesh,16,32).bakeRoot());
        }
        if(slot==EquipmentSlot.FEET) {
            // The native equipment index stays FEET, while the band follows the left wrist.
            var band=CubeListBuilder.create().texOffs(0,0).addBox(-1,6,-2,4,2,4,new CubeDeformation(setting?.35f:.32f,.02f,setting?.35f:.32f));
            root.addOrReplaceChild("left_arm", band, PartPose.offset(5,2,0));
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
