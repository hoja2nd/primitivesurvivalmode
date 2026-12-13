package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.food.Stews;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;

public final class WaterVillage2853GameTests {
    static void check(GameTestHelper h,boolean b,String why){h.assertTrue(b,why);}
    static ServerPlayer player(GameTestHelper h){return Bread2851GameTests.player(h);}
    static InteractionResult use(ServerPlayer p,BlockPos at,InteractionHand hand){return p.level().getBlockState(at).useItemOn(p.getItemInHand(hand),p.level(),p,hand,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));}
    static List<BlockPos> trough(ServerLevel w,BlockPos at,int length,Direction.Axis axis,LogTroughs.Trough block,int level){
        var d=axis==Direction.Axis.X?Direction.EAST:Direction.SOUTH;var points=new ArrayList<BlockPos>();for(int i=0;i<length;i++){var p=at.relative(d,i);w.setBlock(p,block.defaultBlockState().setValue(LogTroughs.AXIS,axis).setValue(LogTroughs.PART,length==1?LogTroughs.Part.SINGLE:i==0?LogTroughs.Part.LEFT:i==length-1?LogTroughs.Part.RIGHT:LogTroughs.Part.MIDDLE).setValue(LogTroughs.SPAN,length),2);points.add(p);}LogTroughs.water(w,at,level);return points;
    }
    @GameTest public void potsAndBowlsShareAllWoodsSpansAxesAndHandsWithoutDuplicatingWater(GameTestHelper h){
        var w=h.getLevel();var p=player(h);var at=h.absolutePos(new BlockPos(2,170,2));int cases=0;
        for(var block:LogTroughs.BY_LOG.values())for(int span=1;span<=3;span++)for(var axis:List.of(Direction.Axis.X,Direction.Axis.Z))for(var hand:InteractionHand.values()){
            for(var pos:BlockPos.betweenClosed(at.offset(-1,-1,-1),at.offset(4,2,4)))w.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            var points=trough(w,at,span,axis,block,3);p.getInventory().clearContent();p.setItemInHand(hand,new ItemStack(ModItems.FIRED_POT));check(h,use(p,points.getLast(),hand).consumesAction()&&PotBrews.pot(p.getItemInHand(hand))&&PotBrews.content(p.getItemInHand(hand)).stage().equals("water"),"Any part fills one real water pot");check(h,points.stream().allMatch(v->w.getBlockState(v).getValue(LogTroughs.LEVEL)==2),"The connected group loses only one shared level");
            p.setItemInHand(hand,new ItemStack(ModItems.FIRED_BOWL));check(h,use(p,at,hand).consumesAction()&&p.getItemInHand(hand).is(Stews.WATER_BOWL),"The fired bowl also fills from the reserve");check(h,points.stream().allMatch(v->w.getBlockState(v).getValue(LogTroughs.LEVEL)==1),"The bowl uses the same reserve");check(h,use(p,at,hand).consumesAction()&&p.getItemInHand(hand).is(ModItems.FIRED_BOWL),"Water bowl pours back without losing its container");p.setItemInHand(hand,PotBrews.create("water"));check(h,use(p,at,hand).consumesAction()&&p.getItemInHand(hand).is(ModItems.FIRED_POT)&&w.getBlockState(at).getValue(LogTroughs.LEVEL)==3,"Water pot pours back to exactly three levels");cases++;
        }PrimitiveSurvival.LOGGER.info("WATER2853_CONTAINERS cases={} allWoods=true spans3=true axes2=true hands2=true sharedReserve=true",cases);h.succeed();
    }
    @GameTest public void emptyFullStackedAndCreativeContainersPreserveTheirNativeSemantics(GameTestHelper h){
        var w=h.getLevel();var p=player(h);var at=h.absolutePos(new BlockPos(3,180,3));trough(w,at,1,Direction.Axis.X,LogTroughs.BY_LOG.get(Blocks.OAK_LOG),0);
        for(var empty:List.of(ModItems.FIRED_POT,ModItems.FIRED_BOWL)){p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(empty,2));check(h,!use(p,at,InteractionHand.MAIN_HAND).consumesAction()&&p.getMainHandItem().getCount()==2,"Empty reserve never manufactures water or consumes containers");}
        LogTroughs.water(w,at,3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Stews.WATER_BOWL));check(h,!use(p,at,InteractionHand.MAIN_HAND).consumesAction()&&p.getMainHandItem().is(Stews.WATER_BOWL),"Full reserve never consumes poured water");p.setItemInHand(InteractionHand.MAIN_HAND,PotBrews.create("beer"));check(h,!use(p,at,InteractionHand.MAIN_HAND).consumesAction(),"Alcohol is never treated as water");
        p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.FIRED_BOWL,2));use(p,at,InteractionHand.MAIN_HAND);check(h,p.getMainHandItem().is(ModItems.FIRED_BOWL)&&p.getMainHandItem().getCount()==1&&p.getInventory().countItem(Stews.WATER_BOWL)==1,"Stacked bowls use native one-at-a-time filling");
        p.setGameMode(GameType.CREATIVE);p.getAbilities().instabuild=true;p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.FIRED_BOWL,2));use(p,at,InteractionHand.MAIN_HAND);check(h,p.getMainHandItem().getCount()==2&&w.getBlockState(at).getValue(LogTroughs.LEVEL)==1,"Creative containers retain their native stack while water use remains authoritative: count="+p.getMainHandItem().getCount()+" level="+w.getBlockState(at).getValue(LogTroughs.LEVEL)+" infinite="+p.hasInfiniteMaterials());h.succeed();
    }
    @GameTest public void threeNpcKindsClaimOneEmptyGroupAndCancelForPartialWaterOrCombat(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(3,190,3));for(var floor:BlockPos.betweenClosed(at.offset(-7,-1,-7),at.offset(7,-1,7)))w.setBlock(floor,Blocks.STONE.defaultBlockState(),2);
        for(var kind:List.of("tribesman","pale_tribesman","neanderthal")){
            var points=trough(w,at,3,Direction.Axis.X,LogTroughs.BY_LOG.get(Blocks.SPRUCE_LOG),1);var id=UUID.randomUUID();var culture=kind.equals("pale_tribesman")?"pale":kind.equals("neanderthal")?"neanderthal":"woodland";var sites=new CampSites(10,24,0,Map.of("water_trough",points,"pen",List.of(at.east(2).south(3)),"pen_gate",List.of(at.east(2).south(8))),Map.of(),CampSites.Raid.EMPTY);CampLedger.get(w).generated(id,w,at,culture,sites);var camp=CampLedger.get(w).get(id);
            var a=Tribes.TYPES.get(kind).create(w,EntitySpawnReason.COMMAND);a.configure(id,culture,at,false);a.job("resident");a.setPos(Vec3.atBottomCenterOf(at.north(4)));w.addFreshEntity(a);a.setNoAi(false);a.setOnGround(true);
            check(h,!CampWaterCare.work(a,w,camp),"Partly filled reserves never request work: "+kind);LogTroughs.water(w,at,0);check(h,a.getNavigation().moveTo(a.getX()+3,a.getY(),a.getZ(),.9)&&!a.getNavigation().isDone(),"Fixture has an existing stroll path");boolean claimed=CampWaterCare.work(a,w,camp);check(h,!claimed||a.getNavigation().isDone(),"Accepting water work clears the old stroll path before native target-position caching can reuse it");if(claimed)check(h,!PenNavigation.pen(id,camp).horizontal(a.destination.getX()+.5,a.destination.getZ()+.5,0),"Refill uses a reachable point outside the livestock pen");var spot=at.north();var route=a.getNavigation().createPath(spot,0);check(h,claimed&&a.destination!=null&&a.getUUID().equals(CampWaterCare.worker(w,points.getLast())),"Empty group dispatch: kind="+kind+" alive="+a.isAlive()+" noAi="+a.isNoAi()+" stand="+PaleVillageRoutine.standing(w,a,spot)+" path="+(route==null?"null":route.canReach())+" camp="+a.campId().equals(id)+" level="+w.getBlockState(at).getValue(LogTroughs.LEVEL)+" span="+LogTroughs.group(w,at).size());
            var b=Tribes.TYPES.get(kind).create(w,EntitySpawnReason.COMMAND);b.configure(id,culture,at,false);b.setPos(Vec3.atBottomCenterOf(at.south(4)));w.addFreshEntity(b);b.setNoAi(false);b.setOnGround(true);check(h,!CampWaterCare.work(b,w,camp),"A second worker cannot claim another section of the same reserve");
            LogTroughs.water(w,at,1);check(h,!CampWaterCare.work(a,w,camp)&&CampWaterCare.worker(w,at)==null,"A player's partial refill cancels the queued job");LogTroughs.water(w,at,0);a.setTarget(player(h));check(h,!CampWaterCare.work(a,w,camp),"Combat keeps priority over water work");a.setTarget(null);a.setNoAi(true);check(h,!CampWaterCare.work(a,w,camp),"NoAI residents are not dispatched");a.discard();b.discard();
        }h.succeed();
    }
    @GameTest public void geologyPreservesARegisteredFrameButStillTransformsNearbyNaturalRock(GameTestHelper h){
        var w=h.getLevel();var origin=h.absolutePos(new BlockPos(3,120,3));var cp=new ChunkPos(origin.getX()>>4,origin.getZ()>>4);var anchor=new BlockPos(cp.getMinBlockX()+6,120,cp.getMinBlockZ()+6);var sites=new CampSites(10,12,1,Map.of("laboratory",List.of(anchor.south(4)),"laboratory_portal",List.of(anchor)),Map.of(),CampSites.Raid.EMPTY);var points=CampPortalFrames.frame(sites,anchor);check(h,points.size()==14,"Full frame has fourteen cells");
        for(var roof:BlockPos.betweenClosed(new BlockPos(cp.getMinBlockX(),127,cp.getMinBlockZ()),new BlockPos(cp.getMaxBlockX(),127,cp.getMaxBlockZ())))w.setBlock(roof,Blocks.STONE.defaultBlockState(),2);for(var p:points)w.setBlock(p,Geology.ROCKS.get("obsidian").defaultBlockState(),2);
        var id=UUID.randomUUID();CampLedger.get(w).generated(id,w,anchor.south(4),"pale",sites);var protectedPoints=CampClearings.protectedStone(w,cp);check(h,protectedPoints.containsAll(points)&&Geology.host(Geology.ROCKS.get("obsidian").defaultBlockState()),"Placed frame is protected without globally disabling natural obsidian as a geological host");
        var outside=anchor.east(5);var natural=Geology.column(w,w.getChunkSource().getGenerator(),outside.getX(),outside.getZ()).at(outside.getY());var original=Geology.ROCKS.get(natural==GeologyPlan.OBSIDIAN?"granite":"obsidian");w.setBlock(outside,original.defaultBlockState(),2);Heightmap.primeHeightmaps(w.getChunkAt(anchor),EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG));
        new Geology.GeologyFeature().place(w,w.getChunkSource().getGenerator(),RandomSource.create(42),new BlockPos(cp.getMinBlockX(),0,cp.getMinBlockZ()));check(h,points.stream().allMatch(p->w.getBlockState(p).is(Geology.ROCKS.get("obsidian"))),"Real geology and ore passes leave every frame block intact");check(h,!w.getBlockState(outside).is(original),"Nearby natural rock still receives the regional geology pass");h.succeed();
    }
    @GameTest public void rotatedPortalRepairIsOneTimeAndPreservesMissingAndPlayerBlocks(GameTestHelper h){
        var w=h.getLevel();var rotations=new HashSet<Integer>();for(long sample=0;sample<32;sample++){long seed=sample*0x9E3779B97F4A7C15L;
            var plan=new CampPlan(h.absolutePos(new BlockPos(3,210,3)),"pale",seed,false);rotations.add(plan.turns);var sites=plan.sites();var anchor=sites.places().get("laboratory_portal").getFirst();var points=CampPortalFrames.frame(sites,anchor);var expected=plan.blocks().entrySet().stream().filter(e->e.getValue().is(Geology.ROCKS.get("obsidian"))).map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet());check(h,new HashSet<>(points).equals(expected),"Registered anchor reconstructs the exact rotated blueprint");
            for(var p:points)w.setBlock(p,Geology.rock(Geology.column(w,w.getChunkSource().getGenerator(),p.getX(),p.getZ()).at(p.getY())).defaultBlockState(),2);w.setBlock(points.get(0),Blocks.DIAMOND_BLOCK.defaultBlockState(),2);w.setBlock(points.getLast(),Blocks.AIR.defaultBlockState(),2);
            var id=UUID.randomUUID();CampLedger.get(w).generated(id,w,plan.home,"pale",sites);var fixed=CampPortalFrames.repair(w,CampLedger.get(w).get(id));check(h,fixed!=null&&fixed.places().containsKey("portal_frames_checked"),"Repair completes only for loaded registered frame cells");for(int i=1;i<points.size()-1;i++)check(h,w.getBlockState(points.get(i)).is(Geology.ROCKS.get("obsidian")),"Regional stone is restored to obsidian");check(h,w.getBlockState(points.getFirst()).is(Blocks.DIAMOND_BLOCK)&&w.getBlockState(points.getLast()).isAir(),"Player materials and missing frame cells are preserved");CampLedger.get(w).sites(id,fixed);var later=Geology.rock(Geology.column(w,w.getChunkSource().getGenerator(),points.get(1).getX(),points.get(1).getZ()).at(points.get(1).getY()));w.setBlock(points.get(1),later.defaultBlockState(),2);CampPortalFrames.repair(w,CampLedger.get(w).get(id));check(h,w.getBlockState(points.get(1)).is(later),"Later edits are never repeatedly rebuilt");
        }check(h,rotations.size()==4,"All four village rotations are covered");h.succeed();
    }
    @GameTest public void extinguishingActualFireDoesNotAngerButRealPropertyBreaksStillDo(GameTestHelper h){
        var w=h.getLevel();var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));var origin=h.absolutePos(new BlockPos(2,200,2));int index=0;for(var fire:List.of(Blocks.FIRE,Blocks.SOUL_FIRE)){
            var at=origin.east(index++*4);var id=UUID.randomUUID();var plank=at.east(2);CampLedger.get(w).generated(id,w,at,"woodland",new CampSites(10,12,1,Map.of("fixtures",List.of(at,plank)),Map.of(),CampSites.Raid.EMPTY));w.setBlock(at.below(),(fire==Blocks.FIRE?Blocks.NETHERRACK:Blocks.SOUL_SOIL).defaultBlockState(),2);w.setBlock(at,fire.defaultBlockState(),3);check(h,p.gameMode.destroyBlock(at)&&w.getBlockState(at).isAir()&&!CampLedger.get(w).hostile(id,p.getUUID()),"Real player destruction extinguishes fire without a property offence");w.setBlock(plank,Blocks.SPRUCE_PLANKS.defaultBlockState(),2);check(h,p.gameMode.destroyBlock(plank)&&CampLedger.get(w).hostile(id,p.getUUID()),"Actual structural damage still records the original offence");w.setBlock(at,fire.defaultBlockState(),3);p.gameMode.destroyBlock(at);check(h,CampLedger.get(w).hostile(id,p.getUUID()),"Putting out fire never erases unrelated prior hostility");
        }PrimitiveSurvival.LOGGER.info("WATER2853_SERVER_OK fill=true npcClaims3=true geologyProtection=true portalRepair4Rotations=true fireNeutral=true propertyStillProtected=true");h.succeed();
    }
}
