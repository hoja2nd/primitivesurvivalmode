package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.equipment.ArmShield;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.fire.Lanterns;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;

/** Real mouse hold/release with empty/occupied real hands and direct-held shield variants. */
public final class ShieldControlsClientTest implements FabricClientGameTest {
    public static final java.util.concurrent.atomic.AtomicInteger HONEY_SOUNDS=new java.util.concurrent.atomic.AtomicInteger();
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){TestWorldSave save;int failures=0;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Outer forearm shield and sustained blocking");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(0,301,0);for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);});world.getConnection().waitForChunksRender();c.getInput().lookAt(0,0);
            for(var main:HumanoidArm.values())for(int mode=0;mode<5;mode++){int variant=mode;String name=main.name().toLowerCase()+"-"+mode;
                c.runOnClient(mc->{mc.options.mainHand().set(main);mc.options.broadcastOptions();mc.options.setCameraType(CameraType.FIRST_PERSON);});server.accept(p->{p.stopUsingItem();p.teleportTo(0,301,0);p.setMainArm(main);p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setHealth(20);p.setInvulnerableTime(0);p.damageCooldownTime=0;ArmShield.set(p,variant<2||variant==4?new ItemStack(ModItems.PRIMITIVE_SHIELD):ItemStack.EMPTY);
                    if(variant==1){var torch=new ItemStack(Torches.ITEM);Torches.start(torch);p.setItemInHand(InteractionHand.MAIN_HAND,torch);}
                    if(variant==2||variant==3)p.setItemInHand(variant==2?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));
                    if(variant==4){long now=dev.primitivesurvival.fire.LightingClock.now();p.getInventory().setItem(9,Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),now),now));}p.inventoryMenu.broadcastChanges();});c.waitTicks(8);c.takeScreenshot("first-idle-"+name);
                c.getInput().holdMouse(3);c.waitTicks(8);int[] counts={0,0,0};
                for(int tick=0;tick<112;tick++){int t=tick;server.accept(p->{if(p.isBlocking())counts[0]++;if(t%30<=1){var wolf=EntityTypes.WOLF.create(p.level(),EntitySpawnReason.COMMAND);wolf.setPos(p.position().add(p.getLookAngle().scale(2)));p.setInvulnerableTime(0);p.damageCooldownTime=0;if(t%30==0)p.setHealth(20);float hp=p.getHealth();var shield=variant<2||variant==4?ArmShield.get(p):p.getItemInHand(variant==2?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND);int wear=shield.getDamageValue();p.hurtServer(p.level(),p.damageSources().mobAttack(wolf),4);
                    if(t%30==0){if(p.getHealth()==hp)counts[2]++;check(!p.isUsingItem()&&p.getCooldowns().isOnCooldown(shield)&&shield.getDamageValue()>wear,"Successful actual hit lowers and cools down only the shield: "+name);}
                    else check(hp-p.getHealth()==4&&shield.getDamageValue()==wear,"Next actual hit during recovery damages health without extra shield wear: "+name);
                }});c.runOnClient(mc->{if(mc.player.isBlocking())counts[1]++;if(t%30==4)check(!mc.player.isBlocking()&&mc.player.getCooldowns().isOnCooldown(new ItemStack(ModItems.PRIMITIVE_SHIELD)),"Server recovery is synchronized to local native cooldown: "+name);});c.waitTicks(1);}
                c.takeScreenshot("first-held-block-"+name);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(5);c.takeScreenshot("third-held-block-"+name);c.getInput().releaseMouse(3);c.waitTicks(8);server.accept(p->check(!p.isUsingItem()&&!p.isBlocking(),"Release stops actual server block: "+name));c.runOnClient(mc->check(!mc.player.isUsingItem(),"Release stops local predicted block"));c.takeScreenshot("third-outer-idle-"+name);
                if(counts[0]<32||counts[1]<32||counts[2]!=4)failures++;PrimitiveSurvival.LOGGER.info("PRIMITIVE_SHIELD_HOLD variant={} serverBlockingTicks={} clientBlockingTicks={} actualBlocks={}",name,counts[0],counts[1],counts[2]);
                server.accept(p->{if(variant==1)check(p.getMainHandItem().is(Torches.ITEM)&&p.getOffhandItem().is(ModItems.PRIMITIVE_SHIELD),"Real hands stay unchanged while attached shield blocks");});
            }
            var floor=new BlockPos(0,300,2);server.accept(p->{p.teleportTo(0,301,0);ArmShield.set(p,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.getInventory().setItem(9,Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),dev.primitivesurvival.fire.LightingClock.now()),dev.primitivesurvival.fire.LightingClock.now()));p.inventoryMenu.broadcastChanges();});c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.waitTicks(8);c.getInput().lookAt(floor);c.getInput().holdMouse(3);c.waitTicks(12);
            server.accept(p->check(p.isBlocking()&&p.getOffhandItem().is(ModItems.PRIMITIVE_SHIELD)&&p.getInventory().getItem(9).is(Lanterns.ITEM)&&p.level().isEmptyBlock(floor.above()),"Actual right click on floor blocks with shield and preserves the offhand lantern instead of placing it"));c.takeScreenshot("shield-and-lantern-no-placement");c.getInput().releaseMouse(3);c.waitTicks(5);
            server.accept(p->{ArmShield.set(p,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,p.getInventory().removeItemNoUpdate(9));});c.waitFor(mc->!ArmShield.equipped(mc.player)&&!mc.player.isUsingItem());c.waitTicks(4);
            c.runOnClient(mc->mc.gameMode.useItemOn(mc.player,InteractionHand.OFF_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor),Direction.UP,floor,false)));c.waitTicks(8);server.accept(p->check(p.level().getBlockState(floor.above()).is(Lanterns.BLOCK)&&p.getOffhandItem().isEmpty(),"The same lantern places normally after removing the shield: block="+p.level().getBlockState(floor.above())+" item="+p.getOffhandItem()));c.takeScreenshot("lantern-places-after-removing-shield");
            server.accept(p->{ArmShield.set(p,new ItemStack(ModItems.PRIMITIVE_SHIELD));});save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(8);world.getServer().runOnServer(s->check(ArmShield.equipped(world.getConnection().getServerPlayer()),"Attachment survives actual disk reopen"));}
        check(failures==0,"Every actual hold variant must resume after recovery: failures="+failures);PrimitiveSurvival.LOGGER.info("PRIMITIVE_SHIELD_CONTROLS_CLIENT_OK variants=10 holdTicks=120 hits=40 recovery=true nativeRelease=true emptyHands=true torch=true lantern=true lanternPlacementGate=true bothMainHands=true actualReopen=true");
    }
}
