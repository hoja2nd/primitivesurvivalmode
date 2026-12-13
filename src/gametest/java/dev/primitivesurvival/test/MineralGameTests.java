package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

public final class MineralGameTests {
    private static void check(GameTestHelper h,boolean yes,String message){h.assertTrue(yes,Component.literal(message));}
    private static FacilityBlockEntity hearth(GameTestHelper h,int station){
        var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);
        var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,4));return be;
    }
    private static DistillerBlockEntity retort(GameTestHelper h,FacilityBlockEntity hearth){
        h.getLevel().setBlock(hearth.getBlockPos().above(),Distiller.BLOCK.defaultBlockState(),3);
        return (DistillerBlockEntity)h.getLevel().getBlockEntity(hearth.getBlockPos().above());
    }
    private static void ticks(GameTestHelper h,FacilityBlockEntity be,int count){for(int i=0;i<count;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    @GameTest public void everyNativeLeafAndPinePassesPlayersAndMobsWithoutSuffocation(GameTestHelper h){
        var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));var p=player(h);
        for(var leaf:BuiltInRegistries.BLOCK.getTagOrEmpty(BlockTags.LEAVES)){
            var state=leaf.value().defaultBlockState();world.setBlock(at,state,2);
            check(h,state.getCollisionShape(world,at).isEmpty()&&state.getCollisionShape(world,at,CollisionContext.of(p)).isEmpty(),"Every tagged leaf has empty cached and entity collision: "+leaf);
            check(h,!state.isSuffocating(world,at)&&!state.isCollisionShapeFullBlock(world,at),"Leaves never suffocate or support entities");
            p.setPos(at.getX()+.5,at.getY(),at.getZ()+.5);check(h,!p.isInWall(),"Player's head inside leaves is not in a suffocating wall");
            check(h,state.isPathfindable(PathComputationType.LAND),"Leaf paths remain passable");
        }
        for(var type:List.of(EntityTypes.COW,EntityTypes.PIG,EntityTypes.ZOMBIE,EntityTypes.SPIDER,EntityTypes.BEE,EntityTypes.VILLAGER)){
            var entity=type.create(world,EntitySpawnReason.COMMAND);check(h,entity!=null,"Mob fixture exists");
            for(int x=0;x<4;x++)for(int y=0;y<4;y++)world.setBlock(at.offset(x,y,0),Pines.LEAVES.defaultBlockState(),2);
            entity.setPos(at.getX()-.5,at.getY(),at.getZ()+.5);entity.move(MoverType.SELF,new Vec3(3,0,0));
            check(h,entity.getX()>at.getX()+2&&!entity.isInWall(),"Actual mob movement traverses pine leaves: "+type);
        }
        p.setPos(at.getX()-.5,at.getY(),at.getZ()+.5);p.move(MoverType.SELF,new Vec3(3,0,0));check(h,p.getX()>at.getX()+2&&!p.isInWall(),"Actual survival player crosses the same leaves");
        h.succeed();
    }
    @GameTest public void leafRustleIsOneNativeGrassStepAndStationaryLeavesAreSilent(GameTestHelper h){
        var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));var sounds=new ArrayList<SoundEvent>();
        var cow=new Cow(EntityTypes.COW,world){@Override public void playSound(SoundEvent sound,float volume,float pitch){sounds.add(sound);}};
        cow.setPos(at.getX()+.5,at.getY(),at.getZ()+.5);world.setBlock(at,Blocks.OAK_LEAVES.defaultBlockState(),2);
        for(var ground:List.of(Blocks.STONE,Blocks.GRASS_BLOCK)){
            sounds.clear();((dev.primitivesurvival.test.mixin.LeavesStepAccess)cow).primitive$step(at.below(),ground.defaultBlockState());
            check(h,sounds.size()==1&&sounds.getFirst()==SoundType.GRASS.getStepSound(),"Leaves substitute exactly one grass footstep, including grass ground priority");
        }
        sounds.clear();cow.baseTick();check(h,sounds.isEmpty(),"Standing in foliage emits no periodic rustle");
        world.setBlock(at,Blocks.AIR.defaultBlockState(),2);((dev.primitivesurvival.test.mixin.LeavesStepAccess)cow).primitive$step(at.below(),Blocks.STONE.defaultBlockState());
        check(h,sounds.size()==1&&sounds.getFirst()!=SoundType.GRASS.getStepSound(),"Leaving foliage restores the cow's original species-specific step");h.succeed();
    }
    @GameTest public void mineralsMineAsRealMaterialsAndOnlyRoughGems(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(1,2,1));p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.IRON_HAMMER));
        for(var name:List.of("cassiterite","galena","sphalerite","halite","cinnabar","ruby","sapphire","garnet","opal","quartz")){
            var state=Geology.ORES.get(name+(name.equals("quartz")?"_vein":"_ore")).defaultBlockState();
            boolean gem=List.of("ruby","sapphire","garnet","opal").contains(name);
            Item expected=name.equals("quartz")?Items.QUARTZ:Minerals.ITEMS.get((gem?"rough_":"")+name);
            var drops=Block.getDrops(state,h.getLevel(),at,null,p,p.getMainHandItem());
            check(h,SurvivalRules.canBreak(p,state)&&p.getMainHandItem().isCorrectToolForDrops(state)&&drops.getFirst().is(expected)&&(name.equals("halite")?drops.size()==1&&drops.getFirst().getCount()>=4&&drops.getFirst().getCount()<=9:drops.size()==2&&drops.getLast().getCount()==1),"Hammer yields halite powder alone or another mineral plus one host pebble: "+name);
            if(gem)check(h,RecipeCatalog.all().values().stream().noneMatch(row->row.getAsJsonObject("result").get("item").getAsString().equals("primitive_survival:"+name)),"Cut gems have no crafting route before faceting tools");
        }
        check(h,!BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse("primitive_survival:quartz")),"Quartz is the vanilla item, not a duplicate resource");h.succeed();
    }
    @GameTest public void mercuryRequiresBottleAndDistillerAndCommitsOnlyAtCompletion(GameTestHelper h){
        var be=hearth(h,Facilities.LARGE);be.setItem(4,new ItemStack(Minerals.CINNABAR,2));be.selected="primitive_survival:distill_mercury";ticks(h,be,250);
        check(h,be.getItem(4).getCount()==2&&be.getItem(9).isEmpty(),"Cinnabar cannot cook without an attached retort");
        var retort=retort(h,be);ticks(h,be,250);check(h,be.getItem(4).getCount()==2&&retort.getItem(1).isEmpty(),"Mercury cannot cook without an empty glass bottle");
        retort.setItem(0,new ItemStack(Items.GLASS_BOTTLE,2));ticks(h,be,239);
        check(h,retort.getItem(1).isEmpty()&&retort.getItem(0).getCount()==2,"Bottles and ore remain intact before final heating tick");ticks(h,be,1);
        check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==1&&retort.getItem(0).getCount()==1&&retort.getItem(1).is(Minerals.MERCURY_BOTTLE),"One ore and bottle become one contained mercury output in the retort");
        retort.setItem(1,new ItemStack(Minerals.ZINC_NUGGET,64));ticks(h,be,250);check(h,be.getItem(4).getCount()==1&&retort.getItem(0).getCount()==1,"Blocked output consumes neither ore nor bottle");
        check(h,retort.canPlaceItem(0,new ItemStack(Items.GLASS_BOTTLE))&&!retort.canPlaceItem(0,new ItemStack(Minerals.CINNABAR))&&!retort.canPlaceItem(1,new ItemStack(Items.GLASS_BOTTLE)),"Bottle-only input and extraction-only output are enforced");h.succeed();
    }
    @GameTest public void zincCondensesAboveAndNineNuggetsMeltWithoutRetort(GameTestHelper h){
        var be=hearth(h,Facilities.LARGE);var retort=retort(h,be);be.setItem(4,new ItemStack(Minerals.SPHALERITE,9));be.selected="primitive_survival:distill_zinc";
        ticks(h,be,240*9);check(h,retort.getItem(1).is(Minerals.ZINC_NUGGET)&&retort.getItem(1).getCount()==9&&be.getItem(9).isEmpty(),"Nine sphalerite batches condense as nine zinc nuggets, with no bottles");
        h.getLevel().removeBlock(be.getBlockPos().above(),false);be.progress=0;be.selected="primitive_survival:zinc_ingot";
        for(int i=0;i<8;i++)be.setItem(i,new ItemStack(Minerals.ZINC_NUGGET));ticks(h,be,240);check(h,be.getItem(9).isEmpty(),"Eight nuggets are insufficient");be.setItem(8,new ItemStack(Minerals.ZINC_NUGGET));ticks(h,be,240);
        check(h,be.getItem(9).is(Minerals.ZINC_INGOT)&&be.distiller()==null,"Nine occupied grid cells yield one zinc ingot without a distiller");h.succeed();
    }
    @GameTest public void limestoneAndSandstoneNeedHammerProcessingAndBottleUsesSlotsFourSixEight(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(Geology.ROCKS.get("limestone")));
        String powder="primitive_survival:limestone_powder";HandCrafting.select(p,powder);
        check(h,!HandCrafting.craft(p,powder,1,Map.of()).startsWith("crafted"),"Limestone cannot be powdered without a hammer");
        p.getInventory().setItem(1,new ItemStack(ModItems.GRANITE_PEBBLE));HandCrafting.select(p,powder);check(h,HandCrafting.craft(p,powder,1,Map.of()).equals("crafted:1"),"One limestone plus one server-owned hammer use produces powder");
        p.getInventory().setItem(2,new ItemStack(Items.SAND,3));p.getInventory().setItem(3,new ItemStack(Minerals.ASH));HandCrafting.select(p,"primitive_survival:glass_batch");
        check(h,HandCrafting.craft(p,"primitive_survival:glass_batch",1,Map.of()).equals("crafted:1"),"Three sand, one ash, one powder handcraft three glass batch units");
        var be=hearth(h,Facilities.LARGE);be.selected="primitive_survival:glass_bottles";for(int slot:new int[]{0,2,4})be.setItem(slot,new ItemStack(Minerals.GLASS_BATCH));ticks(h,be,240);check(h,be.getItem(9).isEmpty(),"Wrong bottle pattern does not heat");
        for(int i=0;i<9;i++)be.setItem(i,ItemStack.EMPTY);for(int slot:new int[]{3,5,7})be.setItem(slot,new ItemStack(Minerals.GLASS_BATCH));ticks(h,be,240);
        check(h,be.getItem(9).is(Items.GLASS_BOTTLE)&&be.getItem(9).getCount()==3,"Raw glass in one-based 4/6/8 yields three vanilla bottles");
        var fine=Geology.ORES.get("fine_sandstone");var drops=Block.getDrops(fine.defaultBlockState(),h.getLevel(),be.getBlockPos(),null,p,new ItemStack(ModItems.IRON_HAMMER));
        check(h,drops.size()==1&&drops.getFirst().is(ModItems.SANDSTONE_PEBBLE),"Hammer fragments fine sandstone into a sandstone pebble");
        var pickDrops=Block.getDrops(fine.defaultBlockState(),h.getLevel(),be.getBlockPos(),null,p,new ItemStack(Items.IRON_PICKAXE));
        check(h,pickDrops.size()==1&&pickDrops.getFirst().is(fine.asItem()),"Pickaxe preserves the fine sandstone needed for a whetstone");
        p.getInventory().setItem(4,new ItemStack(fine));HandCrafting.select(p,"primitive_survival:whetstone");check(h,HandCrafting.craft(p,"primitive_survival:whetstone",1,Map.of()).equals("crafted:1"),"A separate hammer processing operation makes the whetstone");h.succeed();
    }
    @GameTest public void mixedSolidFuelsLeaveAshOnlyAfterBurnoutAndMergeInOneSlot(GameTestHelper h){
        var be=hearth(h,Facilities.LARGE);be.setItem(11,new ItemStack(ModItems.SMALL_BRANCH));be.setItem(12,new ItemStack(ModItems.BRANCH));
        ticks(h,be,50);check(h,be.burn==1&&java.util.stream.IntStream.range(10,20).noneMatch(i->be.getItem(i).is(Minerals.ASH)),"No ash before the last burning tick");ticks(h,be,1);
        check(h,be.getItem(11).is(Minerals.ASH)&&be.getItem(11).getCount()==1&&be.burn==100,"First fuel leaves ash then the next solid fuel ignites");ticks(h,be,100);
        check(h,be.getItem(11).getCount()==2&&java.util.stream.IntStream.range(10,20).filter(i->be.getItem(i).is(Minerals.ASH)).count()==1,"Different solid fuels merge residue into the same fuel slot");
        check(h,!be.fuel(be.getItem(11))&&be.emberSlot()==10,"Ash cannot burn or replace the live ember");h.succeed();
    }
    @GameTest public void retortAndBurningFuelSurviveSaveAndOverflowAshDropsWithoutStalling(GameTestHelper h){
        var be=hearth(h,Facilities.SMALL);for(int i=11;i<15;i++)be.setItem(i,new ItemStack(ModItems.SMALL_BRANCH,64));ticks(h,be,51);
        var dropped=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(be.getBlockPos()).inflate(2)).stream().filter(e->e.getItem().is(Minerals.ASH)).mapToInt(e->e.getItem().getCount()).sum();
        check(h,be.pendingAsh()==0&&be.burn==50&&be.getItem(11).getCount()==62&&dropped==1,"Full fuel slots eject one real ash item and immediately ignite the next fuel");
        var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(FacilityBlockEntity)BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),saved,h.getLevel().registryAccess());loaded.setLevel(h.getLevel());
        loaded.setItem(14,ItemStack.EMPTY);ticks(h,loaded,49);check(h,loaded.getItem(14).isEmpty(),"Reload preserves the outstanding burn without premature ash");ticks(h,loaded,1);check(h,loaded.getItem(14).is(Minerals.ASH)&&loaded.getItem(14).getCount()==1&&loaded.burn>0,"Reloaded fuel deposits one ash at burnout and continues burning");
        loaded.setItem(14,new ItemStack(Minerals.ASH,64));ticks(h,loaded,50);
        var overflow=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(be.getBlockPos()).inflate(2)).stream().filter(e->e.getItem().is(Minerals.ASH)).mapToInt(e->e.getItem().getCount()).sum();
        check(h,loaded.getItem(14).getCount()==64&&overflow==2&&loaded.burn>0,"A full ash pile also ejects overflow and never stalls the next fuel");
        var large=hearth(h,Facilities.LARGE);var retort=retort(h,large);retort.setItem(0,new ItemStack(Items.GLASS_BOTTLE,3));retort.setItem(1,new ItemStack(Minerals.MERCURY_BOTTLE,2));
        var copy=(DistillerBlockEntity)BlockEntity.loadStatic(retort.getBlockPos(),retort.getBlockState(),retort.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
        check(h,copy.getItem(0).getCount()==3&&copy.getItem(1).is(Minerals.MERCURY_BOTTLE)&&copy.getItem(1).getCount()==2,"Both distiller slots persist without converting bottles or duplicating output");
        check(h,!Distiller.supported(h.getLevel(),large.getBlockPos().offset(2,1,0))&&Distiller.supported(h.getLevel(),retort.getBlockPos()),"Only the large hearth directly below supplies support");h.succeed();
    }
    @GameTest public void removingLargeHearthDropsRetortAndItsContentsOnce(GameTestHelper h){
        var be=hearth(h,Facilities.LARGE);var retort=retort(h,be);retort.setItem(0,new ItemStack(Items.GLASS_BOTTLE,3));retort.setItem(1,new ItemStack(Minerals.MERCURY_BOTTLE,2));
        check(h,java.util.Arrays.equals(retort.getSlotsForFace(Direction.DOWN),new int[]{1})&&java.util.Arrays.equals(retort.getSlotsForFace(Direction.UP),new int[]{0}),"Hopper faces route bottles in and metal out");
        check(h,!retort.canTakeItemThroughFace(0,retort.getItem(0),Direction.DOWN)&&retort.canTakeItemThroughFace(1,retort.getItem(1),Direction.DOWN),"Automation cannot drain the reserved empty bottles through output");
        h.getLevel().destroyBlock(be.getBlockPos(),true);check(h,h.getLevel().getBlockEntity(retort.getBlockPos())==null,"Retort cannot remain floating after removal of its heat source");
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(be.getBlockPos()).inflate(4));
        check(h,drops.stream().filter(e->e.getItem().is(Distiller.BLOCK.asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"One mounted retort drops exactly once");
        check(h,drops.stream().filter(e->e.getItem().is(Items.GLASS_BOTTLE)).mapToInt(e->e.getItem().getCount()).sum()==3&&drops.stream().filter(e->e.getItem().is(Minerals.MERCURY_BOTTLE)).mapToInt(e->e.getItem().getCount()).sum()==2,"All retort bottles and output survive support removal without duplication");h.succeed();
    }
}
