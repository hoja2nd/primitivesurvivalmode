package dev.primitivesurvival.client;
import dev.primitivesurvival.tribes.*;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

public final class TribeRenderer extends HumanoidMobRenderer<TribeNpc,TribeRenderer.State,HumanoidModel<TribeRenderer.State>> {
    public static final class State extends HumanoidRenderState {Identifier texture;}
    public TribeRenderer(EntityRendererProvider.Context context,boolean neanderthal,boolean pale){super(context,new HumanoidModel<>(mesh(neanderthal,pale).bakeRoot()),.5F);if(!neanderthal)addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,ArmorModelSet.bake(net.minecraft.client.model.geom.ModelLayers.ZOMBIE_ARMOR,context.getModelSet(),HumanoidModel<State>::new),context.getEquipmentRenderer()));}
    private static LayerDefinition mesh(boolean neanderthal,boolean pale){
        var mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        if(pale){var head=mesh.getRoot().getChild("head");head.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);head.addOrReplaceChild("nose",CubeListBuilder.create().texOffs(48,0).addBox(-1,-3.5F,-6,2,3,2),PartPose.ZERO);}
        if(neanderthal){
            var root=mesh.getRoot();
            root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,17).addBox(-5.5F,0,-3,11,10,6),PartPose.offset(0,5,0));
            var head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-7,-4.8F,8,7,9),PartPose.offset(0,5,-.3F));
            head.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
            head.addOrReplaceChild("brow",CubeListBuilder.create().texOffs(34,0).addBox(-4.2F,-6F,-5.5F,8.4F,1.5F,1.4F),PartPose.ZERO);
            head.addOrReplaceChild("nose",CubeListBuilder.create().texOffs(54,0).addBox(-1.4F,-3.3F,-6.3F,2.8F,3,2.2F),PartPose.ZERO);
            root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(0,33).addBox(-4,-2,-2.5F,5,12,5),PartPose.offset(-6,7,0));
            root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(20,33).addBox(-1,-2,-2.5F,5,12,5),PartPose.offset(6,7,0));
            root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(0,50).addBox(-2,0,-2.5F,4,9,5),PartPose.offset(-2.3F,15,0));
            root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(18,50).addBox(-2,0,-2.5F,4,9,5),PartPose.offset(2.3F,15,0));
            root.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
        }
        return LayerDefinition.create(mesh,64,64);
    }
    @Override public Identifier getTextureLocation(State state){return state.texture;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(TribeNpc npc,State state,float delta){super.extractRenderState(npc,state,delta);if(npc.pale())state.ageScale*=.975F;state.texture=npc.pale()?Identifier.parse("primitive_survival:textures/entity/pale_tribesman_"+(npc.blueEyes()?"blue":"green")+".png"):npc.barbarian()?Identifier.parse("primitive_survival:textures/entity/neanderthal.png"):dev.primitivesurvival.client.appearance.AppearanceTextures.texture(npc.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()?npc.appearance():npc.appearance().with(3,0),npc.culture(),true);if(npc.isSleeping()){state.leftHandItemState.clear();state.rightHandItemState.clear();state.leftHandItemStack=net.minecraft.world.item.ItemStack.EMPTY;state.rightHandItemStack=net.minecraft.world.item.ItemStack.EMPTY;}if(npc.ranged()&&npc.isUsingItem()&&npc.getUseItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem){if(npc.getMainArm()==HumanoidArm.RIGHT){state.leftHandItemState.clear();state.leftHandItemStack=net.minecraft.world.item.ItemStack.EMPTY;}else{state.rightHandItemState.clear();state.rightHandItemStack=net.minecraft.world.item.ItemStack.EMPTY;}}}
    @Override protected HumanoidModel.ArmPose getArmPose(TribeNpc npc,HumanoidArm arm){if(npc.isUsingItem()&&npc.getUseItem().getItem() instanceof dev.primitivesurvival.brewing.HerbalDrinkItem&&arm==npc.getMainArm())return HumanoidModel.ArmPose.TOOT_HORN;if(!npc.barbarian()&&npc.ranged()&&npc.isUsingItem()&&npc.getUseItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem&&arm==npc.getMainArm())return HumanoidModel.ArmPose.BOW_AND_ARROW;return super.getArmPose(npc,arm);}
    public static void initialize(){Tribes.TYPES.forEach((role,type)->EntityRendererRegistry.register(type,c->new TribeRenderer(c,role.equals("neanderthal"),role.equals("pale_tribesman"))));}
}
