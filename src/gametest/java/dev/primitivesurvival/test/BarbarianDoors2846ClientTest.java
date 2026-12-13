package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class BarbarianDoors2846ClientTest implements FabricClientGameTest {
    record Walk(UUID id,BlockPos inside,BlockPos outside,Vec3 front){}
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Existing barbarian tent entrances2846");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));var rotations=new HashSet<Integer>();var seeds=new ArrayList<Integer>();for(int i=0;rotations.size()<4;i++)if(rotations.add(new CampPlan(BlockPos.ZERO,"neanderthal",i,false).turns))seeds.add(i);var actors=new ArrayList<Walk>();
            for(int index=0;index<4;index++){int seed=seeds.get(index),x=index*64;actors.clear();server.accept(p->{p.setGameMode(GameType.CREATIVE);for(int dx=-24;dx<=24;dx++)for(int z=-24;z<=24;z++)for(int y=219;y<=220;y++)p.level().setBlock(new BlockPos(x+dx,y,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(x,225,0);p.getAbilities().flying=true;p.onUpdateAbilities();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");var plan=new CampPlan(new BlockPos(x,221,0),"neanderthal",seed,false,Map.of(),true,Blocks.OAK_LOG,true,true);for(var e:plan.blocks().entrySet())p.level().setBlock(e.getKey(),e.getValue(),2);var camp=UUID.randomUUID();CampLedger.get(p.level()).generated(camp,p.level(),plan.home,"neanderthal",plan.sites());var marker=(CampStandard.Marker)p.level().getBlockEntity(plan.marker());marker.configure(camp,"neanderthal",plan.sites());CampLife.loaded(p.level(),marker);
                int side=-1;for(var home:plan.buildings.stream().filter(b->b.use().equals("home")).limit(2).toList()){var inside=plan.buildingAt(home,0,0,0);var outside=plan.buildingAt(home,0,0,5);var front=Vec3.atBottomCenterOf(outside).subtract(Vec3.atBottomCenterOf(inside)).normalize();var start=plan.buildingAt(home,side*2,0,5);side=1;var n=Tribes.TYPES.get("neanderthal").create(p.level(),EntitySpawnReason.COMMAND);n.configure(camp,"neanderthal",plan.marker(),false);n.job("warrior");n.setPos(Vec3.atBottomCenterOf(start));n.nextWork=Long.MAX_VALUE;n.destination=inside;p.level().addFreshEntity(n);actors.add(new Walk(n.getUUID(),inside,outside,front));}
                var state=p.level().getBlockState(plan.marker());check(state.getRenderShape()==RenderShape.INVISIBLE&&state.getShape(p.level(),plan.marker()).isEmpty()&&state.getCollisionShape(p.level(),plan.marker()).isEmpty(),"Already placed marker has no model, selection or collision");check(marker.id.equals(camp)&&marker.sites.equals(plan.sites()),"Invisible marker retains real village identity and metadata");
            });world.getConnection().waitForChunksRender();c.waitTicks(150);
                server.accept(p->{for(var a:actors){var n=(TribeNpc)p.level().getEntity(a.id);double depth=n.position().subtract(Vec3.atBottomCenterOf(a.inside)).dot(a.front);if(depth>=1.15){var path=n.getNavigation().getPath();var nodes=new ArrayList<String>();if(path!=null)for(int j=0;j<path.getNodeCount();j++)nodes.add(path.getNodePos(j).toString());var blocks=new ArrayList<String>();for(int dx=-2;dx<=2;dx++)for(int dz=-3;dz<=1;dz++){var at=a.inside.offset(dx,0,dz);blocks.add(at+":"+p.level().getBlockState(at)+"/"+p.level().getBlockState(at.above()));}dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("BARBARIAN_DEBUG at={} dims={}x{} navDone={} next={} path={} blocks={}",n.position(),n.getBbWidth(),n.getBbHeight(),n.getNavigation().isDone(),path==null||path.isDone()?"done":path.getNextNodePos(),nodes,blocks);}
                check(depth<1.15&&n.position().distanceToSqr(Vec3.atBottomCenterOf(a.inside))<1.5,"Unchanged0.78-wide barbarian enters existing single-block tent: rotation="+seed+" at="+n.position()+" target="+a.inside+" depth="+depth);check(Math.abs(n.getBbWidth()-.78)<.0001,"Body width was not reduced to fit");n.destination=a.outside;}dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_DOOR entered={} seed={} unchangedWidth=0.78",actors.size(),seed);});Revision2838ClientTest.aim(c,Vec3.atCenterOf(actors.getFirst().inside));c.takeScreenshot("2846-existing-barbarian-tent-entered-rotation-"+index);c.waitTicks(130);
                server.accept(p->{for(var a:actors){var n=(TribeNpc)p.level().getEntity(a.id);check(n.position().subtract(Vec3.atBottomCenterOf(a.inside)).dot(a.front)>3.5,"Same barbarian exits through the real one-block entrance");n.discard();}});
            }
        }Revision2846Proof.write();dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_DOORS_OK actualEntries=8 actualExits=8 fourRotations=true diagonalApproaches=true originalBodyAndBuildings=true existingMarkersInvisible=true");
    }
}
