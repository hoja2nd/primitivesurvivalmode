package dev.primitivesurvival.client;
import dev.primitivesurvival.appearance.AppearanceProfile;
import dev.primitivesurvival.client.appearance.AppearanceTextures;
import dev.primitivesurvival.tribes.RoamingTraders;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
/** Same five-field human skin pipeline and native held/armor layers as settled tribes. */
public final class RoamingTraderRenderer extends HumanoidMobRenderer<WanderingTrader,RoamingTraderRenderer.State,HumanoidModel<RoamingTraderRenderer.State>> {
    public static final class State extends HumanoidRenderState {Identifier texture;}
    public RoamingTraderRenderer(EntityRendererProvider.Context context){super(context,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),.5F);addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,ArmorModelSet.bake(net.minecraft.client.model.geom.ModelLayers.ZOMBIE_ARMOR,context.getModelSet(),HumanoidModel<State>::new),context.getEquipmentRenderer()));}
    @Override public State createRenderState(){return new State();}
    @Override public Identifier getTextureLocation(State state){return state.texture;}
    @Override public void extractRenderState(WanderingTrader npc,State state,float delta){super.extractRenderState(npc,state,delta);var look=npc.getAttachedOrElse(RoamingTraders.LOOK,AppearanceProfile.DEFAULT);state.texture=AppearanceTextures.texture(npc.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()?look:look.with(3,0),npc.getAttachedOrElse(RoamingTraders.CULTURE,"woodland"));}
}
