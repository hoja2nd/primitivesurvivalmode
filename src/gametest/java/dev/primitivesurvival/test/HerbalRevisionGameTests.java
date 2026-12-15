package dev.primitivesurvival.test;

import java.util.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.world.VanillaReplacements;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;

public final class HerbalRevisionGameTests {
    private static void check(GameTestHelper h,boolean yes,String message){h.assertTrue(yes,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static List<ItemStack> drops(GameTestHelper h,BlockPos p){return Block.getDrops(h.getLevel().getBlockState(p),h.getLevel(),p,h.getLevel().getBlockEntity(p));}
    private static int roots(GameTestHelper h,BlockPos p){return drops(h,p).stream().filter(s->s.is(BrewingItems.GINSENG)).mapToInt(ItemStack::getCount).sum();}
    @GameTest public void broadcastGrainRejectsGrassAndNativePotKeepsSoundAndModel(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(8001,103,8001));
        // Other suites share this level; test soil rules only after native asynchronous lighting is ready.
        h.getLevel().setBlock(at.above(2),Blocks.GLOWSTONE.defaultBlockState(),3);
        h.succeedWhen(()->{
        check(h,h.getLevel().getRawBrightness(at,0)>=8,"The isolated sowing fixture has sufficient native light");
        for(var base:List.of(Blocks.GRASS_BLOCK,Blocks.PODZOL,Blocks.FARMLAND,Blocks.DIRT)){
            h.getLevel().setBlock(at,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(at.below(),base.defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(BrewingItems.EMMER));
            var result=p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at.below()),Direction.UP,at.below(),false)));
            check(h,h.getLevel().getBlockState(at).is(HerbPlants.CROP)==(base==Blocks.DIRT),"New emmer sowing is restricted to ordinary dirt: "+base);
        }
        for(String stage:List.of("water","mash","ferment_beer","ferment_mead","beer","mead")){
            var pot=PotBrews.create(stage);check(h,pot.get(DataComponents.ITEM_MODEL).toString().equals("primitive_survival:fired_pot"),"Every pot stage keeps the exact fired-pot model");
            check(h,pot.get(DataComponents.CONSUMABLE).sound().value()==net.minecraft.sounds.SoundEvents.GENERIC_DRINK.value()&&pot.getUseAnimation()==ItemUseAnimation.DRINK,"Native drink animation and drink sound are present");
        }
        });
    }
    @GameTest public void retiredItemsMigrateAndCreativeCatalogGroupsNativeRedesigns(GameTestHelper h){
        for(var pair:List.of(new Item[]{HerbPlants.SEEDS,BrewingItems.EMMER},new Item[]{BrewingItems.SPROUTED,BrewingItems.MALT},new Item[]{Brewing.VAT.asItem(),ModItems.FIRED_POT}))check(h,VanillaReplacements.removed(pair[0])&&VanillaReplacements.convert(new ItemStack(pair[0],3)).is(pair[1]),"Retired item migrates without loss");
        check(h,PotBrews.content(VanillaReplacements.convert(new ItemStack(BrewingItems.WORT))).stage().equals("ferment_beer"),"Saved wort becomes a fermenting pot");
        check(h,RecipeCatalog.all().entrySet().stream().noneMatch(e->e.getValue().has("native_recipe")&&e.getValue().toString().contains("sprouted_emmer")),"Retired sprouted grain has no imported drying recipe");
        var catalog=CreativeCatalog.entries();for(var s:catalog)check(h,!VanillaReplacements.removed(s.getItem()),"No retired item is visible in creative");
        for(var item:List.of(Items.WOODEN_SPEAR,Items.IRON_SPEAR,Items.IRON_AXE,Items.IRON_PICKAXE,Items.GOLD_NUGGET,Items.GLASS_BOTTLE,Items.SHELF_MUSHROOM))check(h,catalog.stream().anyMatch(s->s.is(item)),"Redesigned native ID appears in the mod creative tab: "+item);
        check(h,catalog.getFirst().is(ModItems.SMALL_BRANCH)&&catalog.stream().filter(s->s.is(BrewingItems.FILLED_POT)).count()==4,"Materials start the catalog and water/beer/mead/vinegar pots are distinct entries");
        check(h,catalog.stream().filter(s->s.is(BrewingItems.ULTIMATE)).findFirst().orElseThrow().get(ModComponents.HERBAL_DOSE).herbs().size()==7,"Creative ultimate potion has a real seven-herb snapshot");h.succeed();
    }
    @GameTest public void allSixtyThreeInfusionsCraftThroughHandBookWithoutVat(GameTestHelper h){
        int count=0;for(var entry:RecipeCatalog.all().entrySet())if(entry.getKey().contains("brewing/infuse_")){
            var p=player(h);var row=entry.getValue();check(h,row.get("station").getAsString().equals("hand"),"Infusion belongs to the native3x3 hand system");int slot=0;
            for(var ingredient:row.getAsJsonArray("materials")){var m=ingredient.getAsJsonObject();p.getInventory().setItem(slot++,new ItemStack(RecipeCatalog.item(m.get("item").getAsString()),m.get("count").getAsInt()));}
            check(h,HandCrafting.select(p,entry.getKey()).isEmpty()&&HandCrafting.craft(p,entry.getKey(),1,Map.of()).equals("crafted:1"),"Actual book/hand craft succeeds: "+entry.getKey());
            var made=p.getInventory().getNonEquipmentItems().stream().filter(s->s.has(ModComponents.HERBAL_DOSE)).findFirst().orElseThrow();check(h,made.get(ModComponents.HERBAL_DOSE).herbs().size()==row.getAsJsonArray("herbs").size(),"Real ingredients survive in the crafted dose");count++;
        }check(h,count==63,"All herb subsets remain available after deleting the vat item");h.succeed();
    }
    @GameTest public void ginsengPlantsUndergroundAndOnlyMatureSoilYieldsRoot(GameTestHelper h){
        var p=player(h);var soil=h.absolutePos(new BlockPos(1,3,1));h.getLevel().setBlock(soil.above(),Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(soil,Blocks.DIRT.defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(BrewingItems.GINSENG,2));
        p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(soil),Direction.UP,soil,false)));
        check(h,p.getMainHandItem().getCount()==1&&h.getLevel().getBlockState(soil).is(GinsengRoots.SOIL)&&h.getLevel().getBlockState(soil.above()).getValue(GinsengRoots.AGE)==0,"One root is planted into soil with only the crown exposed");
        for(int age=0;age<3;age++){
            check(h,roots(h,soil)==0&&drops(h,soil.above()).isEmpty(),"Immature soil and cut foliage never yield a root");
            ((GinsengRoots.Shoot)HerbPlants.GINSENG).performBonemeal(h.getLevel(),RandomSource.create(age),soil.above(),h.getLevel().getBlockState(soil.above()),BonemealSource.INTERACTION);
        }
        check(h,roots(h,soil)==1&&h.getLevel().getBlockState(soil.above()).getValue(GinsengRoots.AGE)==3,"Only fully grown foliage makes the buried root harvestable");h.getLevel().removeBlock(soil.above(),false);
        check(h,roots(h,soil)==1,"Cutting mature leaves does not destroy the underlying root");h.succeed();
    }
    @GameTest(maxTicks=80) public void matureGinsengNeverSpreadsAndLegacyRootDataStillLoads(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(1,30,1));var w=h.getLevel();
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)w.setBlock(origin.offset(x,0,z),Blocks.GRASS_BLOCK.defaultBlockState(),3);
        w.setBlock(origin,GinsengRoots.SOIL.defaultBlockState().setValue(GinsengRoots.AGE,3),3);w.setBlock(origin.above(),HerbPlants.GINSENG.defaultBlockState().setValue(GinsengRoots.AGE,3),3);
        var be=(GinsengRoots.RootEntity)w.getBlockEntity(origin);be.floweredSince=10000;be.lastSpread=10000;
        var saved=be.saveWithFullMetadata(w.registryAccess());var loaded=(GinsengRoots.RootEntity)BlockEntity.loadStatic(origin,w.getBlockState(origin),saved,w.registryAccess());loaded.setLevel(w);
        check(h,loaded.floweredSince==10000&&loaded.lastSpread==10000,"Legacy timers still deserialize without losing a mature root");
        check(h,((GinsengRoots.RootSoil)GinsengRoots.SOIL).getTicker(w,w.getBlockState(origin),GinsengRoots.TYPE)==null,"No natural spread ticker remains, including with old overdue timers");
        h.runAfterDelay(40,()->{for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(x!=0||z!=0)check(h,w.getBlockState(origin.offset(x,0,z)).is(Blocks.GRASS_BLOCK),"Mature flowering root cannot colonize empty grass");h.succeed();});
    }
    @GameTest public void threeSaplingsGrowRealConnectedTreesAndLeafHarvestHasCorrectSpecies(GameTestHelper h){
        int i=0;for(String kind:List.of("tea","coca","willow")){
            var at=h.absolutePos(new BlockPos(1+i*30,70,1));var sapling=kind.equals("tea")?HerbPlants.TEA:kind.equals("coca")?HerbPlants.COCA:HerbPlants.WILLOW_SAPLING;var trunk=kind.equals("tea")?HerbTrees.TEA_LOG:kind.equals("coca")?HerbTrees.COCA_LOG:HerbPlants.WILLOW_LOG;var leaf=kind.equals("tea")?HerbTrees.TEA_LEAVES:kind.equals("coca")?HerbTrees.COCA_LEAVES:HerbPlants.WILLOW_LEAVES;
            h.getLevel().setBlock(at.below(),Blocks.DIRT.defaultBlockState(),3);h.getLevel().setBlock(at,sapling.defaultBlockState().setValue(SaplingBlock.STAGE,1),3);((SaplingBlock)sapling).advanceTree(h.getLevel(),at,h.getLevel().getBlockState(at),RandomSource.create(42+i));
            check(h,h.getLevel().getBlockState(at).is(trunk),"Native sapling grower resolves the configured feature: "+kind);int leaves=0,maxY=0;BlockPos sample=null;
            for(int x=-11;x<=11;x++)for(int z=-11;z<=11;z++)for(int y=0;y<25;y++){var p=at.offset(x,y,z);var s=h.getLevel().getBlockState(p);if(s.is(leaf)){leaves++;maxY=Math.max(maxY,y);sample=p;check(h,s.getValue(LeavesBlock.DISTANCE)<=6,"Every generated leaf is supported by actual timber");}}
            check(h,leaves>(kind.equals("willow")?400:30)&&maxY>=(kind.equals("willow")?15:4),"Species has a real crown; willow is a giant: "+kind+" leaves="+leaves+" height="+maxY);
            if(!kind.equals("willow")){var item=kind.equals("tea")?BrewingItems.TEA:BrewingItems.COCA;check(h,drops(h,sample).stream().anyMatch(s->s.is(item)),"Breaking the leaf gives the correct herbal leaf item");}i++;
        }h.succeed();
    }
    @GameTest public void cutGinsengLeavesRegrowAtTheSameRateWithoutCreatingNewRoots(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(1,40,1));var target=at.offset(2,0,0);
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)w.setBlock(at.offset(x,0,z),Blocks.STONE.defaultBlockState(),3);
        w.setBlock(at,GinsengRoots.SOIL.defaultBlockState().setValue(GinsengRoots.AGE,3),3);w.setBlock(at.above(),HerbPlants.GINSENG.defaultBlockState().setValue(GinsengRoots.AGE,3),3);w.setBlock(target,Blocks.DIRT.defaultBlockState(),3);
        check(h,BrewingData.data().getAsJsonObject("ginseng_growth").get("random_tick_chance").getAsInt()==6,"Leaf growth cadence stays unchanged");
        w.removeBlock(at.above(),false);w.getBlockState(at).randomTick(w,at,RandomSource.create(0));check(h,w.getBlockState(at.above()).getValue(GinsengRoots.AGE)==0&&roots(h,at)==1,"Cut foliage regrows young while mature root remains harvestable");
        ((GinsengRoots.Shoot)HerbPlants.GINSENG).performBonemeal(w,RandomSource.create(0),at.above(),w.getBlockState(at.above()),BonemealSource.INTERACTION);check(h,w.getBlockState(at.above()).getValue(GinsengRoots.AGE)==1,"Regrown foliage advances one stage, without jumping to maturity");h.succeed();
    }
    @GameTest public void spiritsAndComponentIdenticalMedicineStackAndReturnEachBottle(GameTestHelper h){
        var p=player(h);var a=new ItemStack(BrewingItems.STIMULANT);a.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("chili","tea")));var same=a.copy();var different=a.copy();different.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("coca")));
        check(h,new ItemStack(BrewingItems.SPIRIT).getMaxStackSize()==64&&a.getMaxStackSize()==16,"Spirits stack64 and medicine16");
        p.getInventory().add(a.copyWithCount(10));p.getInventory().add(same.copyWithCount(6));p.getInventory().add(different.copyWithCount(2));
        check(h,p.getInventory().getItem(0).getCount()==16&&p.getInventory().getItem(1).getCount()==2,"Native inventory merges identical components but keeps different ingredients separate");
        var changed=a.copy();var dose=a.get(ModComponents.HERBAL_DOSE);var e=dose.effects().getFirst();var effects=new ArrayList<>(dose.effects());effects.set(0,new HerbalDose.Effect(e.id(),e.ticks()+20,e.amplifier()));changed.set(ModComponents.HERBAL_DOSE,new HerbalDose(dose.herbs(),effects));check(h,!ItemStack.isSameItemSameComponents(a,changed),"Same ingredients with different stored duration never merge");
        var result=a.copyWithCount(2).finishUsingItem(h.getLevel(),p);check(h,result.getCount()==1&&result.is(BrewingItems.STIMULANT)&&p.getInventory().getNonEquipmentItems().stream().anyMatch(s->s.is(Items.GLASS_BOTTLE)),"Drinking one from a stack preserves medicine and returns one empty bottle");h.succeed();
    }
    @GameTest public void delayedHitsPaySeparatelyAndUseDelayedDamageDeathType(GameTestHelper h){
        var p=h.makeMockPlayer(GameType.SURVIVAL);long now=h.getLevel().getServer().overworld().getGameTime();p.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now,2),new DelayedDamage.Debt(now+40,3)));DelayedDamage.tick(p);
        check(h,p.getHealth()==18&&DelayedDamage.pending(p)==3,"The first deadline pays only its hit, leaving the later blue health pending");DelayedDamage.tick(p);check(h,p.getHealth()==18,"Repeated ticks cannot pay a future hit early");
        p.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now,1),new DelayedDamage.Debt(now-5,2)));DelayedDamage.tick(p);check(h,p.getHealth()==16&&DelayedDamage.pending(p)==1,"Overdue saved hits pay individually in deadline order");DelayedDamage.tick(p);check(h,p.getHealth()==15&&DelayedDamage.pending(p)==0,"The remaining overdue hit still must pay");
        var source=DelayedDamage.source(p);check(h,source.is(DelayedDamage.TYPE)&&source.getLocalizedDeathMessage(p).getString().contains("delayed damage"),"Lethal debt uses its own localized delayed-damage source");
        var pos=h.absolutePos(new BlockPos(1,10,1));h.getLevel().setBlock(pos,Blocks.RAW_IRON_BLOCK.defaultBlockState(),3);check(h,h.getLevel().getBlockState(pos).is(Blocks.RAW_IRON_BLOCK),"Placed raw-iron storage remains compatible");h.succeed();
    }
    @GameTest public void blockedSaplingGrowthIsAtomicAndKeepsPlayerBlocks(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(1,50,1));var w=h.getLevel();w.setBlock(at.below(),Blocks.DIRT.defaultBlockState(),3);w.setBlock(at,HerbPlants.WILLOW_SAPLING.defaultBlockState().setValue(SaplingBlock.STAGE,1),3);w.setBlock(at.above(5),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        ((SaplingBlock)HerbPlants.WILLOW_SAPLING).advanceTree(w,at,w.getBlockState(at),RandomSource.create(42));check(h,w.getBlockState(at).is(HerbPlants.WILLOW_SAPLING)&&w.getBlockState(at.above(5)).is(Blocks.DIAMOND_BLOCK)&&w.getBlockState(at.above(3)).isAir(),"Obstructed growth restores the sapling and writes no partial trunk or canopy");h.succeed();
    }
}
