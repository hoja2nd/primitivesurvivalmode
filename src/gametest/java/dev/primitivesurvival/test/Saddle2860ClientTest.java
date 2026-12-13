package dev.primitivesurvival.test;

import dev.primitivesurvival.appearance.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Actual baked native/custom saddle surfaces, all four mount families and a disk reopen. */
public final class Saddle2860ClientTest implements FabricClientGameTest {
    static void setup(ServerPlayer p){
        p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();PlayerAppearance.accept(p,AppearanceProfile.DEFAULT);p.getInventory().clearContent();
        p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"weather clear");
        for(int x=-6;x<=24;x++)for(int z=-3;z<=11;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);
        int i=0;for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE,EntityTypes.CAMEL)){
            var mount=(AbstractHorse)type.create(p.level(),EntitySpawnReason.COMMAND);mount.setNoAi(true);mount.setSilent(true);mount.setPos(.5+i*6,221,4.5);mount.setYRot(90);mount.setYHeadRot(90);mount.yBodyRot=90;mount.tameWithName(p);mount.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));p.level().addFreshEntity(mount);i++;
        }
        p.teleportTo(.5,221.3,1);
    }
    static void view(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String mode,int index,boolean right){
        double x=.5+index*6,y=index==3?222.1:221.3,z=right?8:1;var position=new Vec3(x,y,z);
        server.accept(p->p.teleportTo(x,y,z));c.waitFor(mc->mc.player.position().distanceToSqr(position)<.01);Revision2838ClientTest.aim(c,new Vec3(x,index==3?222.8:222.05,4.5));c.waitTicks(8);c.takeScreenshot("2860-"+mode+"-"+List.of("horse","donkey","mule","camel").get(index)+(right?"-right":"-left"));
    }
    static void views(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String mode,int... indices){for(int i:indices){view(c,server,mode,i,false);view(c,server,mode,i,true);}}
    static void oblique(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String mode,int index){
        double x=.5+index*6,y=index==3?223:222;var at=new Vec3(x+2.2,y,1.6);server.accept(p->p.teleportTo(at.x,at.y,at.z));c.waitFor(mc->mc.player.position().distanceToSqr(at)<.01);Revision2838ClientTest.aim(c,new Vec3(x,index==3?222.8:222.05,4.5));c.waitTicks(8);c.takeScreenshot("2860-"+mode+"-"+(index==3?"camel":"horse")+"-lid-and-strap-oblique");
    }
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=FabricLoader.getInstance().isModLoaded("iris");String mode=iris?"iris":"native";net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Saddle2860 pixel leather detail");ui.setSeed("2860");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));server.accept(Saddle2860ClientTest::setup);world.getConnection().waitForChunksRender();c.runOnClient(mc->{mc.options.fov().set(40);mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);});
            if(iris)Trough2854ClientTest.shader(c,"ComplementaryReimagined_r5.9.3.zip");
            views(c,server,mode,0,1,2,3);oblique(c,server,mode,0);oblique(c,server,mode,3);
            if(iris){Palette2858ClientTest.shader(c,Trough2854ClientTest.BLISS);views(c,server,"bliss",0,3);}
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();var bounds=new AABB(-4,220,0,23,227,9);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var mounts=p.level().getEntitiesOfClass(AbstractHorse.class,bounds);if(mounts.size()!=4||mounts.stream().anyMatch(m->!m.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE)))throw new AssertionError("Four actual mounted saddles survive native disk save/reopen");});
            c.waitFor(mc->mc.level.getEntitiesOfClass(AbstractHorse.class,bounds).size()==4);c.waitTicks(8);c.takeScreenshot("2860-"+mode+"-saddles-after-disk-reopen");
        }
        Revision2860Proof.write(mode);dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("SADDLE2860_CLIENT_OK mode={} mounts=4 bothSides=true obliqueLids=true diskReopen=true",mode);
    }
}
