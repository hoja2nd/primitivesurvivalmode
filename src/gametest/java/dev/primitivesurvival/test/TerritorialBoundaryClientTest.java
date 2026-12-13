package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Real territorial focus/rotation with bears crossing the warning boundary and competing for attention. */
public final class TerritorialBoundaryClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    private static WildAnimal spawn(ServerPlayer p,String species,double z){var a=Wildlife.TYPES.get(species).create(p.level(),EntitySpawnReason.COMMAND);a.setPos(.5,301,z);a.setPersistenceRequired();if(species.equals("bear"))a.setNoAi(true);p.level().addFreshEntity(a);return a;}
    @Override public void runTest(ClientGameTestContext c){
        boolean audit=Boolean.getBoolean("primitive.pursuitAudit");
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Aurochs bear warning boundary");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.NORMAL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            var aurochs=new AtomicReference<WildAnimal>();var bear=new AtomicReference<WildAnimal>();var other=new AtomicReference<WildAnimal>();
            server.accept(p->{p.setGameMode(GameType.SPECTATOR);p.teleportTo(10,310,18);for(int x=-18;x<=18;x++)for(int z=-35;z<=35;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);aurochs.set(spawn(p,"aurochs",.5));bear.set(spawn(p,"bear",25.3));});
            int[] changes={0},lostWarning={0};var prior=new AtomicReference<AnimalBrain.State>();
            for(int t=0;t<200;t++){int tick=t;server.accept(p->{var a=aurochs.get();double d=tick<40?24.8:(tick/10)%2==0?24.8:25.2;bear.get().setPos(a.getX(),301,a.getZ()+d);var b=AnimalBrain.get(a);if(b!=null&&tick>=40){if(prior.get()!=null&&prior.get()!=b.state())changes[0]++;prior.set(b.state());if(b.state()!=AnimalBrain.State.WARN)lostWarning[0]++;}});c.waitTicks(1);}
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_TERRITORIAL_BOUNDARY_AUDIT stateChanges={} nonWarningTicks={} auditOnly={}",changes[0],lostWarning[0],audit);
            if(!audit)check(changes[0]==0&&lostWarning[0]==0,"Warning remains stable across repeated 24.8/25.2-block bear movement");
            c.getInput().lookAt(new BlockPos(0,302,0));c.takeScreenshot("aurochs-bear-warning-boundary");
            server.accept(p->{aurochs.get().discard();bear.get().discard();aurochs.set(spawn(p,"aurochs",.5));bear.set(spawn(p,"bear",24.4));other.set(spawn(p,"bear",-23.6));});c.waitTicks(30);
            var target=new AtomicReference<UUID>();server.accept(p->target.set(AnimalBrain.get(aurochs.get()).focus().getUUID()));int[] switches={0};
            for(int t=0;t<120;t++){int tick=t;server.accept(p->{var a=aurochs.get();boolean front=(tick/20)%2==0;bear.get().setPos(a.getX(),301,a.getZ()+(front?23.7:24.1));other.get().setPos(a.getX(),301,a.getZ()-(front?24.1:23.7));var focus=AnimalBrain.get(a).focus();if(focus!=null&&!focus.getUUID().equals(target.get())){switches[0]++;target.set(focus.getUUID());}});c.waitTicks(1);}
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_TERRITORIAL_FOCUS_AUDIT switches={} auditOnly={}",switches[0],audit);
            if(!audit)check(switches[0]==0,"Two similarly distant nonattacking bears never cause repeated opposite focus turns");
            server.accept(p->{var a=aurochs.get();other.get().setPos(a.getX(),301,a.getZ()-12);});c.waitTicks(25);
            server.accept(p->check(AnimalBrain.get(aurochs.get()).state()==AnimalBrain.State.ATTACK&&aurochs.get().getTarget()==other.get(),"An immediate twelve-block threat still overrides the retained warning target"));c.waitTicks(100);
            server.accept(p->check(other.get().getHealth()<other.get().getMaxHealth(),"Aurochs actually reaches and damages the intruding bear"));c.takeScreenshot("aurochs-actually-attacks-intruding-bear");
            server.accept(p->{aurochs.get().discard();bear.get().discard();other.get().discard();aurochs.set(spawn(p,"aurochs",.5));bear.set(spawn(p,"bear",25.3));});c.waitTicks(30);
            server.accept(p->{var a=aurochs.get();bear.get().setPos(a.getX(),301,a.getZ()+31);});c.waitTicks(3);
            server.accept(p->check(AnimalBrain.get(aurochs.get()).state()==AnimalBrain.State.ROAM,"Bear beyond the release margin restores ordinary behavior"));
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_TERRITORIAL_BOUNDARY_CLIENT_OK stableWarning=true retainedFocus=true urgentThreatStillAttacked=true release=true auditOnly={}",audit);
    }
}
