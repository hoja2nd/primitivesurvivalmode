package dev.primitivesurvival.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Species-specific block anatomy. All UVs refer to directly painted, native-resolution faces. */
public final class WildlifeModels {
    private static CubeListBuilder box(int u,int v,float x,float y,float z,int w,int h,int d){return CubeListBuilder.create().texOffs(u,v).addBox(x,y,z,w,h,d);}
    // Recess ONLY axes that shared a plane with another cuboid. 0.01px leaves the silhouette unchanged.
    static CubeListBuilder recessed(int u,int v,float x,float y,float z,int w,int h,int d,float ix,float iy,float iz){
        return CubeListBuilder.create().texOffs(u,v).addBox(x,y,z,w,h,d,new CubeDeformation(-ix,-iy,-iz));
    }
    private static final String[] LEGS={"right_hind_leg","left_hind_leg","right_front_leg","left_front_leg"};
    public static LayerDefinition layer(String species){return switch(species){case "deer"->deer();case "boar"->boar();case "bear"->bear();case "mouflon"->mouflon();case "tiger"->tiger();default->throw new IllegalArgumentException(species);};}

    private static LayerDefinition tiger() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("body", box(0, 0, -5, -3.8F, -9, 10, 9, 15),
            PartPose.offset(0, 10, 0));
        body.addOrReplaceChild("shoulders", box(52, 0, -5.5F, -4.9F, -5.5F, 11, 9, 8),
            PartPose.offsetAndRotation(0, .3F, -6.6F, -.09F, 0, 0));
        body.addOrReplaceChild("waist", box(0, 26, -4, -3.7F, -5.2F, 8, 7, 12),
            PartPose.offset(0, .35F, 3.5F));
        // Pitch leaves the rump's side planes coplanar with the ribs where the boxes meet.
        body.addOrReplaceChild("rump", recessed(91, 0, -5, -3.8F, -3.5F, 10, 8, 7, .05F, 0, 0),
            PartPose.offsetAndRotation(0, .15F, 9, .10F, 0, 0));
        // The wider head encloses this part at the joint. Keep their side faces on different planes.
        body.addOrReplaceChild("neck", recessed(42, 26, -3.5F, -3.5F, -4.9F, 7, 7, 7, .05F, 0, 0),
            PartPose.offsetAndRotation(0, .4F, -10.8F, -.14F, 0, 0));
        var head = root.addOrReplaceChild("head", box(72, 25, -3.5F, -3.3F, -3.8F, 7, 6, 7),
            PartPose.offset(0, 9.8F, -15));
        head.addOrReplaceChild("muzzle", box(102, 26, -2.5F, -.45F, -6.3F, 5, 3, 3), PartPose.ZERO);
        head.addOrReplaceChild("chin", box(103, 34, -1.5F, 2.1F, -5.6F, 3, 1, 3), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            head.addOrReplaceChild("ear_" + side, box(120, 25, -1, -1.65F, -.5F, 2, 2, 1),
                PartPose.offsetAndRotation(side * 2.8F, -2.95F, .8F, -.12F, side * .15F, side * .25F));
        }
        for (int i = 0; i < LEGS.length; i++) {
            boolean hind = i < 2;
            float side = i % 2 == 0 ? -1 : 1;
            var thigh = hind ? box(35, 47, -2.5F, -2, -3.2F, 5, 7, 6)
                : box(0, 47, -2, -1.2F, -2.5F, 4, 7, 5);
            var leg = root.addOrReplaceChild(LEGS[i], thigh,
                PartPose.offset(side * 3.45F, 12, hind ? 8.7F : -8.4F));
            leg.addOrReplaceChild("shank", box(hind ? 59 : 20, 47, -1.5F, -.3F, -1.5F, 3, hind ? 7 : 6, 3),
                PartPose.offsetAndRotation(0, hind ? 4.3F : 5.6F, hind ? -.2F : -.25F,
                    hind ? .36F : .08F, 0, 0));
            leg.addOrReplaceChild("paw", box(73, 47, -2, 10, -2.75F, 4, 2, 5),
                PartPose.offset(0, 0, hind ? 1.5F : -.45F));
        }
        var tail = body.addOrReplaceChild("tail", box(0, 64, -1.5F, -1.5F, -1, 3, 3, 8),
            PartPose.offsetAndRotation(0, -1.15F, 12, -.39F, .10F, 0));
        var middle = tail.addOrReplaceChild("middle", box(24, 64, -1, -1, -.65F, 2, 2, 8),
            PartPose.offsetAndRotation(0, 0, 6.45F, .47F, .13F, 0));
        middle.addOrReplaceChild("tip", box(47, 65, -1, -1, -.65F, 2, 2, 6),
            PartPose.offsetAndRotation(0, .12F, 7, .38F, -.22F, 0));
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static LayerDefinition deer(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        var body=root.addOrReplaceChild("body",box(0,0,-4,-4,-8,8,8,17),PartPose.offset(0,10,1));
        body.addOrReplaceChild("neck",recessed(64,0,-2.5F,-8,-3,5,9,5,.01F,0,0),PartPose.offsetAndRotation(0,-1,-7,-.28F,0,0));
        body.addOrReplaceChild("chest",recessed(64,24,-2.5F,-3,-2,5,7,4,0,.01F,.01F),PartPose.offset(0,0,-6));
        var head=root.addOrReplaceChild("head",box(0,32,-2.5F,-3,-5,5,6,8),PartPose.offset(0,4,-10));
        head.addOrReplaceChild("muzzle",recessed(32,32,-2,0,-9,4,3,5,0,.01F,0),PartPose.ZERO);
        head.addOrReplaceChild("left_ear",box(56,32,-1,-6,-.5F,2,6,1),PartPose.offsetAndRotation(2,-2,0,0,0,.65F));
        head.addOrReplaceChild("right_ear",box(56,32,-1,-6,-.5F,2,6,1),PartPose.offsetAndRotation(-2,-2,0,0,0,-.65F));
        var antlers=head.addOrReplaceChild("antlers",CubeListBuilder.create(),PartPose.ZERO);
        for(int side:new int[]{-1,1}){
            var beam=antlers.addOrReplaceChild("beam_"+side,box(0,76,-1,-5,-1,2,5,2),PartPose.offsetAndRotation(side*2,-3,1,-.28F,0,side*.35F));
            var crown=beam.addOrReplaceChild("crown",box(12,76,-.5F,-6,-.5F,1,6,1),PartPose.offsetAndRotation(0,-4,0,-.3F,0,side*.3F));
            crown.addOrReplaceChild("outer_tine",box(20,76,-.5F,-4,-.5F,1,4,1),PartPose.offsetAndRotation(0,-3,0,.35F,0,side*.65F));
            beam.addOrReplaceChild("brow_tine",box(20,76,-.5F,-4,-.5F,1,4,1),PartPose.offsetAndRotation(0,-2,-.5F,.9F,0,side*.15F));
            crown.addOrReplaceChild("rear_tine",box(20,76,-.5F,-4,-.5F,1,4,1),PartPose.offsetAndRotation(0,-4,0,-.65F,0,-side*.25F));
        }
        for(int i=0;i<4;i++){
            var leg=root.addOrReplaceChild(LEGS[i],recessed(0,52,-1.5F,0,-1.5F,3,11,3,i<2?0:.01F,0,0),PartPose.offset(i%2==0?-2.7F:2.7F,13,i<2?6:-5));
            leg.addOrReplaceChild("muscle",box(18,52,-2,-1,-2.5F,4,5,5),PartPose.ZERO);
        }
        body.addOrReplaceChild("tail",box(40,52,-1.5F,-1.5F,0,3,3,5),PartPose.offsetAndRotation(0,-1,9,.6F,0,0));
        return LayerDefinition.create(mesh,128,96);
    }

