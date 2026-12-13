package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

/** Real Normal structure/decoration order; no manual placement of the tested settlement. */
public final class CampNature2841ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static int scan(net.minecraft.server.level.ServerLevel w,CampPlan p){
        int logs=0;for(int x=-p.radius;x<=p.radius;x++)for(int z=-p.radius;z<=p.radius;z++)for(int y=-12;y<=64&&p.home.getY()+y<w.getMaxY();y++){
            var at=p.home.offset(x,y,z);var state=w.getBlockState(at);
            if(state.is(BlockTags.LOGS)){check(state.equals(p.blocks().get(at)),"Every remaining interior log belongs to the actual village blueprint: "+at+" "+state);logs++;}
            check(!state.is(BlockTags.LEAVES)&&!state.is(Blocks.MOSSY_COBBLESTONE)&&!state.is(dev.primitivesurvival.world.Yews.BRANCHES),"No natural canopy, mossy boulder or fallen yew branch inside the actual new camp: "+at);
        }check(logs>0,"The real houses retain their structural timber");return logs;
    }
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->System.setProperty("primitive.skipAppearanceScreen","true"));var plan=new AtomicReference<CampPlan>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Natural village clearing QA2841");ui.setAllowCommands(true);ui.setGenerateStructures(true);}).create()){
            var candidates=new java.util.ArrayList<ChunkPos>();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();var placement=new net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement(16,6,net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType.LINEAR,51807302);for(int ring=0;ring<=6;ring++)for(int x=-ring;x<=ring;x++)for(int z=-ring;z<=ring;z++)if(Math.max(Math.abs(x),Math.abs(z))==ring)candidates.add(placement.getPotentialStructureChunk(p.level().getSeed(),x*16,z*16));PrimitiveSurvival.LOGGER.info("REVISION2841_NATURE_CANDIDATES seed={} structures={} candidateCount={}",p.level().getSeed(),s.getWorldGenSettings().options().generateStructures(),candidates.size());});
            int scanned=0;for(var candidate:candidates){scanned++;world.getServer().runOnServer(s->{var w=world.getConnection().getServerPlayer().level();var chunk=w.getChunk(candidate.x(),candidate.z());var piece=chunk.getAllStarts().values().stream().flatMap(start->start.getPieces().stream()).filter(CampPiece.class::isInstance).map(CampPiece.class::cast).findFirst().orElse(null);if(piece!=null&&(piece.plan().culture.equals("woodland")||piece.plan().culture.equals("pale")))plan.set(piece.plan());});if(plan.get()!=null)break;if(scanned%10==0)PrimitiveSurvival.LOGGER.info("REVISION2841_NATURE_SCANNED {}",scanned);}
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(plan.get()!=null,"A real Normal settlement start exists at an actual current random-spread candidate");var q=plan.get();for(int x=(q.home.getX()-q.radius-32)>>4;x<=(q.home.getX()+q.radius+32)>>4;x++)for(int z=(q.home.getZ()-q.radius-32)>>4;z<=(q.home.getZ()+q.radius+32)>>4;z++)p.level().getChunk(x,z);
                int timber=scan(p.level(),q);int outside=0;for(int x=-q.radius-32;x<=q.radius+32;x++)for(int z=-q.radius-32;z<=q.radius+32;z++)if(Math.max(Math.abs(x),Math.abs(z))>q.radius+16){int bx=q.home.getX()+x,bz=q.home.getZ()+z;int top=p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,bx,bz);for(int y=Math.max(p.level().getMinY(),top-12);y<=Math.min(p.level().getMaxY()-1,top+12);y++)if(p.level().getBlockState(new BlockPos(bx,y,bz)).is(BlockTags.LEAVES))outside++;}
                PrimitiveSurvival.LOGGER.info("REVISION2841_NATURAL_SCAN culture={} home={} structuralLogs={} outsideLeaves={}",q.culture,q.home,timber,outside);
                check(outside>0,"The naturally generated forest still exists outside the local clearing");p.teleportTo(q.home.getX()+q.radius+12,q.home.getY()+31,q.home.getZ()+q.radius+12);s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");PrimitiveSurvival.LOGGER.info("REVISION2841_NATURAL_CLEARING culture={} home={} radius={} structuralLogs={} outsideLeaves={}",q.culture,q.home,q.radius,timber,outside);
            });world.getConnection().waitForChunksRender();c.waitTicks(15);Revision2838ClientTest.aim(c,Vec3.atCenterOf(plan.get().home).add(0,2,0));c.takeScreenshot("2841-natural-village-clear-interior-surrounding-forest");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var q=plan.get();var at=q.home.offset(6,0,6);p.level().setBlock(at.below(),Blocks.DIRT.defaultBlockState(),3);var state=Blocks.OAK_SAPLING.defaultBlockState().setValue(SaplingBlock.STAGE,1);p.level().setBlock(at,state,3);((SaplingBlock)Blocks.OAK_SAPLING).advanceTree(p.level(),at,state,RandomSource.create(42));check(p.level().getBlockState(at).equals(state),"Actual native sapling growth cannot refill the settlement and restores the real sapling");});save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(12);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();scan(p.level(),plan.get());check(p.level().getBlockState(plan.get().marker()).is(CampStandard.BLOCK),"Actual cleared structure and its identity survive disk reopen");});Revision2838ClientTest.aim(c,Vec3.atCenterOf(plan.get().home));c.takeScreenshot("2841-disk-reopen-natural-clearing");
        }
        Revision2841Proof.write();PrimitiveSurvival.LOGGER.info("REVISION2841_NATURE_CLIENT_OK actualNormalSettlement=true treeAndBoulderFree=true structuralTimberPreserved=true outsideForestPreserved=true realDiskReopen=true");
    }
}
