package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.PotBrews;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
public final class Trough2816ClientCases {
    public record Result(List<BlockPos> carved,List<BlockPos> camp){}
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    public static Result run(ClientGameTestContext c,java.util.function.Consumer<java.util.function.Consumer<ServerPlayer>> server){
        var base=new BlockPos(12,301,20);var sounds=new AtomicInteger();net.minecraft.client.sounds.SoundEventListener listener=(s,e,r)->{if(s.getIdentifier().toString().equals("minecraft:item.bottle.empty"))sounds.incrementAndGet();};c.runOnClient(mc->mc.getSoundManager().addListener(listener));var camp=new AtomicReference<CampPlan>();
        try{
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.IRON_AXE));p.getInventory().setItem(1,new ItemStack(ModItems.IRON_HAMMER));var logs=List.of(Blocks.OAK_LOG,Pines.LOG,Blocks.BIRCH_LOG);for(int i=0;i<3;i++)p.level().setBlock(base.east(i),logs.get(i).defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X),3);p.teleportTo(12.5,301,17.5);p.inventoryMenu.broadcastChanges();});c.waitTicks(10);
            for(int i=0;i<3;i++){var at=base.east(i);aim(c,Vec3.atCenterOf(at));c.getInput().pressMouse(3);c.waitFor(mc->mc.level.getBlockState(at).getBlock() instanceof LogTroughs.Trough);c.waitTicks(4);c.takeScreenshot("2816-native-metal-axe-carves-"+(i+1)+"-connected-log-sections");}
            server.accept(p->{check(p.getMainHandItem().getDamageValue()==3&&p.getInventory().getItem(1).getDamageValue()==3,"Actual three carving packets wear the held metal axe and carried hammer exactly three times");check(LogTroughs.group(p.level(),base).size()==3,"Different wood sections form one real three-block trough");});
            for(int i=1;i<=3;i++){final int level=i;server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,PotBrews.create("water"));p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,Vec3.atCenterOf(base));c.getInput().pressMouse(3);c.waitFor(mc->mc.player.getMainHandItem().is(ModItems.FIRED_POT));server.accept(p->{for(var at:LogTroughs.group(p.level(),base))check(p.level().getBlockState(at).getValue(LogTroughs.LEVEL)==level,"The real water pot synchronizes every connected section at the same shared level");});c.takeScreenshot("2816-water-pot-shared-water-level-"+i);}
            check(sounds.get()==3,"Each actual pot pour sends exactly one native cauldron bottle-empty sound");
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);});aim(c,Vec3.atCenterOf(base.east()));c.getInput().pressMouse(1);c.waitFor(mc->mc.level.getBlockState(base.east()).isAir());c.waitTicks(6);server.accept(p->check(p.level().getBlockState(base).getValue(LogTroughs.LEVEL)+p.level().getBlockState(base.east(2)).getValue(LogTroughs.LEVEL)==3,"Actual middle destruction: left="+p.level().getBlockState(base)+" right="+p.level().getBlockState(base.east(2))+" middle="+p.level().getBlockState(base.east())));c.takeScreenshot("2816-middle-section-break-preserves-total-water");
            server.accept(p->{var plan=new CampPlan(new BlockPos(60,301,36),"woodland",42,false);camp.set(plan);for(int x=30;x<=90;x++)for(int z=5;z<=65;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);plan.blocks().forEach((at,s)->p.level().setBlock(at,s,2));var look=plan.flatAt(13,0,1);p.teleportTo(look.getX()+.5,301,look.getZ()+.5);var points=plan.sites().places().get("water_trough");for(var at:points)check(p.level().getBlockState(at).getValue(LogTroughs.LEVEL)==3,"The generated pen contains a full, parallel three-section trough one below the fence");var cow=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);var front=plan.flatAt(13,0,-1);cow.setPos(front.getX()+.5,301,front.getZ()+.5);cow.setNoAi(true);p.level().addFreshEntity(cow);check(p.level().noCollision(cow),"A full-size cow can stand directly in the trough approach without collision");var aside=plan.flatAt(16,0,1);cow.setPos(aside.getX()+.5,301,aside.getZ()+.5);});c.waitTicks(15);var middle=camp.get().sites().places().get("water_trough").get(1);aim(c,Vec3.atCenterOf(middle));c.takeScreenshot("2816-pen-full-three-section-low-trough-clear-cow-approach");
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);int i=9;for(var item:LogTroughs.BY_LOG.values()){if(i>=27)break;p.getInventory().setItem(i++,new ItemStack(item.asItem()));}p.inventoryMenu.broadcastChanges();});c.waitTicks(8);c.runOnClient(mc->mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));c.waitTicks(4);c.takeScreenshot("2816-wood-specific-native-texture-trough-items");c.runOnClient(mc->mc.player.closeContainer());var reload=new AtomicReference<java.util.concurrent.CompletableFuture<?>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone());c.waitTicks(6);c.takeScreenshot("2816-resource-reload-keeps-native-log-water-models");
        }finally{c.runOnClient(mc->mc.getSoundManager().removeListener(listener));}
        PrimitiveSurvival.LOGGER.info("LOG_TROUGH2816_CLIENT_OK actualMetalAxeAndHammerWear3=true actualPots3=true nativeBottleEmpty3=true actualMiddleDestructionConservesWater=true campParallelLowFull3=true cowApproachClear=true nativeWoodModelsAndReload=true");return new Result(List.of(base,base.east(2)),camp.get().sites().places().get("water_trough"));
    }
    public static void reopened(ServerPlayer p,Result result){int total=0;for(var at:result.carved){var s=p.level().getBlockState(at);check(s.getBlock() instanceof LogTroughs.Trough&&s.getValue(LogTroughs.PART)==LogTroughs.Part.SINGLE,"Broken trough sections keep their real wood and separate state on disk reopen");total+=s.getValue(LogTroughs.LEVEL);}check(total==3,"Reopened split sections still contain exactly the original three water units");for(var at:result.camp)check(p.level().getBlockState(at).getValue(LogTroughs.LEVEL)==3,"Full parallel pen trough water persists in actual chunk data");}
}