    private static LayerDefinition boar(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        var body=root.addOrReplaceChild("body",box(0,0,-5.5F,-5,-8,11,10,17),PartPose.offset(0,13,1));
        body.addOrReplaceChild("withers",recessed(64,0,-4.5F,-2,-5,9,4,10,0,0,.01F),PartPose.offset(0,-5,-3));
        body.addOrReplaceChild("neck",recessed(64,18,-4.5F,-4,-5,9,8,6,.01F,0,0),PartPose.offsetAndRotation(0,-1,-7,.1F,0,0));
        body.addOrReplaceChild("bristle_ridge",recessed(80,36,-1,-2,-8,2,2,17,0,.01F,.02F),PartPose.offset(0,-5,0));
        var head=root.addOrReplaceChild("head",box(0,34,-3.5F,-3.5F,-6,7,7,8),PartPose.offset(0,13,-9));
        head.addOrReplaceChild("snout",box(36,34,-3,-1,-10,6,4,6),PartPose.ZERO);
        for(int side:new int[]{-1,1}){
            head.addOrReplaceChild("ear_"+side,box(64,38,-1.5F,-4,-.5F,3,4,1),PartPose.offsetAndRotation(side*2.5F,-3,-1,-.3F,0,side*.4F));
            var tusk=head.addOrReplaceChild("tusk_"+side,box(20,58,-1,-3,-1,2,3,2),PartPose.offsetAndRotation(side*3.2F,2,-6,.1F,0,side*.5F));
            tusk.addOrReplaceChild("point",box(32,58,-.5F,-3,-.5F,1,3,1),PartPose.offsetAndRotation(0,-2.5F,0,-.3F,0,-side*.65F));
        }
        for(int i=0;i<4;i++)root.addOrReplaceChild(LEGS[i],recessed(0,58,-1.5F,0,-2,3,6,4,i<2?0:.01F,0,0),PartPose.offset(i%2==0?-3.5F:3.5F,18,i<2?6:-5));
        var tail=body.addOrReplaceChild("tail",box(42,58,-.5F,0,-.5F,1,4,1),PartPose.offsetAndRotation(0,-3,9,-.35F,0,.1F));
        tail.addOrReplaceChild("tuft",recessed(50,58,-.5F,0,-.5F,1,3,1,.01F,0,0),PartPose.offsetAndRotation(0,3,0,-.4F,0,0));
        return LayerDefinition.create(mesh,128,96);
    }

