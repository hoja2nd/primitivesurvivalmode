package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;

/** Real new Normal chunks, no calls to the feature's test placement helper. */
public final class Beta1WorldgenClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    @Override public void runTest(net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext c){
        TestWorldSave save;var sites=new ArrayList<BlockPos>();var camps=new LinkedHashMap<UUID,BlockPos>();var culture=new LinkedHashMap<UUID,String>();var dead=new AtomicReference<UUID>();var destroyed=new AtomicReference<UUID>();var scanned=new AtomicInteger();var slopedPen=new AtomicBoolean();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Beta1 actual Normal camp generation");ui.setSeed("42");ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setGenerateStructures(true);ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();int spacing=TribeData.get().spacing();
                var placement=new net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement(16,6,net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType.LINEAR,51807302);
                for(int rx=-5;rx<=5;rx++)for(int rz=-5;rz<=5;rz++){var at=placement.getPotentialStructureChunk(p.level().getSeed(),rx*16,rz*16);sites.add(new BlockPos(at.x(),0,at.z()));}

            });
            for(var at:sites){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var chunk=p.level().getChunk(at.getX(),at.getZ());scanned.incrementAndGet();int x=chunk.getPos().getMinBlockX()+8,z=chunk.getPos().getMinBlockZ()+8;var generated=chunk.getAllStarts().values().stream().flatMap(start->start.getPieces().stream()).filter(CampPiece.class::isInstance).map(CampPiece.class::cast).findFirst().orElse(null);var marker=generated==null?new BlockPos(x,0,z):generated.plan().marker();if(generated!=null){var bb=generated.getBoundingBox();for(int cx=bb.minX()>>4;cx<=bb.maxX()>>4;cx++)for(int cz=bb.minZ()>>4;cz<=bb.maxZ()>>4;cz++)p.level().getChunk(cx,cz);}
                    if(p.level().getBlockState(marker).is(CampStandard.BLOCK)){
                        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)p.level().getChunk(at.getX()+dx,at.getZ()+dz);var be=(CampStandard.Marker)p.level().getBlockEntity(marker);check(be!=null&&be.id!=null,"Natural generation saves a real camp identity");check(!camps.containsKey(be.id),"Independent candidate camps have distinct IDs");camps.put(be.id,marker);culture.put(be.id,be.culture);
                        PrimitiveSurvival.LOGGER.info("BETA1_NATURAL_CAMP id={} culture={} at={}",be.id,be.culture,marker);
                        if(!generated.plan().barbarian){var plan=generated.plan();int top=plan.sites().places().get("pen_gate").getFirst().getY(),stacked=0;for(int px=10;px<=18;px++)for(int pz=-5;pz<=5;pz++)if(px==10||px==18||pz==-5||pz==5){var base=plan.at(px,0,pz);var fence=p.level().getBlockState(new BlockPos(base.getX(),top,base.getZ()));check(fence.is(net.minecraft.world.level.block.Blocks.OAK_FENCE)||fence.is(net.minecraft.world.level.block.Blocks.OAK_FENCE_GATE),"Actual generated pen perimeter shares one top height");if(top>base.getY())stacked++;}slopedPen.set(slopedPen.get()||stacked>0);PrimitiveSurvival.LOGGER.info("NATURAL_PEN_LEVEL_TOP y={} stackedColumns={}",top,stacked);}
                    }
                    else {int y=p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);PrimitiveSurvival.LOGGER.info("BETA1_CANDIDATE_REJECTED at={} surface={} ground={} biome={}",at,y,p.level().getBlockState(new BlockPos(x,y-1,z)),p.level().getBiome(new BlockPos(x,y,z)).unwrapKey());}
                });c.waitTicks(1);if(camps.size()>=5&&culture.values().contains("woodland")&&culture.values().contains("neanderthal")&&slopedPen.get())break;
            }
            check(camps.size()>=5&&culture.values().contains("woodland")&&culture.values().contains("neanderthal")&&slopedPen.get(),"Five actual natural camps include woodland, barbarian and a naturally sloped stacked pen");
            for(var e:camps.entrySet()){
                var id=e.getKey();var at=e.getValue();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(at.getX()+.5,at.getY()+5,at.getZ()+10.5);});c.waitTicks(55);c.getInput().lookAt(180,25);c.waitTicks(3);c.takeScreenshot("natural-camp-"+culture.get(id));
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(at.getX()+.5,at.getY()+29,at.getZ()+33.5);});c.getInput().lookAt(180,42);c.waitTicks(8);c.takeScreenshot("natural-camp-overview-"+culture.get(id));
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var ledger=CampLedger.get(p.level());var record=ledger.get(id);check(record!=null&&record.home().equals(at)&&record.members().size()>=(record.culture().equals("neanderthal")?4:8)&&record.members().size()<=(record.culture().equals("neanderthal")?8:12)&&record.sites().version()>=1,"The complete expanded native structure registers bounded members and real facilities");
                    for(var n:p.level().getEntitiesOfClass(TribeNpc.class,new AABB(at).inflate(24),v->v.campId().equals(id)))check(n.culture().equals(culture.get(id))&&!n.legacy(),"Generated members have correct culture and new type");
                });
            }
            var first=camps.entrySet().iterator().next();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var at=first.getValue();p.teleportTo(at.getX()+.5,at.getY()+2,at.getZ()+5.5);});c.waitTicks(30);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var id=first.getKey();var at=first.getValue();p.teleportTo(at.getX()+.5,at.getY()+2,at.getZ()+5.5);
                var members=p.level().getEntitiesOfClass(TribeNpc.class,new AABB(at).inflate(24),n->n.campId().equals(id));check(!members.isEmpty(),"Natural member exists before death");var n=members.getFirst();dead.set(n.getUUID());n.hurtServer(p.level(),n.damageSources().playerAttack(p),1000);p.level().removeBlock(at,false);destroyed.set(id);check(CampLedger.get(p.level()).get(id).destroyed(),"Breaking naturally generated standard destroys only its camp");
            });c.waitTicks(22);save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(12);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var record=CampLedger.get(p.level()).get(destroyed.get());check(record!=null&&record.destroyed()&&Boolean.FALSE.equals(record.members().get(dead.get().toString()))&&p.level().getEntity(dead.get())==null,"Destroyed natural camp and dead member survive actual disk reopen without respawning");});c.takeScreenshot("destroyed-natural-camp-stays-destroyed-after-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_BETA1_WORLDGEN_OK actualNormalCandidates={} naturalCamps={} cultures={} boundedMembers=true nativeStructure=true death=true destruction=true diskReopen=true",scanned.get(),camps.size(),culture.values());
    }
}
