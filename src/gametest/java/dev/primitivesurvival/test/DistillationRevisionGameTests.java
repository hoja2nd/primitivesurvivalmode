package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.world.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.brewing.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
public final class DistillationRevisionGameTests {
 private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
 @GameTest public void everyLooseStoneAndBranchDropsExactlyOnceOnSupportRemoval(GameTestHelper h){
  var blocks=List.of(SurfaceResources.STONE,SurfaceResources.CHERT,SurfaceResources.GRANITE,SurfaceResources.QUARTZITE,SurfaceResources.SHALE,SurfaceResources.HORNFELS,SurfaceResources.BASALT,SurfaceResources.LIMESTONE,SurfaceResources.SANDSTONE,SurfaceResources.OBSIDIAN,SurfaceResources.SMALL_BRANCH,SurfaceResources.MEDIUM_BRANCH,SurfaceResources.LARGE_BRANCH);
  var at=h.absolutePos(new BlockPos(2,3,2));for(var block:blocks){h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2)).forEach(ItemEntity::discard);h.getLevel().setBlock(at.below(),Blocks.DIRT.defaultBlockState(),3);h.getLevel().setBlock(at,block.defaultBlockState(),3);h.getLevel().destroyBlock(at.below(),false);check(h,h.getLevel().getBlockState(at).isAir(),"Support removal immediately removes loose resource "+block);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(2));check(h,drops.stream().mapToInt(e->e.getItem().getCount()).sum()==1,"Exactly one drop for "+block+" actual="+drops.stream().map(e->e.getItem().toString()).toList());}h.succeed();
 }
 @GameTest public void stillSnapshotTracksActualBottleProgressCompletionAndNativeSave(GameTestHelper h){
  var pos=h.absolutePos(new BlockPos(1,3,1));h.getLevel().setBlock(pos.below(),Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);h.getLevel().setBlock(pos,Brewing.STILL.defaultBlockState(),3);var be=(BrewingBlockEntity)h.getLevel().getBlockEntity(pos);var fire=(FacilityBlockEntity)h.getLevel().getBlockEntity(pos.below());fire.burn=10000;be.pour(PotBrews.create("beer"));be.setItem(BrewingBlockEntity.GLASS,new ItemStack(Items.GLASS_BOTTLE));
  for(int i=0;i<be.distillTicks()/2;i++)BrewingBlockEntity.tick(h.getLevel(),pos,be.getBlockState(),be);
  check(h,be.view.bottle()&&be.view.running()&&be.view.progress()==be.distillTicks()/2&&be.getBlockState().getValue(DistillationView.BOTTLE),"Half-full visible receiving bottle uses actual recipe progress");
  var loaded=(BrewingBlockEntity)BlockEntity.loadStatic(pos,be.getBlockState(),be.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());loaded.setLevel(h.getLevel());check(h,loaded.distillProgress==be.distillProgress&&loaded.view.equals(be.view),"Native encoding preserves tank, ingredients and animation snapshot");
  for(int i=be.distillProgress;i<be.distillTicks();i++)BrewingBlockEntity.tick(h.getLevel(),pos,be.getBlockState(),be);
  check(h,be.getItem(11).isEmpty()&&be.getItem(9).is(BrewingItems.SPIRIT)&&be.view.progress()==be.view.duration(),"One bottle becomes one spirit and visible full receiver");h.succeed();
 }
 @GameTest public void retortBottleAndLiquidFollowActualLargeHearthRecipe(GameTestHelper h){
  var pos=h.absolutePos(new BlockPos(1,3,1));h.getLevel().setBlock(pos.below(),Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);h.getLevel().setBlock(pos,Distiller.BLOCK.defaultBlockState(),3);var be=(DistillerBlockEntity)h.getLevel().getBlockEntity(pos);var fire=(FacilityBlockEntity)h.getLevel().getBlockEntity(pos.below());fire.selected="primitive_survival:distill_mercury";fire.setItem(4,new ItemStack(Minerals.CINNABAR));fire.burn=10000;be.setItem(0,new ItemStack(Items.GLASS_BOTTLE));
  for(int i=0;i<120;i++)FacilityBlockEntity.tick(h.getLevel(),fire.getBlockPos(),fire.getBlockState(),fire);DistillerBlockEntity.tick(h.getLevel(),pos,be.getBlockState(),be);check(h,be.view.bottle()&&be.view.running()&&be.view.progress()==120&&be.view.color()==DistillationView.MERCURY,"Mercury color/fill follows real furnace progress");
  for(int i=0;i<120;i++)FacilityBlockEntity.tick(h.getLevel(),fire.getBlockPos(),fire.getBlockState(),fire);DistillerBlockEntity.tick(h.getLevel(),pos,be.getBlockState(),be);check(h,be.getItem(0).isEmpty()&&be.getItem(1).is(Minerals.MERCURY_BOTTLE)&&be.view.progress()==be.view.duration(),"Original atomically consumed mercury recipe and full receiver");be.setItem(1,ItemStack.EMPTY);DistillerBlockEntity.tick(h.getLevel(),pos,be.getBlockState(),be);check(h,!be.view.bottle()&&!be.getBlockState().getValue(DistillationView.BOTTLE),"Removing the last bottle clears the receiver model");h.succeed();
 }
}
