package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.world.*;
import dev.primitivesurvival.brewing.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;

public final class CampNature2841GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    static void soil(GameTestHelper h,BlockPos at,int radius){for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){h.getLevel().setBlock(at.offset(x,-1,z),Blocks.DIRT.defaultBlockState(),2);for(int y=0;y<26;y++)h.getLevel().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}}
    static void camp(GameTestHelper h,BlockPos at,int radius){var id=UUID.randomUUID();CampLedger.get(h.getLevel()).generated(id,h.getLevel(),at.south(4),"pale",new CampSites(8,radius,1,Map.of("fire",List.of(at.south(2))),Map.of(),CampSites.Raid.EMPTY));}
    @GameTest public void vinesClearInsideCampRoomsAndStillSpreadOutside(GameTestHelper h){
        var world=h.getLevel();
        var room=h.absolutePos(new BlockPos(1,240,1));
        var plan=new CampPlan(room,"woodland",42,false);
        var house=plan.buildings.getFirst();
        check(h,plan.indoors(plan.buildingAt(house,0,3,0))&&!plan.indoors(plan.buildingAt(house,0,6,0))
            &&!plan.indoors(plan.buildingAt(house,0,0,4)),"The actual blueprint includes the space below the roof and excludes the yard");
        CampLedger.get(world).generated(UUID.randomUUID(),world,room,"woodland",
            new CampSites(8,22,1,Map.of("home",List.of(room)),Map.of(),CampSites.Raid.EMPTY));
        var vine=Blocks.VINE.defaultBlockState().setValue(VineBlock.NORTH,true);
        var outside=room.east(5);
        for(var pos:List.of(room, outside)){
            for(int y=0;y<4;y++){
                world.setBlockAndUpdate(pos.above(y),Blocks.AIR.defaultBlockState());
                world.setBlockAndUpdate(pos.above(y).north(),Blocks.JUNGLE_LOG.defaultBlockState());
            }
            world.setBlockAndUpdate(pos.above(3),vine);
        }
        world.setBlockAndUpdate(room,vine);
        vine.randomTick(world,room,RandomSource.create(7));
        check(h,world.isEmptyBlock(room),"Existing vines clear inside a recorded room");
        check(h,CampClearings.indoors(world,room.above(2))&&!CampClearings.indoors(world,outside.above(2)),"The two growth destinations are on opposite sides of the room boundary");
        long seed=java.util.stream.LongStream.range(0,4096).map(value->value*7919).filter(value->{
            var random=RandomSource.create(value);
            if(random.nextInt(4)!=0||Direction.getRandom(random)!=Direction.DOWN)return false;
            for(var direction:Direction.Plane.HORIZONTAL){
                boolean copy=random.nextBoolean();
                if(direction==Direction.NORTH)return copy;
            }
            return false;
        }).findFirst().orElseThrow();
        boolean spread=world.getGameRules().get(GameRules.SPREAD_VINES);
        try{
            world.getGameRules().set(GameRules.SPREAD_VINES,true,world.getServer());
            vine.randomTick(world,room.above(3),RandomSource.create(seed));
            vine.randomTick(world,outside.above(3),RandomSource.create(seed));
        }finally{
            world.getGameRules().set(GameRules.SPREAD_VINES,spread,world.getServer());
        }
        check(h,world.isEmptyBlock(room.above(2)),"Actual downward growth cannot enter the room");
        check(h,world.getBlockState(outside.above(2)).is(Blocks.VINE),"The same downward growth reaches the outside control block");
        h.succeed();
    }
    @GameTest public void nativeAndAllModTreesAndForestRockRejectVillageButOrdinaryOutsideTreesRemain(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,130,2));soil(h,at,4);camp(h,at,6);var gen=w.getChunkSource().getGenerator();var registry=w.registryAccess().lookupOrThrow(Registries.FEATURE);
        for(var key:List.of(TreeFeatures.OAK,TreeFeatures.FALLEN_OAK_TREE,MiscOverworldFeatures.FOREST_ROCK))check(h,!registry.getOrThrow(key).value().place(w,gen,RandomSource.create(42),at),"Actual native tree/fallen-tree/mossy-rock feature is rejected in the camp");
        check(h,!new Pines.PineFeature().place(w,gen,RandomSource.create(42),at)&&!Yews.grow(w,at,RandomSource.create(42)),"Pine and giant yew also obey the clearing");for(String kind:List.of("tea","coca","willow"))check(h,!HerbTrees.grow(w,at,RandomSource.create(42),kind),"Herbal tree is rejected: "+kind);
        var outside=at.east(64);soil(h,outside,7);check(h,registry.getOrThrow(TreeFeatures.OAK).value().place(w,gen,RandomSource.create(42),outside),"Ordinary native oak still really grows outside the protected village");
        var rockAt=outside.south(20);soil(h,rockAt,5);check(h,registry.getOrThrow(MiscOverworldFeatures.FOREST_ROCK).value().place(w,gen,RandomSource.create(42),rockAt),"Actual forest rocks remain available outside settlements");
        check(h,CampClearings.blocked(w,at.east(8),3)&&!CampClearings.blocked(w,at.east(10),3),"A complete pine canopy is excluded before it crosses the edge; the first non-overlapping root remains allowed");
        check(h,!CampClearings.blocked(w,at.below(32),16),"Underground generation below the village is unchanged");h.succeed();
    }
    @GameTest public void nativeAndModSaplingGrowthRestoresTheRealSaplingInVillage(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,180,2));soil(h,at,3);camp(h,at,6);
        for(var block:List.of(Blocks.OAK_SAPLING,Pines.SAPLING,Yews.SAPLING,HerbPlants.TEA,HerbPlants.COCA,HerbPlants.WILLOW_SAPLING)){
            var sapling=(SaplingBlock)block;var state=sapling.defaultBlockState().setValue(SaplingBlock.STAGE,1);w.setBlock(at,state,3);sapling.advanceTree(w,at,state,RandomSource.create(123));check(h,w.getBlockState(at).equals(state),"Native grower restores the same staged sapling after rejecting village growth: "+block);
        }h.succeed();
    }
    @GameTest public void newPieceClearsOnlyItsNewChunkAndNeverDeletesInstalledArchitectureOrLaterBlocks(GameTestHelper h){
        var w=h.getLevel();var home=h.absolutePos(new BlockPos(2,240,2));var plan=new CampPlan(home,"woodland",42,false);var chunk=new ChunkPos(home.getX()>>4,home.getZ()>>4);var box=new BoundingBox(chunk.getMinBlockX(),w.getMinY(),chunk.getMinBlockZ(),chunk.getMaxBlockX(),w.getMaxY()-1,chunk.getMaxBlockZ());
        var holes=new ArrayList<BlockPos>();for(var p:BlockPos.betweenClosed(home.offset(-7,0,-7),home.offset(7,0,7)))if(box.isInside(p)&&!plan.blocks().containsKey(p)&&!plan.blocks().containsKey(p.above()))holes.add(p.immutable());check(h,holes.size()>=4,"Controlled unplanned yard spots exist");
        var log=holes.get(0);var moss=holes.get(1);var stone=holes.get(2);var leaves=log.above();w.setBlock(log,Blocks.SPRUCE_LOG.defaultBlockState(),2);w.setBlock(leaves,Blocks.SPRUCE_LEAVES.defaultBlockState(),2);w.setBlock(moss,Blocks.MOSSY_COBBLESTONE.defaultBlockState(),2);w.setBlock(stone,Blocks.STONE.defaultBlockState(),2);var outside=new BlockPos(chunk.getMaxBlockX()+1,home.getY(),home.getZ());w.setBlock(outside,Blocks.SPRUCE_LOG.defaultBlockState(),2);
        var piece=new CampPiece(plan);piece.postProcess(w,w.structureManager(),w.getChunkSource().getGenerator(),RandomSource.create(42),box,chunk,home);
        check(h,w.getBlockState(log).isAir()&&w.getBlockState(leaves).isAir()&&w.getBlockState(moss).isAir(),"Existing natural log/leaves/mossy boulder in this new piece are cleared");check(h,w.getBlockState(stone).is(Blocks.STONE)&&w.getBlockState(outside).is(Blocks.SPRUCE_LOG),"Ordinary terrain and the adjacent chunk remain exact");
        check(h,plan.blocks().entrySet().stream().filter(e->box.isInside(e.getKey())&&e.getValue().is(net.minecraft.tags.BlockTags.LOGS)).allMatch(e->w.getBlockState(e.getKey()).equals(e.getValue())),"All newly installed wooden house members remain intact");
        w.setBlock(log,Blocks.SPRUCE_LOG.defaultBlockState(),2);piece.postProcess(w,w.structureManager(),w.getChunkSource().getGenerator(),RandomSource.create(42),box,chunk,home);check(h,w.getBlockState(log).is(Blocks.SPRUCE_LOG),"A repeated piece callback never runs a destructive tree ticker");
        var context=StructurePieceSerializationContext.fromLevel(w);var tag=piece.createTag(context);tag.remove("ClearNaturalObstacles");tag.remove("Placed");var old=new CampPiece(context,tag);old.postProcess(w,w.structureManager(),w.getChunkSource().getGenerator(),RandomSource.create(42),box,chunk,home);check(h,w.getBlockState(log).is(Blocks.SPRUCE_LOG),"An old saved piece without the new flag never retroactively clears its village");h.succeed();
    }
    @GameTest public void realStructureStartProtectsVillageBeforeMarkerOrLedgerExists(GameTestHelper h){
        var w=h.getLevel();var home=h.absolutePos(new BlockPos(2,290,2));soil(h,home,3);var plan=new CampPlan(home,"pale",83,false);var structure=w.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Identifier.parse("primitive_survival:settlement"));var chunk=w.getChunkAt(home);var previous=chunk.getStartForStructure(structure);chunk.setStartForStructure(structure,new StructureStart(structure,chunk.getPos(),0,new PiecesContainer(List.of(new CampPiece(plan)))));
        try{check(h,!w.getBlockState(plan.marker()).is(CampStandard.BLOCK)&&CampClearings.blocked(w,home,0),"Actual native saved start geometry is consulted before a physical standard exists");var feature=w.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(MiscOverworldFeatures.FOREST_ROCK).value();check(h,!feature.place(w,w.getChunkSource().getGenerator(),RandomSource.create(42),home),"Forest-rock placement uses actual start protection before resident AI");}finally{chunk.setStartForStructure(structure,previous==null?StructureStart.INVALID_START:previous);}h.succeed();
    }
}
