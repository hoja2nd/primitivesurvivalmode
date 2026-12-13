package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Real player attack, native movement beyond old boundaries, real damage and disk persistence. */
public final class CalmPursuit271ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 at){c.waitTicks(4);float[] a=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        var npc=new AtomicReference<TribeNpc>();var cow=new AtomicReference<Cow>();var wild=new AtomicReference<Cow>();var horse=new AtomicReference<Horse>();var cowId=new AtomicReference<UUID>();var horseId=new AtomicReference<UUID>();var camp=UUID.randomUUID();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Calm livestock and tribal pursuit0.27.1");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);for(int x=-8;x<=180;x++)for(int z=-8;z<=16;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(2.2,301,.5);p.getInventory().clearContent();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set noon");});c.waitTicks(30);
            for(String type:List.of("tribesman","neanderthal")){
                server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.setHealth(20);p.getFoodData().setFoodLevel(20);p.teleportTo(2.2,301,.5);var n=Tribes.TYPES.get(type).create(p.level(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),type.equals("neanderthal")?"neanderthal":"woodland",new BlockPos(0,301,0),false);n.job(type.equals("neanderthal")?"warrior":"guard");n.setPos(.5,301,.5);p.level().addFreshEntity(n);CampLedger.get(p.level()).register(n);CampLedger.get(p.level()).sites(n.campId(),new CampSites(4,22,5,Map.of(),Map.of(),CampSites.Raid.EMPTY));npc.set(n);});c.waitTicks(5);aim(c,npc.get().position().add(0,1,0));c.getInput().pressMouse(1);world.getServer().waitFor(s->npc.get().getTarget()==world.getConnection().getServerPlayer());
                server.accept(p->p.teleportTo(70.5,301,.5));c.waitTicks(180);server.accept(p->{check(npc.get().getTarget()==p&&npc.get().getX()>35,"Actual native pursuit survives the old60block and camp boundary: "+type+" pos="+npc.get().position());p.teleportTo(npc.get().getX()+75,301,.5);p.setHealth(20);});
                c.waitTicks(180);server.accept(p->PrimitiveSurvival.LOGGER.info("PURSUIT271_NATIVE type={} npc={} target={} player={} hp={} behavior={} active={} pathDone={}",type,npc.get().position(),npc.get().getTarget(),p.position(),p.getHealth(),npc.get().behavior,npc.get().activeCampAi(),npc.get().getNavigation().isDone()));
                world.getServer().waitFor(s->world.getConnection().getServerPlayer().getHealth()<20&&npc.get().getX()>96);server.accept(p->{check(npc.get().getTarget()==p&&npc.get().getHomePosition().distToCenterSqr(npc.get().position())>96*96,"Native melee follows beyond96blocks from home and actually hits: "+type);npc.get().setNoAi(true);});aim(c,npc.get().position().add(0,1,0));c.takeScreenshot(type+"-actual-pursuit-and-hit-past-home");
                server.accept(p->{p.teleportTo(npc.get().getX()+97,301,.5);CampLife.update(npc.get(),p.level());check(npc.get().getTarget()==null&&npc.get().behavior.equals("return")&&npc.get().destination.equals(npc.get().getHomePosition()),"The actual97block escape clears the target and chooses home");check(npc.get().returningFromCombat,"Escaping combat begins fast return");npc.get().setNoAi(false);p.setGameMode(GameType.CREATIVE);p.teleportTo(npc.get().getX()+3,301,4.5);});var returnStart=new AtomicReference<Vec3>();server.accept(p->returnStart.set(npc.get().position()));c.waitTicks(70);server.accept(p->{check(npc.get().returningFromCombat&&npc.get().getX()<returnStart.get().x-8&&npc.get().getMoveControl().getSpeedModifier()==1.25,"Actual native quick return moves toward camp at1.25: "+type);});aim(c,npc.get().position().add(0,1,0));c.takeScreenshot(type+"-fast-native-return-after-escape");server.accept(p->{npc.get().discard();p.teleportTo(12.5,301,6.5);});c.waitTicks(25);
            }
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.setHealth(20);var a=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);a.setPos(6.5,301,6.5);CampLivestock.assign(a,camp,new BlockPos(6,301,6));p.level().addFreshEntity(a);cow.set(a);cowId.set(a.getUUID());var b=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);b.setPos(6.5,301,11.5);p.level().addFreshEntity(b);wild.set(b);var mount=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);mount.setPos(8.5,301,2.5);mount.setTamed(true);p.level().addFreshEntity(mount);horse.set(mount);horseId.set(mount.getUUID());a.hurtServer(p.level(),a.damageSources().playerAttack(p),1);b.hurtServer(p.level(),b.damageSources().playerAttack(p),1);mount.hurtServer(p.level(),mount.damageSources().playerAttack(p),1);});c.waitTicks(12);
            server.accept(p->{check(AnimalBrain.get(cow.get()).state()!=AnimalBrain.State.FLEE&&AnimalBrain.get(horse.get()).state()!=AnimalBrain.State.FLEE&&AnimalBrain.get(wild.get()).state()==AnimalBrain.State.FLEE,"Real damage leaves owned/tame animals calm while the wild cow flees");p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.WHEAT));p.inventoryMenu.broadcastChanges();});var start=new AtomicReference<Vec3>();server.accept(p->start.set(cow.get().position()));c.waitTicks(90);server.accept(p->check(cow.get().position().distanceToSqr(start.get())>1&&AnimalBrain.get(cow.get()).state()!=AnimalBrain.State.FLEE&&!cow.get().isNoAi(),"Calm livestock remain mobile and follow real held food after damage"));aim(c,cow.get().position().add(0,1,0));c.takeScreenshot("owned-cow-follows-food-after-damage-wild-cow-flees");
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var a=(Cow)p.level().getEntity(cowId.get());var b=(Horse)p.level().getEntity(horseId.get());check(a!=null&&b!=null&&camp.equals(CampLivestock.owner(a))&&b.isTamed()&&CalmLivestock.applies(a)&&CalmLivestock.applies(b)&&AnimalBrain.get(a).state()!=AnimalBrain.State.FLEE,"Actual disk reopen preserves camp ownership, taming and calm behavior");});c.takeScreenshot("owned-and-tamed-livestock-after-disk-reopen");}
        if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually uses its shader pack");}catch(Exception e){throw new AssertionError(e);}});
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_CALM_PURSUIT271_OK bothCultures=true actualC2SAttack=true beyondOld60=true beyondHome96=true nativeMeleeDamage=true escape97=true quickReturn125=true ownedAndTamedCalm=true wildStillFlees=true foodMovement=true diskReopen=true graphics={}",FabricLoader.getInstance().isModLoaded("iris"));
    }
}
