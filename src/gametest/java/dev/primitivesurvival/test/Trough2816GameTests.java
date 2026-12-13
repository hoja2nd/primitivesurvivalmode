package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.PotBrews;
import dev.primitivesurvival.world.LogTroughs;
import dev.primitivesurvival.world.LogTroughs.Part;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
public final class Trough2816GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static BlockPos at(GameTestHelper h){return h.absolutePos(new BlockPos(3,150,3));}
    public static LogTroughs.Trough oak(){return LogTroughs.BY_LOG.get(Blocks.OAK_LOG);}
    private static BlockHitResult hit(BlockPos p){return new BlockHitResult(Vec3.atCenterOf(p),Direction.UP,p,false);}
    private static InteractionResult use(ServerPlayer p,BlockPos at){var w=p.level();return w.getBlockState(at).useItemOn(p.getMainHandItem(),w,p,InteractionHand.MAIN_HAND,hit(at));}
    @GameTest public void everyRegisteredHorizontalLogCanBeCarvedWithMetalAxeAndAnyHammer(GameTestHelper h){
        var w=h.getLevel();var p=Molar2812GameTests.player(h);var at=at(h);p.setPos(Vec3.atBottomCenterOf(at.north(2)));int total=0;
        for(var source:BuiltInRegistries.BLOCK)if(source.defaultBlockState().is(BlockTags.LOGS)&&source.defaultBlockState().hasProperty(RotatedPillarBlock.AXIS))check(h,LogTroughs.BY_LOG.containsKey(source),"Every current registered tagged log is accepted: "+BuiltInRegistries.BLOCK.getKey(source));
        for(var row:LogTroughs.BY_LOG.entrySet())for(var axis:List.of(Direction.Axis.X,Direction.Axis.Z)){
            p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));p.getInventory().setItem(1,new ItemStack(ModItems.STONE_HAMMER));w.setBlock(at,row.getKey().defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis),3);check(h,LogTroughs.carve(p,w,InteractionHand.MAIN_HAND,hit(at)).consumesAction()&&w.getBlockState(at).is(row.getValue())&&w.getBlockState(at).getValue(LogTroughs.AXIS)==axis,"Metal axe and a non-held stone hammer carve the original wood on either horizontal axis");check(h,p.getMainHandItem().getDamageValue()==1&&ToolWear.damage(p.getInventory().getItem(1))==1,"Both actual tools wear exactly once");total++;
        }check(h,total==114,"All57 current wood forms were tested on both horizontal axes");h.succeed();
    }
    @GameTest public void verticalLogsMissingHammerAndStoneAxesNeverCreateFreeTroughs(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var at=at(h);var w=h.getLevel();p.setPos(Vec3.atBottomCenterOf(at.north(2)));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));p.getInventory().setItem(1,new ItemStack(ModItems.STONE_HAMMER));w.setBlock(at,Blocks.OAK_LOG.defaultBlockState(),3);check(h,LogTroughs.carve(p,w,InteractionHand.MAIN_HAND,hit(at))==InteractionResult.PASS&&w.getBlockState(at).is(Blocks.OAK_LOG),"Vertical logs retain their original behavior");w.setBlock(at,Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X),3);p.getInventory().setItem(1,ItemStack.EMPTY);check(h,LogTroughs.carve(p,w,InteractionHand.MAIN_HAND,hit(at))==InteractionResult.FAIL&&w.getBlockState(at).is(Blocks.OAK_LOG)&&p.getMainHandItem().getDamageValue()==0,"Missing hammer rejects without spending or modifying anything");p.getInventory().setItem(1,new ItemStack(ModItems.STONE_HAMMER));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.OBSIDIAN_AXE));check(h,LogTroughs.carve(p,w,InteractionHand.MAIN_HAND,hit(at))==InteractionResult.PASS&&w.getBlockState(at).is(Blocks.OAK_LOG),"Non-metal axes do not carve troughs");h.succeed();
    }
    @GameTest public void connectedTwoAndThreeSectionsShareOneThreeLevelWaterReserve(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var w=h.getLevel();var at=at(h);w.setBlock(at,oak().defaultBlockState(),3);w.setBlock(at.east(),LogTroughs.BY_LOG.get(Blocks.BIRCH_LOG).defaultBlockState(),3);check(h,LogTroughs.group(w,at).size()==2&&w.getBlockState(at).getValue(LogTroughs.PART)==Part.LEFT&&w.getBlockState(at.east()).getValue(LogTroughs.PART)==Part.RIGHT,"Two different horizontal woods join with the internal end walls removed");w.setBlock(at.east(2),oak().defaultBlockState(),3);check(h,LogTroughs.group(w,at).size()==3&&w.getBlockState(at.east()).getValue(LogTroughs.PART)==Part.MIDDLE,"A third section extends the same open trough");
        for(int level=1;level<=3;level++){p.setItemInHand(InteractionHand.MAIN_HAND,PotBrews.create("water"));check(h,use(p,at.east(level%3)).consumesAction()&&p.getMainHandItem().is(ModItems.FIRED_POT),"Each real water pot returns one empty fired pot");for(var point:LogTroughs.group(w,at))check(h,w.getBlockState(point).getValue(LogTroughs.LEVEL)==level,"All connected sections synchronize to the same shared water level");}
        p.setItemInHand(InteractionHand.MAIN_HAND,PotBrews.create("water"));check(h,!use(p,at).consumesAction()&&PotBrews.pot(p.getMainHandItem()),"A three-section trough is full after three pours, not nine");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.FIRED_POT));use(p,at.east(2));check(h,PotBrews.pot(p.getMainHandItem())&&w.getBlockState(at).getValue(LogTroughs.LEVEL)==2,"Taking water from the far end reduces the common reserve exactly once");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));use(p,at);check(h,p.getMainHandItem().is(Items.BUCKET)&&w.getBlockState(at.east(2)).getValue(LogTroughs.LEVEL)==3,"Native bucket fills the same three-level reserve");h.succeed();
    }
    @GameTest public void breakingMiddlePartitionsWaterWithoutDuplicationAndItemsRemainDry(GameTestHelper h){
        var w=h.getLevel();var at=at(h);for(int i=0;i<3;i++)w.setBlock(at.east(i),oak().defaultBlockState(),3);LogTroughs.water(w,at,3);w.setBlock(at.east(),Blocks.AIR.defaultBlockState(),3);check(h,w.getBlockState(at).getValue(LogTroughs.PART)==Part.SINGLE&&w.getBlockState(at.east(2)).getValue(LogTroughs.PART)==Part.SINGLE&&w.getBlockState(at).getValue(LogTroughs.LEVEL)+w.getBlockState(at.east(2)).getValue(LogTroughs.LEVEL)==3,"Removing the middle partitions the original water instead of giving both halves three levels");w.setBlock(at.east(),oak().defaultBlockState(),3);check(h,LogTroughs.group(w,at).size()==3&&w.getBlockState(at).getValue(LogTroughs.LEVEL)==3,"Rejoining conserves the common reserve");var drops=Block.getDrops(w.getBlockState(at),w,at,null);check(h,drops.size()==1&&drops.getFirst().is(oak().asItem())&&!drops.getFirst().has(net.minecraft.core.component.DataComponents.BLOCK_STATE),"A mined section returns one dry wood-specific trough item");h.succeed();
    }
    @GameTest public void placedItemUsesOnlyHorizontalEndGrainAxesAndWaterSavesInNativeBlockStates(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var w=h.getLevel();var at=at(h);w.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);for(float yaw:List.of(0F,90F,180F,270F)){p.setYRot(yaw);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(oak().asItem()));var state=oak().getStateForPlacement(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atCenterOf(at.below()),Direction.UP,at.below(),false)));check(h,state.getValue(LogTroughs.AXIS)!=Direction.Axis.Y,"Every item placement leaves the end grain on a side");}var value=oak().defaultBlockState().setValue(LogTroughs.AXIS,Direction.Axis.Z).setValue(LogTroughs.LEVEL,3);var ops=w.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);var nbt=net.minecraft.world.level.block.state.BlockState.CODEC.encodeStart(ops,value).getOrThrow();check(h,net.minecraft.world.level.block.state.BlockState.CODEC.parse(ops,nbt).getOrThrow().equals(value),"Wood, horizontal axis and full water level round-trip the native state codec");h.succeed();
    }
    @GameTest public void campTroughIsFullThreeWideParallelLowerThanFenceAndHasAccessibleFront(GameTestHelper h){
        var turns=new HashSet<Integer>();for(String culture:List.of("woodland","river","steppe","arid"))for(int i=0;i<16;i++){var plan=Pen2814GameTests.plan(new BlockPos(0,100,0),culture,i*0x9e3779b97f4a7c15L);turns.add(plan.turns);var points=plan.sites().places().get("water_trough");check(h,points.size()==3&&points.stream().map(BlockPos::getY).distinct().count()==1,"Every new pen has three level sections");for(int x=12;x<=14;x++){var flat=plan.at(x,0,-3);var point=new BlockPos(flat.getX(),points.getFirst().getY(),flat.getZ());var s=plan.blocks().get(point);check(h,s.getBlock() instanceof LogTroughs.Trough&&s.getValue(LogTroughs.LEVEL)==3&&point.getY()==plan.at(x,0,-5).getY()-1,"Each filled trough section lies one below the adjacent fence baseline, away from the center and fence column");for(int z=-2;z<=0;z++){var f=plan.flatAt(x,0,z);check(h,plan.blocks().getOrDefault(new BlockPos(f.getX(),point.getY()+1,f.getZ()),Blocks.AIR.defaultBlockState()).isAir(),"The entire three-block-deep approach is at or below the trough rim");}}check(h,plan.blocks().values().stream().noneMatch(s->s.is(Blocks.WATER_CAULDRON)),"New livestock pens replace their cauldron with the shared trough");}check(h,turns.size()==4,"All pen rotations and cultures exercise the same accessible trough placement");h.succeed();
    }

    @GameTest public void regionalWoodMatchesBiomeAndPersistsInStructurePiece(GameTestHelper h){
        var rows=Map.of("birch_forest",Blocks.BIRCH_LOG,"dark_forest",Blocks.DARK_OAK_LOG,"jungle",Blocks.JUNGLE_LOG,"savanna",Blocks.ACACIA_LOG,"cherry_grove",Blocks.CHERRY_LOG,"mangrove_swamp",Blocks.MANGROVE_LOG,"snowy_taiga",Blocks.SPRUCE_LOG,"plains",Blocks.OAK_LOG);
        for(var e:rows.entrySet()){check(h,LogTroughs.regionalWood(e.getKey(),"woodland")==e.getValue(),"Trough material follows the actual biome: "+e.getKey());var plan=new CampPlan(new BlockPos(0,100,0),"woodland",42,false,Map.of(),true,e.getValue());for(var at:plan.sites().places().get("water_trough"))check(h,((LogTroughs.Trough)plan.blocks().get(at).getBlock()).source==e.getValue(),"Every section uses the selected regional wood");var context=net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(h.getLevel());var saved=new CampPiece(plan).createTag(context);var loaded=new CampPiece(context,saved).plan();check(h,loaded.troughWood==e.getValue()&&loaded.blocks().equals(plan.blocks()),"Native structure piece save/load retains the regional wood and exact plan");}h.succeed();
    }
}
