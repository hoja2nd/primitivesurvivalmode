package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Revision2846ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        var trader=new AtomicReference<UUID>();var tribe=new AtomicReference<UUID>();var begins=new HashMap<UUID,Vec3>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Trader and tribesman matched speed2846");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);for(int x=-10;x<=10;x++)for(int z=-6;z<=80;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(0,221,-4);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                var n=EntityTypes.WANDERING_TRADER.create(p.level(),EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(-3.5,221,.5);n.setDespawnDelay(48000);p.level().addFreshEntity(n);trader.set(n.getUUID());
                var b=Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.COMMAND);var id=UUID.randomUUID();var home=new BlockPos(3,221,0);CampLedger.get(p.level()).generated(id,p.level(),home,"woodland",new CampSites(8,64,0,Map.of(),Map.of(),CampSites.Raid.EMPTY));b.configure(id,"woodland",home,false);b.job("resident");b.setNoAi(true);b.setPos(3.5,221,.5);b.nextWork=Long.MAX_VALUE;p.level().addFreshEntity(b);tribe.set(b.getUUID());n.setWanderTarget(new BlockPos(-4,221,70));b.destination=new BlockPos(3,221,70);
            });world.getConnection().waitForChunksRender();Revision2838ClientTest.aim(c,new Vec3(0,222,7));c.takeScreenshot("2846-matched-native-walking-start");server.accept(p->{var a=(WanderingTrader)p.level().getEntity(trader.get());var b=(TribeNpc)p.level().getEntity(tribe.get());a.setPos(-3.5,221,.5);b.setPos(3.5,221,.5);a.setDeltaMovement(Vec3.ZERO);b.setDeltaMovement(Vec3.ZERO);a.setWanderTarget(new BlockPos(-4,221,40));b.destination=new BlockPos(3,221,40);a.setNoAi(false);b.setNoAi(false);});world.getServer().waitFor(s->{var w=world.getConnection().getServerPlayer().level();return List.of(trader.get(),tribe.get()).stream().allMatch(id->{var n=(Mob)w.getEntity(id);return n.getMoveControl().getSpeedModifier()==.9&&n.getDeltaMovement().horizontalDistance()>.05;});});c.waitTicks(5);server.accept(p->{for(var id:List.of(trader.get(),tribe.get()))begins.put(id,p.level().getEntity(id).position());});c.waitTicks(24);
            server.accept(p->{var a=(WanderingTrader)p.level().getEntity(trader.get());var b=(TribeNpc)p.level().getEntity(tribe.get());double da=a.position().subtract(begins.get(a.getUUID())).horizontalDistance(),db=b.position().subtract(begins.get(b.getUUID())).horizontalDistance();check(da>2&&db>2&&Math.abs(da-db)/db<.08,"Actual native walking distances match: "+da+"/"+db);check(a.getMoveControl().getSpeedModifier()==.9&&b.getMoveControl().getSpeedModifier()==.9,"Both live movement controls use0.9");dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_WALK trader={} tribe={} base={} multiplier=0.9",da,db,a.getAttributeValue(Attributes.MOVEMENT_SPEED));a.setWanderTarget(null);a.setPos(-3.5,221,12.5);b.setPos(3.5,221,12.5);b.destination=null;
                for(var mob:List.of(a,b)){var target=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);target.setNoAi(true);target.setPos(mob.getX(),221,60.5);p.level().addFreshEntity(target);mob.setTarget(target);}p.teleportTo(0,221,8);
            });world.getServer().waitFor(s->{var w=world.getConnection().getServerPlayer().level();return List.of(trader.get(),tribe.get()).stream().allMatch(id->{var n=(Mob)w.getEntity(id);return n.getMoveControl().getSpeedModifier()==1.4&&n.getDeltaMovement().horizontalDistance()>.06;});});c.waitTicks(5);server.accept(p->{for(var id:List.of(trader.get(),tribe.get()))begins.put(id,p.level().getEntity(id).position());});c.waitTicks(24);
            server.accept(p->{var a=(WanderingTrader)p.level().getEntity(trader.get());var b=(TribeNpc)p.level().getEntity(tribe.get());double da=a.position().subtract(begins.get(a.getUUID())).horizontalDistance(),db=b.position().subtract(begins.get(b.getUUID())).horizontalDistance();check(da>3&&db>3&&Math.abs(da-db)/db<.08,"Actual native combat pursuit distances match: "+da+"/"+db);check(a.getMoveControl().getSpeedModifier()==1.4&&b.getMoveControl().getSpeedModifier()==1.4,"Both live melee controls use1.4");dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_CHASE trader={} tribe={} multiplier=1.4",da,db);for(var mob:List.of(a,b)){mob.getTarget().discard();mob.setTarget(null);mob.getNavigation().stop();mob.setNoAi(true);}p.teleportTo(0,221,18);});Revision2838ClientTest.aim(c,new Vec3(0,222,26));c.takeScreenshot("2846-matched-native-combat-pursuit");
            c.runOnClient(mc->{for(var id:List.of(trader.get(),tribe.get()))check(((LivingEntity)Revision2839ClientTest.clientEntity(mc,id)).getAttributeValue(Attributes.MOVEMENT_SPEED)==TribeData.get().human().speed(),"Actual synchronized client speed matches human profile");});save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(8);world.getServer().runOnServer(s->{var a=(WanderingTrader)world.getConnection().getServerPlayer().level().getEntity(trader.get());var b=(TribeNpc)world.getConnection().getServerPlayer().level().getEntity(tribe.get());check(a!=null&&b!=null&&a.getAttributeValue(Attributes.MOVEMENT_SPEED)==b.getAttributeValue(Attributes.MOVEMENT_SPEED),"Actual disk reopen retains matched speed and resident identities");});c.takeScreenshot("2846-speed-persists-after-real-disk-reopen");}
        if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
        Revision2846Proof.write();dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_CLIENT_OK actualNativeWalk=true actualNativeChase=true clientAttributeSync=true realDiskReopen=true");
    }
}