    private static LayerDefinition bear(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        // Same horizontal anatomy, paw spacing, leg length and 1.2 model scale as native PolarBearModel.
        var body=root.addOrReplaceChild("body",box(0,0,-7,-5.5F,-7,14,11,14),PartPose.offset(0,10.5F,6));
        body.addOrReplaceChild("shoulders",box(64,0,-6,-5,-6,12,10,12),PartPose.offset(0,-2,-13));
        body.addOrReplaceChild("muscular_hump",box(64,25,-5,-3,-4.5F,10,6,9),PartPose.offsetAndRotation(0,-6,-13,.12F,0,0));
        body.addOrReplaceChild("neck",recessed(64,44,-5,-4.5F,-4,10,9,8,.01F,.01F,0),PartPose.offset(0,1,-17));
        var head=root.addOrReplaceChild("head",box(0,32,-3.5F,-3,-3,7,7,7),PartPose.offset(0,10,-16));
        head.addOrReplaceChild("muzzle",box(32,32,-2.5F,1,-6,5,3,3),PartPose.ZERO);
        head.addOrReplaceChild("right_ear",box(52,32,-1,-1,-.5F,2,2,1),PartPose.offset(-3.5F,-3,0));
        head.addOrReplaceChild("left_ear",box(52,32,-1,-1,-.5F,2,2,1),PartPose.offset(3.5F,-3,0));
        for(int i=0;i<4;i++){
            boolean hind=i<2;var leg=root.addOrReplaceChild(LEGS[i],box(hind?0:28,52,-2,0,-2,4,10,hind?8:6),PartPose.offset(i%2==0?(hind?-4.5F:-3.5F):(hind?4.5F:3.5F),14,hind?6:-8));
            leg.addOrReplaceChild("paw",recessed(64,68,-2.5F,7,-3,5,3,6,.01F,.01F,0),PartPose.ZERO);
            for(int claw=0;claw<4;claw++)leg.addOrReplaceChild("claw_"+claw,box(92,68,-.5F,-.5F,-1,1,1,2),PartPose.offset(-1.8F+claw*1.2F,9.5F,-3.5F));
        }
        body.addOrReplaceChild("tail",box(104,44,-1,-1,0,2,2,3),PartPose.offset(0,1,7));
        return LayerDefinition.create(mesh,128,96).apply(MeshTransformer.scaling(1.2F));
    }

