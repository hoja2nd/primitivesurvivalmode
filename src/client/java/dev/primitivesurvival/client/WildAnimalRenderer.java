package dev.primitivesurvival.client;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
public final class WildAnimalRenderer extends MobRenderer<WildAnimal,WildAnimalRenderer.State,WildAnimalRenderer.Model> {
    private final Identifier texture;
    private final String species;
    private static final Identifier WHITE_TIGER = Identifier.parse("primitive_survival:textures/entity/white_tiger.png");
    public static final class State extends LivingEntityRenderState { public boolean warning; public boolean whiteTiger; }
    public WildAnimalRenderer(EntityRendererProvider.Context context,String species){super(context,new Model(Model.layer(species).bakeRoot(),species),Wildlife.dimensions(species).width()*.45F);this.species=species;texture=Identifier.parse("primitive_survival:textures/entity/"+(species.equals("mouflon")?"mouflon_recurved":species)+".png");}
    @Override public void extractRenderState(WildAnimal entity,State state,float partial){super.extractRenderState(entity,state,partial);state.scale*=Wildlife.modelScale(species)*state.ageScale;state.warning=entity.warning();state.whiteTiger=FurVariants.coat(entity).equals(FurVariants.WHITE_TIGER);}
    @Override public Identifier getTextureLocation(State state){return state.whiteTiger?WHITE_TIGER:texture;}
    @Override public State createRenderState(){return new State();}
    public static void initialize(){
        Wildlife.TYPES.forEach((species,type)->{
            EntityRendererRegistry.register(type,context->new WildAnimalRenderer(context,species));
        });
    }
    public static final class Model extends QuadrupedModel<State> {
        private final String species;
        public Model(ModelPart root,String species){
            super(species.equals("mouflon") ? addMouflonHorns(root) : root);
            this.species=species;
        }
        private static ModelPart addMouflonHorns(ModelPart root) {
            var horns = root.getChild("head").getChild("horns");
            var children = ((ArmPartAccessor)(Object)horns).primitive$children();
            children.clear();
            for (int side : new int[]{-1, 1}) {
                var horn = MouflonHornMesh.animal(side);
                horn.setInitialPose(PartPose.offset(side * 2.43F, -2.5F, -.95F));
                horn.resetPose();
                children.put("horn_"+side, horn);
            }
            return root;
        }
        @Override public void setupAnim(State state){
            super.setupAnim(state);
            if(species.equals("deer"))head.getChild("antlers").visible=!state.isBaby;
            if(species.equals("mouflon"))head.getChild("horns").visible=!state.isBaby;
            if(species.equals("tiger"))body.getChild("tail").yRot+=.22F*(float)Math.sin(state.ageInTicks*.17F);
            if(state.warning){
                head.xRot+=.18F;
                if(species.equals("tiger")){head.y+=1.3F;head.z-=.6F;}
                if(species.equals("bear")){body.xRot-=.25F;rightFrontLeg.y-=4;leftFrontLeg.y-=4;rightFrontLeg.xRot-=.6F;leftFrontLeg.xRot-=.6F;head.y-=5;head.z+=2;}
            }
        }
        public static LayerDefinition layer(String species){
            if(species.equals("aurochs"))return AurochsModel.layer();
            if(!species.equals("wild_wolf"))return WildlifeModels.layer(species);
            boolean deer=species.equals("deer"),bear=species.equals("bear"),boar=species.equals("boar");
            int legs=deer?12:bear?7:boar?5:8, width=bear?12:boar?10:7, height=bear?10:7,length=bear?18:14;
            var mesh=new MeshDefinition();var root=mesh.getRoot();
            root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,16).addBox(-width/2F,-height/2F,-length/2F,width,height,length),PartPose.offset(0,24-legs-height/2F,0));
            var head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-3,-3,-6,6,6,8),PartPose.offset(0,24-legs-height+1,-length/2F));
            head.addOrReplaceChild("eyes",CubeListBuilder.create().texOffs(60,60).addBox(-3.1F,-1.5F,-4,1,1,1).addBox(2.1F,-1.5F,-4,1,1,1),PartPose.ZERO);
            head.addOrReplaceChild("ears",CubeListBuilder.create().texOffs(32,48).addBox(-4,-6,0,2,3,2).addBox(2,-6,0,2,3,2),PartPose.ZERO);
            if(deer)head.addOrReplaceChild("antlers",CubeListBuilder.create().texOffs(48,48).addBox(-3,-12,1,1,9,1).addBox(2,-12,1,1,9,1).addBox(-6,-10,1,4,1,1).addBox(2,-10,1,4,1,1).addBox(-6,-12,1,1,3,1).addBox(5,-12,1,1,3,1),PartPose.ZERO);
            if(boar)head.addOrReplaceChild("tusks",CubeListBuilder.create().texOffs(48,48).addBox(-3,0,-8,1,3,3).addBox(2,0,-8,1,3,3),PartPose.ZERO);
            head.addOrReplaceChild("snout",CubeListBuilder.create().texOffs(32,0).addBox(-2,-1,-8,4,3,3),PartPose.ZERO);
            for(int i=0;i<4;i++)root.addOrReplaceChild(new String[]{"right_hind_leg","left_hind_leg","right_front_leg","left_front_leg"}[i],CubeListBuilder.create().texOffs(0,48).addBox(-1.5F,0,-1.5F,3,legs,3),PartPose.offset(i%2==0?-width/2F+1:width/2F-1,24-legs,i<2?length/2F-2:-length/2F+2));
            root.addOrReplaceChild("tail",CubeListBuilder.create().texOffs(32,48).addBox(-1,0,0,2,2,deer||bear||boar?3:7),PartPose.offsetAndRotation(0,24-legs-height/2F,length/2F,boar?-1:.3F,0,0));
            return LayerDefinition.create(mesh,64,64);
        }
    }
}
