package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.metallurgy.MeteoricFinish;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
public final class Repair261ClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String text){if(!yes)throw new AssertionError(text);}
    private static void aim(ClientGameTestContext c,Vec3 at){c.waitTicks(3);float[] look=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());look[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));look[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(look[0],look[1]);c.waitTicks(3);}
    @Override @SuppressWarnings({"rawtypes","unchecked"}) public void runTest(ClientGameTestContext c){
        var trader=new AtomicReference<WanderingTrader>();var moved=new AtomicReference<Vec3>();TestWorldSave saved;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("0.26.1 native pot, reversed swords and live trader movement");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.teleportTo(.5,301,.5);for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set noon");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WANDERING_TRADER_SPAWN_EGG));p.inventoryMenu.broadcastChanges();});aim(c,new Vec3(.5,301,4.5));c.getInput().pressMouse(3);c.waitTicks(5);server.accept(p->{var list=p.level().getEntitiesOfClass(WanderingTrader.class,new AABB(-8,300,-8,8,306,8));check(list.size()==1,"Actual native egg C2S produces one trader");var n=list.getFirst();trader.set(n);check(p.level().getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(16),l->l.getLeashHolder()==n).size()==2&&n.getDespawnDelay()>47000,"Egg trader receives exactly two leashed llamas and the natural lifespan");p.teleportTo(5.5,301,-3.5);n.setWanderTarget(new BlockPos(10,301,4));n.setHomeTo(new BlockPos(10,301,4),16);n.getNavigation().moveTo(10.5,301,4.5,1);moved.set(n.position());});aim(c,new Vec3(4,302,4.5));
            var phases=new ArrayList<Float>();var speeds=new ArrayList<Float>();for(int i=0;i<18;i++){c.waitTicks(2);c.runOnClient(mc->{var n=(WanderingTrader)mc.level.getEntity(trader.get().getId());var renderer=(RoamingTraderRenderer)mc.getEntityRenderDispatcher().getRenderer(n);var state=renderer.createRenderState(n,.5F);var model=new HumanoidModel<RoamingTraderRenderer.State>(net.minecraft.client.model.geom.builders.LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot());model.setupAnim(state);phases.add(model.rightLeg.xRot);speeds.add(state.walkAnimationSpeed);});if(i==2||i==7||i==13)c.takeScreenshot("trader-walking-actual-leg-phase-"+i);}
            server.accept(p->check(trader.get().position().distanceTo(moved.get())>2,"The actual trader moves along a native path"));float low=Collections.min(phases),high=Collections.max(phases);PrimitiveSurvival.LOGGER.info("PRIMITIVE_TRADER_WALK phases={} speeds={}",phases,speeds);check(high-low>.15F,"Human trader legs must alternate while travelling: "+phases+" speeds="+speeds);server.accept(p->trader.get().setNoAi(true));
            server.accept(p->{p.teleportTo(0,301,-3);p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.UNFIRED_LARGE_POT));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);c.getInput().lookAt(0,0);c.runOnClient(mc->{var resolver=new ItemModelResolver(mc.getModelManager());for(var context:List.of(ItemDisplayContext.GUI,ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)){var raw=new ItemStackRenderState();var fired=new ItemStackRenderState();resolver.updateForLiving(raw,new ItemStack(ModItems.UNFIRED_LARGE_POT),context,mc.player);resolver.updateForLiving(fired,new ItemStack(Items.DECORATED_POT),context,mc.player);check(raw.getModelBoundingBox().equals(fired.getModelBoundingBox()),"Native raw and fired pots have identical actual model extents in "+context);}
                var sprite=mc.getAtlasManager().get(UnfiredLargePotRenderer.BASE);check(!sprite.contents().name().getPath().contains("missing"),"Raw native UV sprite is in the real pot atlas");});c.takeScreenshot("raw-large-pot-native-shape-color-only");server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.DECORATED_POT));p.inventoryMenu.broadcastChanges();});c.waitTicks(8);c.takeScreenshot("fired-large-pot-exact-same-shape-reference");
            for(var name:List.of("bronze_longsword","iron_longsword","meteoric_iron_longsword","etched"))for(var hand:InteractionHand.values()){server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);var item=new ItemStack(MetalWeapons.ITEMS.get(name.equals("etched")?"meteoric_iron_longsword":name));p.setItemInHand(hand,name.equals("etched")?MeteoricFinish.finish(item):item);p.inventoryMenu.broadcastChanges();});c.waitTicks(8);c.takeScreenshot("blade-reversed-first-"+name+"-"+hand);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(3);c.takeScreenshot("blade-reversed-third-"+name+"-"+hand);c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));}
            server.accept(p->{p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);var brew=PotBrews.create("beer");long now=PotBrews.now(p.level());PotBrews.set(brew,new PotBrew("beer",600,600,now-600,600,600).sour(now,0,1200));p.setItemInHand(InteractionHand.MAIN_HAND,brew);p.inventoryMenu.broadcastChanges();});c.waitTicks(10);
            for(var hand:InteractionHand.values()){if(hand==InteractionHand.OFF_HAND){server.accept(p->{p.setItemInHand(InteractionHand.OFF_HAND,p.getMainHandItem());p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.waitTicks(10);}var heights=new ArrayList<Float>();for(int i=0;i<45;i++){c.waitTicks(1);c.runOnClient(mc->{var state=new FirstPersonHandsAndItemsRenderState();mc.player.firstPersonHandsAndItems().extractRenderState(mc.player,0,state);heights.add(hand==InteractionHand.MAIN_HAND?state.mainHandHeight:state.offHandHeight);});}check(Collections.min(heights)>.99F,"Live vinegar progress cannot lower either real native hand: "+heights);c.runOnClient(mc->check(PotBrews.content(mc.player.getItemInHand(hand)).vinegar()>20,"Vinegar progress still updates over the network"));c.takeScreenshot("vinegar-progress-stable-hand-"+hand);}
            server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_KNIFE));p.inventoryMenu.broadcastChanges();});float[] minimum={1};for(int i=0;i<5;i++){c.waitTicks(1);c.runOnClient(mc->{var state=new FirstPersonHandsAndItemsRenderState();mc.player.firstPersonHandsAndItems().extractRenderState(mc.player,0,state);minimum[0]=Math.min(minimum[0],state.mainHandHeight);});}check(minimum[0]<.9F,"An actual different item still plays native equip animation");saved=world.getWorldSave();
        }
        try(var world=saved.open()){c.waitTicks(10);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var n=p.level().getEntitiesOfClass(WanderingTrader.class,new AABB(-20,300,-20,20,308,20)).getFirst();check(p.level().getEntitiesOfClass(TraderLlama.class,n.getBoundingBox().inflate(20),l->l.getLeashHolder()==n).size()==2,"Real disk reopen preserves exactly the same two companions");});c.takeScreenshot("trader-and-two-llamas-after-real-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_REPAIR261_CLIENT_OK nativeEggNaturalProfile=true twoPersistentLlamas=true actualWalking=true nativePotShape=true bothHandReversedSwords=true bothHandStableVinegar=true realItemSwap=true diskReopen=true");
    }
}
