package dev.primitivesurvival.test;
import dev.primitivesurvival.ModItems;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.*;
public final class Hive2822ClientCases {
    public static volatile int shearSounds;
    public static final BlockPos HIVE=new BlockPos(3,301,0);
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 target){float[] a=new float[2];c.runOnClient(mc->{var d=target.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    public static void run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        var kept=new AtomicReference<ItemStack>();
        server.accept(p->{p.stopUsingItem();p.getInventory().clearContent();p.setSprinting(false);p.teleportTo(.5,301,.5);p.setDeltaMovement(Vec3.ZERO);p.level().setBlock(HIVE,Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL,5),3);((BeehiveBlockEntity)p.level().getBlockEntity(HIVE)).addOccupant(EntityTypes.BEE.create(p.level(),EntitySpawnReason.COMMAND));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_KNIFE));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);aim(c,Vec3.atCenterOf(HIVE));shearSounds=0;c.getInput().holdMouse(1);c.waitTicks(80);c.getInput().releaseMouse(1);c.waitTicks(5);
        server.accept(p->{check(p.level().getBlockState(HIVE).isAir(),"Actual C2S dagger mining removes the nest");var drops=p.level().getEntitiesOfClass(ItemEntity.class,new AABB(HIVE).inflate(2));check(drops.size()==1&&drops.getFirst().getItem().is(Items.BEE_NEST),"Actual mining creates one whole nest and no honeycomb");kept.set(drops.getFirst().getItem().copy());drops.getFirst().discard();check(kept.get().get(DataComponents.BEES).bees().size()==1,"The collected native item retains exactly one bee");p.setItemInHand(InteractionHand.MAIN_HAND,kept.get());p.inventoryMenu.broadcastChanges();});check(shearSounds==1,"Exactly one vanilla sheep-shearing sound reaches the real client");c.takeScreenshot("2822-dagger-cut-whole-nest-and-sheep-shear-sound");c.waitTicks(6);aim(c,Vec3.atCenterOf(HIVE.below()).add(0,.5,0));c.getInput().pressMouse(3);c.waitTicks(8);verifySaved(server);c.takeScreenshot("2822-native-replacement-keeps-bee-and-honey");
        var other=HIVE.east(2);server.accept(p->{p.level().setBlock(other,Blocks.BEEHIVE.defaultBlockState(),3);p.teleportTo(2.5,301,.5);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));p.inventoryMenu.broadcastChanges();});c.waitTicks(8);aim(c,Vec3.atCenterOf(other));shearSounds=0;c.getInput().holdMouse(1);c.waitTicks(80);c.getInput().releaseMouse(1);c.waitTicks(5);server.accept(p->{check(p.level().getBlockState(other).isAir()&&p.level().getEntitiesOfClass(ItemEntity.class,new AABB(other).inflate(1.5)).isEmpty(),"Actual axe mining produces no hive or other loot");});check(shearSounds==0,"Other tools do not play the dagger cutting sound");c.takeScreenshot("2822-other-tool-breaks-hive-with-no-loot");
    }
    public static void verifySaved(Consumer<Consumer<ServerPlayer>> server){server.accept(p->{check(p.level().getBlockState(HIVE).is(Blocks.BEE_NEST)&&p.level().getBlockState(HIVE).getValue(BeehiveBlock.HONEY_LEVEL)==5&&((BeehiveBlockEntity)p.level().getBlockEntity(HIVE)).getOccupantCount()==1,"Native placement/save preserves one bee and full honey");});}
}
