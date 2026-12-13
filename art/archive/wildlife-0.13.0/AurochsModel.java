package dev.primitivesurvival.client;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Native-sized bovine rig, uniformly doubled by the renderer. Integer UVs, hand-painted atlas. */
public final class AurochsModel {
    public static LayerDefinition layer(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        var body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(-5,-5,-10,10,10,20),PartPose.offset(0,9,1));
        body.addOrReplaceChild("withers",CubeListBuilder.create().texOffs(64,0).addBox(-4.5F,-3,-5,9,5,10),PartPose.offset(0,-4,-5));
        body.addOrReplaceChild("neck",CubeListBuilder.create().texOffs(64,18).addBox(-4.5F,-4.5F,-7,9,9,7),PartPose.offset(0,0,-8));
        var head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,34).addBox(-4,-4,-8,8,9,9),PartPose.offset(0,7,-12));
        head.addOrReplaceChild("muzzle",CubeListBuilder.create().texOffs(38,34).addBox(-4.5F,1,-10,9,4,4),PartPose.ZERO);
        head.addOrReplaceChild("brow",CubeListBuilder.create().texOffs(68,56).addBox(-4,-2.5F,-8.3F,8,2,2),PartPose.ZERO);
        head.addOrReplaceChild("dewlap",CubeListBuilder.create().texOffs(68,38).addBox(-2,4,-2,4,6,6),PartPose.ZERO);
        head.addOrReplaceChild("left_ear",CubeListBuilder.create().texOffs(92,38).addBox(0,-1,-1,5,2,3),PartPose.offsetAndRotation(3,-2,-1,0,.15F,-.2F));
        head.addOrReplaceChild("right_ear",CubeListBuilder.create().texOffs(92,38).mirror().addBox(-5,-1,-1,5,2,3),PartPose.offsetAndRotation(-3,-2,-1,0,-.15F,.2F));
        for(int side:new int[]{-1,1}){
            // Outward base, forward sweep, then upturned dark tip: no flat antler silhouette.
            var horn=head.addOrReplaceChild("horn_"+side,CubeListBuilder.create().texOffs(0,76).addBox(-1.5F,-1.5F,-4.5F,3,3,6),PartPose.offsetAndRotation(side*4,-4,-1,.25F,-side*.95F,side*.5F));
            var sweep=horn.addOrReplaceChild("sweep",CubeListBuilder.create().texOffs(20,76).addBox(-1,-1,-6,2,2,6),PartPose.offsetAndRotation(0,0,-4,-.35F,side*.7F,0));
            sweep.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(38,76).addBox(-.5F,-.5F,-4,1,1,4),PartPose.offsetAndRotation(0,0,-5,-.9F,side*.3F,0));
        }
        for(int i=0;i<4;i++)root.addOrReplaceChild(new String[]{"right_hind_leg","left_hind_leg","right_front_leg","left_front_leg"}[i],CubeListBuilder.create().texOffs(i<2?0:20,56).addBox(-1.5F,0,-1.5F,3,10,3),PartPose.offset(i%2==0?-3.5F:3.5F,14,i<2?8:-6));
        var tail=body.addOrReplaceChild("tail",CubeListBuilder.create().texOffs(48,56).addBox(-.5F,0,-.5F,1,12,1),PartPose.offsetAndRotation(0,-3,10,.15F,0,.06F));
        tail.addOrReplaceChild("tuft",CubeListBuilder.create().texOffs(56,56).addBox(-1,0,-1,2,4,2),PartPose.offset(0,10,0));
        return LayerDefinition.create(mesh,128,96);
    }
}
