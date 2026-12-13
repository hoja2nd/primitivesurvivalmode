package dev.primitivesurvival.test;

import dev.primitivesurvival.tribes.CampLivestock;
import dev.primitivesurvival.tribes.CampPiece;
import dev.primitivesurvival.tribes.CampPlan;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Village2861ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String details){
        if(!ok)throw new AssertionError(details);
    }

    static void place(ServerLevel level,CampPiece piece){
        var bounds=piece.getBoundingBox();
        for(int x=bounds.minX()>>4;x<=bounds.maxX()>>4;x++)for(int z=bounds.minZ()>>4;z<=bounds.maxZ()>>4;z++){
            var chunk=new ChunkPos(x,z);
            var box=new BoundingBox(chunk.getMinBlockX(),bounds.minY(),chunk.getMinBlockZ(),chunk.getMaxBlockX(),bounds.maxY(),chunk.getMaxBlockZ());
            piece.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),RandomSource.create(2861),box,chunk,piece.plan().home);
        }
    }

    private static void view(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,Vec3 pos,Vec3 target){
        server.accept(p->p.teleportTo(pos.x,pos.y,pos.z));
        c.waitFor(mc->mc.player.position().distanceToSqr(pos)<.01);
        Revision2838ClientTest.aim(c,target);
        c.waitTicks(10);
    }

    @Override public void runTest(ClientGameTestContext c){
        var river=new CampPlan(new BlockPos(0,100,0),"river",2861,false);
        var pale=new CampPlan(new BlockPos(64,100,0),"pale",2861,false);
        var palePen=pale.sites().first("pen",pale.home);
        var penBounds=new AABB(palePen).inflate(8,3,8);
        var goatId=new UUID[1];
        var campId=new UUID[1];
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{
            ui.setName("Village roofs and owned goats");
            ui.setSeed("2861");
            ui.setAllowCommands(true);
        }).create()){
            save=world.getWorldSave();
            Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            String mode=FabricLoader.getInstance().isModLoaded("iris")?"bliss":"native";
            if(mode.equals("bliss"))Palette2858ClientTest.shader(c,Trough2854ClientTest.BLISS);
            server.accept(p->{
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying=true;
                p.onUpdateAbilities();
                var level=p.level();
                var commandSource=p.createCommandSourceStack().withSuppressedOutput();
                level.getServer().getCommands().performPrefixedCommand(commandSource,"time set noon");
                level.getServer().getCommands().performPrefixedCommand(commandSource,"weather clear");
                for(int x=-25;x<=89;x++)for(int z=-25;z<=25;z++){
                    level.setBlock(new BlockPos(x,river.home.getY()-1,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                }
                var riverPiece=new CampPiece(river);
                var palePiece=new CampPiece(pale);
                var serialization=StructurePieceSerializationContext.fromLevel(level);
                var tag=palePiece.createTag(serialization);
                tag.putInt("ArchitectureVersion",10);
                var old=new CampPiece(serialization,tag).plan();
                check(pale.animals==old.animals+1,"One goat is added to the original livestock count");
                for(int i=0;i<old.animals;i++)check(old.animal(i).equals(pale.animal(i)),"Original animals keep their spawn positions");
                place(level,riverPiece);
                place(level,palePiece);
                place(level,new CampPiece(serialization,palePiece.createTag(serialization)));
                campId[0]=palePiece.id(level);
                var herd=level.getEntitiesOfClass(Animal.class,penBounds,a->campId[0].equals(CampLivestock.owner(a)));
                var goats=herd.stream().filter(Goat.class::isInstance).toList();
                check(herd.size()==pale.animals&&goats.size()==1,"Native placement and retry produce the original herd plus one owned goat");
                check(herd.stream().filter(a->a.getType()==EntityTypes.COW).count()==(old.animals+1)/2
                    &&herd.stream().filter(a->a.getType()==EntityTypes.PIG).count()==old.animals/2,"The original cows and pigs still spawn");
                check(level.getEntitiesOfClass(Goat.class,new AABB(river.home).inflate(27),a->riverPiece.id(level).equals(CampLivestock.owner(a))).isEmpty(),"Only pale villages get a livestock goat");
                var goat=goats.getFirst();
                check(goat.blockPosition().equals(pale.animal(pale.animals-1))&&goat.isPersistenceRequired(),"Goat starts inside the pen using persistent livestock ownership");
                goatId[0]=goat.getUUID();
            });
            var house=river.buildings.getFirst();
            var door=river.buildingAt(house,0,0,3);
            var front=river.blocks().get(door).getValue(DoorBlock.FACING);
            var right=front.getCounterClockWise();
            var outside=Vec3.atBottomCenterOf(door).add(.5*right.getStepX()+1.7*front.getStepX(),5.75,.5*right.getStepZ()+1.7*front.getStepZ());
            var roof=Vec3.atBottomCenterOf(river.buildingAt(house,0,4,2)).add(.5*right.getStepX(),0,.5*right.getStepZ());
            c.runOnClient(mc->mc.options.fov().set(110));
            view(c,server,outside,roof);
            world.getConnection().waitForChunksRender();
            Revision2838ClientTest.aim(c,roof);
            c.waitTicks(20);
            c.takeScreenshot("2861-"+mode+"-river-roof");
            c.runOnClient(mc->mc.options.fov().set(80));
            var approach=Vec3.atBottomCenterOf(palePen).add(0,6,-8);
            var penCentre=Vec3.atCenterOf(palePen);
            view(c,server,approach,penCentre);
            world.getConnection().waitForChunksRender();
            c.waitFor(mc->mc.level.getEntitiesOfClass(Goat.class,penBounds).stream().anyMatch(a->a.getUUID().equals(goatId[0])));
            Revision2838ClientTest.aim(c,penCentre);
            c.waitTicks(20);
            c.takeScreenshot("2861-"+mode+"-pale-goat-pen");
        }
        try(var world=save.open()){
            c.waitFor(mc->mc.level.getEntitiesOfClass(Goat.class,penBounds).stream().anyMatch(a->a.getUUID().equals(goatId[0])));
            world.getServer().runOnServer(s->{
                var goat=s.overworld().getEntity(goatId[0]);
                check(goat instanceof Goat&&campId[0].equals(CampLivestock.owner(goat)),"The same native goat and its camp ownership survive disk reopen");
            });
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("VILLAGE2861_CLIENT_OK riverRoof=true paleGoat=true oldLivestock=true pieceRetry=true diskReopen=true");
    }
}