    private static LayerDefinition mouflon(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        var body=root.addOrReplaceChild("body",box(0,0,-4,-4.5F,-7,8,9,14),PartPose.offset(0,10.5F,1));
        body.addOrReplaceChild("neck",recessed(52,0,-2.5F,-6,-3,5,7,6,.01F,0,0),PartPose.offsetAndRotation(0,0,-5,-.15F,0,0));
        var head=root.addOrReplaceChild("head",box(0,28,-2.5F,-3,-5,5,6,7),PartPose.offset(0,6,-8));
        head.addOrReplaceChild("muzzle",recessed(28,28,-2,0,-7,4,3,3,0,.01F,0),PartPose.ZERO);
        head.addOrReplaceChild("beard",box(50,48,-1.5F,2,-2,3,3,3),PartPose.ZERO);
        for(int side:new int[]{-1,1})head.addOrReplaceChild("ear_"+side,box(48,28,-1.5F,-1,-.5F,3,2,1),PartPose.offsetAndRotation(side*3,-1,0,0,0,side*.2F));
        var horns=head.addOrReplaceChild("horns",CubeListBuilder.create(),PartPose.ZERO);
        for(int side:new int[]{-1,1}){
            // A heavy recurved ram horn wraps behind the ear, down the cheek and back toward the face.
            var horn=horns.addOrReplaceChild("base_"+side,box(0,68,-1.5F,-4,-1.5F,3,4,3),PartPose.offsetAndRotation(side*3,-2,0,-.55F,0,side*.2F));
            horn.addOrReplaceChild("upper_arc",recessed(0,68,-1.5F,-2,-1.5F,3,4,3,.01F,0,0),PartPose.offsetAndRotation(0,-3,1.8F,1.15F,0,0));
            horns.addOrReplaceChild("rear_arc_"+side,box(16,68,-1,0,-1,2,4,2),PartPose.offsetAndRotation(side*4,-5,4,.1F,0,0));
            horns.addOrReplaceChild("lower_arc_"+side,recessed(16,68,-1,-2,-1,2,4,2,.01F,0,0),PartPose.offsetAndRotation(side*4,-.5F,3,1.25F,0,0));
            horns.addOrReplaceChild("tip_"+side,box(28,68,-.5F,-3,-.5F,1,3,1),PartPose.offsetAndRotation(side*4,0,.3F,-.3F,0,-side*.2F));
        }
        for(int i=0;i<4;i++){
            var leg=root.addOrReplaceChild(LEGS[i],recessed(0,48,-1,0,-1,2,9,2,i<2?0:.01F,0,0),PartPose.offset(i%2==0?-2.8F:2.8F,15,i<2?6:-4));
            leg.addOrReplaceChild("thigh",recessed(12,48,-2,-1,-2,4,4,4,0,0,.01F),PartPose.ZERO);
        }
        body.addOrReplaceChild("tail",box(32,48,-1.5F,-1.5F,0,3,3,4),PartPose.offsetAndRotation(0,-1,7,.8F,0,0));
        return LayerDefinition.create(mesh,128,96);
    }
}
