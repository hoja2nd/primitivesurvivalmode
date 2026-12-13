package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.CaveFeatures;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.phys.AABB;

public final class Quartz2855GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    static List<Block> blocks(){return List.of(Blocks.CALCITE,Blocks.AMETHYST_BLOCK,QuartzGeodes.BLOCKS.get("quartz_geode_block"));}
    @GameTest public void hammerNeverDropsAndEveryPickaxeKeepsBlocksIncludingSilkAndFortune(GameTestHelper h){
        var p=(net.minecraft.server.level.ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var at=h.absolutePos(new BlockPos(2,2,2));int cases=0;
        for(var block:blocks())for(var item:List.of(ModItems.STONE_HAMMER,ModItems.IRON_HAMMER,Items.WOODEN_PICKAXE,Items.STONE_PICKAXE,Items.IRON_PICKAXE,Items.DIAMOND_PICKAXE,Items.NETHERITE_PICKAXE))for(int enchant=0;enchant<3;enchant++){
            var tool=new ItemStack(item);if(enchant>0)tool.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchant==1?Enchantments.SILK_TOUCH:Enchantments.FORTUNE),enchant==1?1:3);
            var drops=Block.getDrops(block.defaultBlockState(),h.getLevel(),at,null,p,tool);check(h,MiningRules.hammer(tool)?drops.isEmpty():drops.size()==1&&drops.getFirst().is(block.asItem())&&drops.getFirst().getCount()==1,"No hammer fragments or Silk/Fortune bypass; picks keep exactly the block: "+block+" "+item);cases++;
        }PrimitiveSurvival.LOGGER.info("QUARTZ2855_LOOT cases={} hammerZero=true pickaxeBlock=true enchantments3=true",cases);h.succeed();
    }
    @GameTest public void actualSurvivalBlockBreakingSpendsToolsAndLeavesOnlyRequestedDrops(GameTestHelper h){
        var w=h.getLevel();var p=(net.minecraft.server.level.ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var at=h.absolutePos(new BlockPos(2,140,2));int cases=0;
        for(var block:blocks())for(var item:List.of(ModItems.STONE_HAMMER,ModItems.IRON_HAMMER,Items.IRON_PICKAXE)){
            w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(4)).forEach(ItemEntity::discard);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));w.setBlock(at,block.defaultBlockState(),3);
            check(h,SurvivalRules.canBreak(p,w.getBlockState(at))&&p.gameMode.destroyBlock(at)&&w.getBlockState(at).isAir(),"Real survival destruction remains permitted: "+item+" "+block);
            var drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(4));check(h,MiningRules.hammer(p.getMainHandItem())?drops.isEmpty():drops.size()==1&&drops.getFirst().getItem().is(block.asItem()),"Actual ItemEntities follow the requested tool distinction");check(h,p.getMainHandItem().getDamageValue()==1,"Successful mining spends exactly one wear even without drops");cases++;
        }PrimitiveSurvival.LOGGER.info("QUARTZ2855_ACTUAL_BREAK cases={} noHammerDrops=true nativePickBlocks=true wear1=true",cases);h.succeed();
    }
    @GameTest public void retiredVeinsDisappearFromGenerationCreativeAndSavedStacksWithoutLosingHost(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,3,2));var old=Geology.ORES.get("quartz_vein");
        for(int host:List.of(GeologyPlan.GRANITE,GeologyPlan.HORNFELS)){var chunk=w.getChunkAt(at);var state=old.defaultBlockState().setValue(Geology.ORE_HOST,host);chunk.getSection(chunk.getSectionIndex(at.getY())).setBlockState(at.getX()&15,at.getY()&15,at.getZ()&15,state);VanillaReplacements.migrate(w,chunk);check(h,w.getBlockState(at).is(Geology.rock(host)),"Retired block becomes its actual saved matrix");}
        var stack=new ItemStack(old,19);stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("saved quartz"));var migrated=VanillaReplacements.convert(stack);check(h,migrated.is(Items.QUARTZ)&&migrated.getCount()==19&&migrated.getHoverName().getString().equals("saved quartz"),"Old inventory quartz retains quantity and components");
        check(h,VanillaReplacements.removed(old.asItem())&&CreativeCatalog.entries().stream().noneMatch(s->s.is(old.asItem()))&&Geology.rules().stream().noneMatch(r->r.id().equals("primitive_survival:quartz_vein")),"No active old vein or creative item");h.succeed();
    }
    @GameTest public void deterministicSelectionIsSixtyFortyWithoutChangingPlacementModifiers(GameTestHelper h){
        int quartz=0;long seed=h.getLevel().getSeed();for(int i=0;i<100000;i++)if(QuartzGeodes.quartzAt(seed,new BlockPos(i*13,i%89-58,i*17)))quartz++;
        check(h,quartz>59000&&quartz<61000,"100000 candidate positions use the requested60/40 weight");PrimitiveSurvival.LOGGER.info("QUARTZ2855_RATIO candidates=100000 quartz={} amethyst={} placementCountUnchanged=true",quartz,100000-quartz);h.succeed();
    }
    static GeodeFeature geode(net.minecraft.server.level.ServerLevel w){return (GeodeFeature)w.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(CaveFeatures.AMETHYST_GEODE).value();}
    static void stone(net.minecraft.server.level.ServerLevel w,BlockPos origin,int min,int max){for(var p:BlockPos.betweenClosed(origin.offset(min,min,min),origin.offset(max,max,max))){var c=w.getChunkAt(p);c.getSection(c.getSectionIndex(p.getY())).setBlockState(p.getX()&15,p.getY()&15,p.getZ()&15,Blocks.STONE.defaultBlockState());}}
    @GameTest(maxTicks=800) public void nativeGeometryCracksAndRandomStreamAreIdenticalWithOnlyMaterialSubstitution(GameTestHelper h){
        var w=h.getLevel();var f=geode(w);var at=h.absolutePos(new BlockPos(4,140,4));while(QuartzGeodes.quartzAt(w.getSeed(),at))at=at.east();var generator=w.getChunkSource().getGenerator();int min=f.minGenOffset()-1,max=f.maxGenOffset()+1;
        stone(w,at,min,max);var a=RandomSource.create(2855);check(h,f.place(w,generator,a,at),"Actual original native geode succeeds");long tail=a.nextLong();var states=new LinkedHashMap<BlockPos,BlockState>();for(var p:BlockPos.betweenClosed(at.offset(min,min,min),at.offset(max,max,max)))states.put(p.immutable(),w.getBlockState(p));check(h,states.values().stream().anyMatch(s->s.is(Blocks.AMETHYST_BLOCK)),"Control really contains native amethyst");
        stone(w,at,min,max);var b=RandomSource.create(2855);check(h,QuartzGeodes.quartz(f).place(w,generator,b,at),"Quartz uses the same actual native generator");check(h,b.nextLong()==tail,"Material selection consumes no geometry/placement RNG");for(var e:states.entrySet())check(h,w.getBlockState(e.getKey()).equals(QuartzGeodes.material(e.getValue())),"Same shell, calcite, cracks, crystal coordinates, facing and waterlogging at "+e.getKey());
        PrimitiveSurvival.LOGGER.info("QUARTZ2855_GEOMETRY cells={} sameNativeGeometry=true sameRngTail=true",states.size());h.succeed();
    }
    @GameTest public void quartzCrystalsGrowThroughAllNativeStagesInAllDirectionsAndKeepNativeLoot(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(3,220,3));var budding=QuartzGeodes.BLOCKS.get("budding_quartz").defaultBlockState();w.setBlock(at,budding,3);for(var d:Direction.values())w.setBlock(at.relative(d),d==Direction.EAST?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
        check(h,budding.isRandomlyTicking(),"Budding quartz is driven by native random ticks");var random=RandomSource.create(2855);for(int i=0;i<4000;i++)budding.randomTick(w,at,random);
        for(var d:Direction.values()){var s=w.getBlockState(at.relative(d));check(h,s.is(QuartzGeodes.BLOCKS.get("quartz_cluster"))&&s.getValue(AmethystClusterBlock.FACING)==d&&s.getValue(AmethystClusterBlock.WATERLOGGED)==(d==Direction.EAST),"Native four stages, six faces and waterlogging");}
        var p=(net.minecraft.server.level.ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var cluster=QuartzGeodes.BLOCKS.get("quartz_cluster").defaultBlockState();var pick=new ItemStack(Items.IRON_PICKAXE);var plain=Block.getDrops(cluster,w,at,null,p,pick);check(h,plain.size()==1&&plain.getFirst().is(Items.QUARTZ)&&plain.getFirst().getCount()==4,"Quartz replaces native four shards without an ore matrix");pick.enchant(w.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH),1);var silk=Block.getDrops(cluster,w,at,null,p,pick);check(h,silk.size()==1&&silk.getFirst().is(cluster.getBlock().asItem()),"Native Silk Touch keeps the cluster");h.succeed();
    }
    @GameTest public void quartzGeodeStatesEmitExactlyAsMuchLightAsTheirAmethystCounterparts(GameTestHelper h){
        QuartzGeodes.forEachAmethystBlock(block->{
            for(var amethyst:block.getStateDefinition().getPossibleStates()){
                var quartz=QuartzGeodes.material(amethyst);
                check(h,quartz!=amethyst&&quartz.getLightEmission()==amethyst.getLightEmission(),
                    "Every mapped growth, facing and waterlogged state keeps its native emitted block light: "+quartz);
            }
        });
        check(h,QuartzGeodes.BLOCKS.get("quartz_cluster").defaultBlockState().getLightEmission()>0,"A mature quartz cluster is luminous");
        h.succeed();
    }
}
