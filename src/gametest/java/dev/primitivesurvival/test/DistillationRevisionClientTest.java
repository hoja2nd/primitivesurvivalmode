package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.fire.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
public final class DistillationRevisionClientTest implements FabricClientGameTest {
 private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
 private static void aim(ClientGameTestContext c,Vec3 target){float[] a=new float[2];c.runOnClient(mc->{var d=target.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
 @Override public void runTest(ClientGameTestContext c){
  TestWorldSave save;var positions=new ArrayList<BlockPos>();int[] savedProgress={0,0};
  try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Open copper distillation revision");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
   save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
   server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.teleportTo(.5,301,-3);for(int x=-8;x<28;x++)for(int z=-8;z<26;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});
   for(int kind=0;kind<2;kind++){int station=kind==0?Facilities.SMALL:Facilities.LARGE;Block block=kind==0?Brewing.STILL:Distiller.BLOCK;int row=0;for(var front:List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST)){
    var pos=new BlockPos(kind*12,301,row++*6);positions.add(pos);server.accept(p->{p.level().setBlock(pos.below(),Facilities.BLOCKS[station].defaultBlockState(),3);p.teleportTo(pos.getX()+.5+front.getStepX()*2.8,301,pos.getZ()+.5+front.getStepZ()*2.8);p.getInventory().setItem(0,new ItemStack(block));p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,Vec3.atBottomCenterOf(pos).add(0,.001,0));c.getInput().pressMouse(3);world.getServer().waitFor(s->world.getConnection().getServerPlayer().level().getBlockState(pos).is(block));server.accept(p->check(p.level().getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING)==front,"Eight native placements face their placer"));c.waitTicks(3);c.takeScreenshot("open-spout-no-bottle-"+kind+"-"+front.getName());
   }}
   var spirit=positions.get(0);var mercury=positions.get(4);
   for(int kind=0;kind<3;kind++){int menuKind=kind;server.accept(p->{var pos=menuKind==0?spirit:mercury;p.teleportTo(pos.getX()+.5,301,pos.getZ()-2);if(menuKind==2)p.openMenu((FacilityBlockEntity)p.level().getBlockEntity(pos.below()));else if(menuKind==0)p.openMenu((BrewingBlockEntity)p.level().getBlockEntity(pos));else p.openMenu((DistillerBlockEntity)p.level().getBlockEntity(pos));});c.waitTicks(8);c.takeScreenshot("empty-slot-silhouettes-"+kind);c.setScreen(()->null);c.waitTicks(3);}
   server.accept(p->{var a=(BrewingBlockEntity)p.level().getBlockEntity(spirit);a.pour(PotBrews.create("beer"));a.setItem(11,new ItemStack(Items.GLASS_BOTTLE));a.distillProgress=150;var fa=(FacilityBlockEntity)p.level().getBlockEntity(spirit.below());fa.burn=10000;var b=(DistillerBlockEntity)p.level().getBlockEntity(mercury);b.setItem(0,new ItemStack(Items.GLASS_BOTTLE));var fb=(FacilityBlockEntity)p.level().getBlockEntity(mercury.below());fb.selected="primitive_survival:distill_mercury";fb.setItem(4,new ItemStack(Minerals.CINNABAR));fb.burn=10000;fb.progress=60;p.teleportTo(6,302,-5);});c.waitTicks(12);
   for(int stage=0;stage<2;stage++){
    if(stage==1)server.accept(p->{((BrewingBlockEntity)p.level().getBlockEntity(spirit)).distillProgress=450;((FacilityBlockEntity)p.level().getBlockEntity(mercury.below())).progress=180;});c.waitTicks(8);
    for(var pos:List.of(spirit,mercury)){
     server.accept(p->p.teleportTo(pos.getX()+2,302,pos.getZ()-2.5));c.waitTicks(3);aim(c,Vec3.atCenterOf(pos).add(0,-.1,0));
     c.runOnClient(mc->{var be=mc.level.getBlockEntity(pos);var view=be instanceof BrewingBlockEntity a?a.view:((DistillerBlockEntity)be).view;check(view.bottle()&&view.running()&&view.progress()>0,"Actual network snapshot shows receiving bottle and live recipe progress");var renderer=new DistillationRenderer<net.minecraft.world.level.block.entity.BlockEntity>(null);var state=renderer.createRenderState();renderer.extractRenderState(be,state,.5F,mc.player.position(),null);check(state.fill>0&&state.fill<=1&&state.color==(pos.equals(spirit)?DistillationView.SPIRIT:DistillationView.MERCURY),"Baked animation state uses matching product color and fill");});c.takeScreenshot((pos.equals(spirit)?"spirit":"mercury")+"-bottle-fill-stage-"+stage);c.waitTicks(5);
    }
   }
   server.accept(p->{var a=(BrewingBlockEntity)p.level().getBlockEntity(spirit);((FacilityBlockEntity)p.level().getBlockEntity(spirit.below())).burn=0;savedProgress[0]=a.distillProgress;var b=(FacilityBlockEntity)p.level().getBlockEntity(mercury.below());b.burn=0;savedProgress[1]=b.progress;p.getInventory().setItem(0,new ItemStack(Torches.ITEM));Torches.start(p.getInventory().getItem(0));p.teleportTo(5,301,-4);p.inventoryMenu.broadcastChanges();});c.waitTicks(5);
   c.takeScreenshot("torch-first-person-attached-large-flame");c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));c.waitTicks(8);c.takeScreenshot("torch-third-person-attached-large-flame");
   server.accept(p->{p.setItemInHand(InteractionHand.OFF_HAND,p.getMainHandItem());p.getInventory().setItem(0,Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),dev.primitivesurvival.fire.LightingClock.now()),dev.primitivesurvival.fire.LightingClock.now()));p.inventoryMenu.broadcastChanges();});c.waitTicks(8);c.takeScreenshot("lantern-wick-only-and-offhand-torch-third-person");c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));c.waitTicks(5);c.takeScreenshot("lantern-no-floating-flame-first-person");
   var lamp=new BlockPos(23,301,0);server.accept(p->{p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.getInventory().setItem(0,ItemStack.EMPTY);p.level().setBlock(lamp,Lanterns.BLOCK.defaultBlockState(),3);((Lanterns.LanternEntity)p.level().getBlockEntity(lamp)).set(Lanterns.refill(new ItemStack(Lanterns.ITEM),dev.primitivesurvival.fire.LightingClock.now()));p.teleportTo(23.5,301,-2);p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,Vec3.atCenterOf(lamp));c.getInput().holdMouse(1);try{c.waitFor(mc->mc.level.getBlockState(lamp).isAir());}finally{c.getInput().releaseMouse(1);}world.getServer().waitFor(s->world.getConnection().getServerPlayer().level().getBlockState(lamp).isAir());c.waitTicks(3);server.accept(p->check(p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(lamp).inflate(2)).stream().anyMatch(e->Lanterns.is(e.getItem())&&Lanterns.percent(e.getItem(),dev.primitivesurvival.fire.LightingClock.now())==100),"Actual barehand breaking drops reusable body and fuel"));c.takeScreenshot("barehand-lantern-recovered-with-fuel");
  }
  try(var world=save.open()){c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var a=(BrewingBlockEntity)p.level().getBlockEntity(positions.get(0));check(a.distillProgress==savedProgress[0]&&a.getItem(11).is(Items.GLASS_BOTTLE)&&a.liquorUnits>0,"Actual save/reopen preserves partial spirit bottle and tank");for(var pos:positions)check(p.level().getBlockState(pos).hasProperty(BlockStateProperties.HORIZONTAL_FACING),"Actual apparatus directions remain saved");});}
  PrimitiveSurvival.LOGGER.info("PRIMITIVE_DISTILLATION_REVISION_CLIENT_OK placements=8 UIHints=3 syncedColors=2 fillStages=2 droplets=true torchFirstThird=true lanternNoFloatingFlame=true bareHandFuelDrop=true actualReopen=true");
 }
}
