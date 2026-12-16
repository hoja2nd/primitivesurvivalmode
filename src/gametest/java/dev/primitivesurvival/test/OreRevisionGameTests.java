package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;

public final class OreRevisionGameTests {
    private static void check(GameTestHelper h,boolean yes,String message){h.assertTrue(yes,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;
    }
    private static final List<Block> DEEP=List.of(Blocks.DEEPSLATE_COAL_ORE,Blocks.DEEPSLATE_COPPER_ORE,Blocks.DEEPSLATE_IRON_ORE,Blocks.DEEPSLATE_GOLD_ORE,Blocks.DEEPSLATE_LAPIS_ORE,Blocks.DEEPSLATE_DIAMOND_ORE,Blocks.DEEPSLATE_EMERALD_ORE);
    @GameTest public void distillerUsesRealBlockItemPlacementBeforeHearthMenuInBothHands(GameTestHelper h){
        var p=player(h);var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));
        for(var hand:InteractionHand.values()){
            world.setBlock(at,Facilities.BLOCKS[4].defaultBlockState(),3);world.removeBlock(at.above(),false);p.setPos(at.getX()+.5,at.getY(),at.getZ()-2);p.setShiftKeyDown(false);
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(Distiller.BLOCK,2));
            var stack=p.getItemInHand(hand);check(h,stack.getItem() instanceof BlockItem,"Distiller is registered as a real block item");
            var hit=new BlockHitResult(Vec3.atBottomCenterOf(at.above()),Direction.UP,at,false);
            var result=p.gameMode.useItemOn(p,world,stack,hand,hit);
            check(h,result.consumesAction()&&world.getBlockState(at.above()).is(Distiller.BLOCK)&&world.getBlockEntity(at.above()) instanceof DistillerBlockEntity,"Real native right-click placement creates the supported block: "+hand);
            check(h,stack.getCount()==1&&p.containerMenu==p.inventoryMenu,"Placement spends one block and does not open the hearth menu");
        }
        world.removeBlock(at.above(),false);world.setBlock(at,Blocks.STONE.defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Distiller.BLOCK));
        var refused=p.gameMode.useItemOn(p,world,p.getMainHandItem(),InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atBottomCenterOf(at.above()),Direction.UP,at,false));
        check(h,!refused.consumesAction()&&p.getMainHandItem().getCount()==1&&world.getBlockState(at.above()).isAir(),"Unsupported placement fails without consuming the retort");
        world.setBlock(at,Facilities.BLOCKS[4].defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        p.gameMode.useItemOn(p,world,p.getMainHandItem(),InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.NORTH,at,false));
        check(h,p.containerMenu instanceof FacilityMenu,"Ordinary empty-hand interaction still opens the hearth");h.succeed();
    }
    @GameTest public void retiredOresNormalizeBlocksItemsAndCookingWhilePlainDeepslateIsUntouched(GameTestHelper h){
        var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));var retired=new ArrayList<Block>(DEEP);retired.add(Blocks.IRON_ORE);
        for(var block:retired){
            var target=block==Blocks.IRON_ORE?Geology.ORES.get("hematite_ore"):Blocks.DEEPSLATE;
            check(h,VanillaReplacements.removed(block.asItem())&&VanillaReplacements.retiredOre(block.asItem()),"Retired ore is excluded from creative and cooking: "+block);
            var stack=VanillaReplacements.convert(new ItemStack(block,4));check(h,stack.is(target.asItem())&&stack.getCount()==4,"Saved retired ore item normalizes without changing quantity");
            world.setBlock(at,block.defaultBlockState(),3);check(h,world.getBlockState(at).is(target),"Commands/structures cannot restore retired ore blocks");
        }
        var ordinary=Blocks.DEEPSLATE.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X);
        check(h,VanillaReplacements.state(ordinary)==ordinary&&!VanillaReplacements.removed(Items.DEEPSLATE),"Plain deepslate and its orientation remain untouched");
        for(var entry:RecipeCatalog.all().entrySet())if(entry.getValue().has("native_recipe")){
            var recipe=RecipeCatalog.resolve(entry.getKey(),entry.getValue(),true);
            check(h,recipe.materials().stream().flatMap(m->m.items().stream()).noneMatch(id->VanillaReplacements.retiredOre(RecipeCatalog.item(id))),"Retired ore recipes do not remain in the recipe book");
        }
        check(h,Geology.rules().stream().filter(r->r.id().equals("minecraft:redstone_ore")).count()==1
            && !VanillaReplacements.retiredOre(Items.REDSTONE_ORE),"One active redstone deposit and no stone substitution");
        check(h,Geology.rules().stream().noneMatch(r->r.id().equals("minecraft:iron_ore")||r.id().startsWith("minecraft:deepslate_")),"World generation contains no retired ore rule");h.succeed();
    }
    @GameTest public void bothRedstoneVariantsSurviveMigrationAndShareOnePocket(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,3,2));var p=player(h);
        for(var ore:List.of(Blocks.REDSTONE_ORE,Blocks.DEEPSLATE_REDSTONE_ORE)){
            var state=ore.defaultBlockState().setValue(BlockStateProperties.LIT,true);
            w.setBlock(at,state,3);
            VanillaReplacements.migrate(w,w.getChunkAt(at));
            check(h,w.getBlockState(at).equals(state) && !VanillaReplacements.retiredOre(ore.asItem())
                && !VanillaReplacements.removed(ore.asItem()),"Preserve lit ore and inventory "+ore);
            var drops=Block.getDrops(state,w,at,null,p,new ItemStack(Items.IRON_PICKAXE));
            check(h,drops.size()==1 && drops.getFirst().is(Items.REDSTONE)
                && drops.getFirst().getCount()>=4 && drops.getFirst().getCount()<=5,"Native dust yield "+ore);
            check(h,dev.primitivesurvival.MiningRules.stoneAllowed(state),"Stone hammer admission "+ore);
        }
        w.setBlock(at.east(),Blocks.REDSTONE_ORE.defaultBlockState(),3);
        for(var ore:List.of(Blocks.REDSTONE_ORE,Blocks.DEEPSLATE_REDSTONE_ORE)){
            check(h,!Geology.pocketFits(w,at.west(),ore.defaultBlockState(),2,false)
                && Geology.pocketFits(w,at.west(),ore.defaultBlockState(),3,false),"One shared limit across the boundary");
        }
        h.succeed();
    }
    @GameTest public void savedDeepslateOresMigrateToPlainRockWithoutRemovingDeepslate(GameTestHelper h){
        var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));var chunk=world.getChunkAt(at);int y=at.getY();
        var section=chunk.getSection(chunk.getSectionIndex(y));
        for(var ore:DEEP){
            section.setBlockState(at.getX()&15,y&15,at.getZ()&15,ore.defaultBlockState());
            VanillaReplacements.migrate(world,chunk);check(h,chunk.getBlockState(at).is(Blocks.DEEPSLATE),"Existing saved deep ore becomes ordinary deepslate: "+ore);
        }
        var plain=chunk.getBlockState(at);VanillaReplacements.migrate(world,chunk);check(h,chunk.getBlockState(at).equals(plain),"Repeated migration preserves the ordinary stone");h.succeed();
    }
    @GameTest public void ordinaryDeepStoneSurvivesGeologyAndHostedOreStatesRemainSaveCompatible(GameTestHelper h){
        var world=h.getLevel();var origin=h.absolutePos(BlockPos.ZERO);int x0=(origin.getX()>>4)<<4,z0=(origin.getZ()>>4)<<4;
        // GameTest relocates the fixture to random absolute provinces. A whole chunk can
        // lie inside granite; locate an ordinary deep stratum before testing preservation.
        var generator=world.getChunkSource().getGenerator();
        search:for(int dx=0;dx<=1024;dx+=16){var column=Geology.column(world,generator,x0+dx,z0);for(int y=-58;y<0;y++)if(column.at(y)==GeologyPlan.STONE){x0+=dx;break search;}}
        var protectedCells=new ArrayList<BlockPos>();
        for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++)for(int y=-58;y<0;y++)if(Geology.column(world,generator,x,z).at(y)==GeologyPlan.STONE){
            var at=new BlockPos(x,y,z);world.setBlock(at,Blocks.DEEPSLATE.defaultBlockState(),2);protectedCells.add(at);
        }
        check(h,!protectedCells.isEmpty(),"Fixture contains ordinary deep strata");
        new Geology.GeologyFeature().place(world,generator,net.minecraft.util.RandomSource.create(1),new BlockPos(x0,0,z0));
        // The full feature also places ores. A randomly relocated fixture may intersect a
        // legitimate deposit; require every other cell to retain deepslate, not become stone.
        var validDeposits=Geology.rules().stream().filter(r->GeologyPlan.oreHost(r.id(),GeologyPlan.STONE)).map(r->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(r.id()))).collect(java.util.stream.Collectors.toSet());
        check(h,protectedCells.stream().anyMatch(p->world.getBlockState(p).is(Blocks.DEEPSLATE)),"Fixture still exercises actual preserved ordinary deepslate");
        validDeposits.remove(Blocks.REDSTONE_ORE);
        validDeposits.add(Blocks.DEEPSLATE_REDSTONE_ORE);
        check(h,protectedCells.stream().allMatch(p->{var state=world.getBlockState(p);return state.is(Blocks.DEEPSLATE)||validDeposits.contains(state.getBlock())&&(!state.hasProperty(Geology.ORE_HOST)||state.getValue(Geology.ORE_HOST)==GeologyPlan.STONE);}),"Ordinary deepslate remains outside valid stone-hosted deposits; no background rock replacement");
        for(var name:List.of("cassiterite_ore","cinnabar_ore","quartz_vein")){
            var state=Geology.ORES.get(name).defaultBlockState().setValue(Geology.ORE_HOST,GeologyPlan.HORNFELS);
            var encoded=net.minecraft.world.level.block.state.BlockState.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,state).getOrThrow();
            var decoded=net.minecraft.world.level.block.state.BlockState.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,encoded).getOrThrow();check(h,decoded.equals(state),"Per-host ore appearance survives state serialization");
        }
        h.succeed();
    }
    @GameTest public void copperVeinsBecomeNativeOreInSavedChunksItemsAndCreativeSearch(GameTestHelper h){
        var world=h.getLevel();var legacy=Geology.ORES.get("copper_vein");var at=h.absolutePos(new BlockPos(1,2,1));
        var chunk=world.getChunkAt(at);chunk.getSection(chunk.getSectionIndex(at.getY())).setBlockState(at.getX()&15,at.getY()&15,at.getZ()&15,legacy.defaultBlockState());
        VanillaReplacements.migrate(world,chunk);check(h,world.getBlockState(at).is(Blocks.COPPER_ORE),"Saved copper vein becomes the native copper ore block");
        var stack=new ItemStack(legacy,19);stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Kept copper"));
        var converted=VanillaReplacements.convert(stack);check(h,converted.is(Items.COPPER_ORE)&&converted.getCount()==19&&converted.getHoverName().getString().equals("Kept copper"),"Saved ore stacks retain count and components");
        CreativeModeTabs.tryRebuildTabContents(world.enabledFeatures(),false,world.registryAccess());
        check(h,CreativeModeTabs.allTabs().stream().noneMatch(tab->tab.getDisplayItems().stream().anyMatch(s->s.is(legacy.asItem()))||tab.getSearchTabDisplayItems().stream().anyMatch(s->s.is(legacy.asItem()))),"Legacy vein is absent from all creative/search tabs");
        check(h,CreativeModeTabs.searchTab().getDisplayItems().stream().anyMatch(s->s.is(Items.COPPER_ORE)),"Native copper ore remains in creative search");
        var p=player(h);var tool=new ItemStack(Items.IRON_PICKAXE);var drops=Block.getDrops(Blocks.COPPER_ORE.defaultBlockState(),world,at,null,p,tool);
        check(h,tool.isCorrectToolForDrops(Blocks.COPPER_ORE.defaultBlockState())&&drops.stream().anyMatch(s->s.is(Items.COPPER_NUGGET)),"Replacement yields native copper fragments");
        check(h,Geology.rules().stream().filter(r->r.id().equals("minecraft:copper_ore")).count()==1&&Geology.rules().stream().noneMatch(r->r.id().equals("primitive_survival:copper_vein")),"Exactly one native copper deposit rule replaces the legacy vein");h.succeed();
    }
    @GameTest public void sculkNaturalFeaturesAreRemovedAcrossBiomesWithoutChangingPlacedBlocks(GameTestHelper h){
        var biomes=h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);int dark=0;
        for(var entry:biomes.entrySet()){
            if(entry.getKey().identifier().toString().equals("minecraft:deep_dark"))dark++;
            for(var step:entry.getValue().getGenerationSettings().features())for(var feature:step){
                var id=feature.unwrapKey().map(key->key.identifier()).orElse(null);
                check(h,id==null||!id.getNamespace().equals("minecraft")||!id.getPath().startsWith("sculk_"),"No natural sculk patch, vein, catalyst, sensor or shrieker feature remains: "+entry.getKey());
            }
        }
        check(h,dark==1,"Deep-dark biome remains registered; only its sculk features are removed");
        for(var block:List.of(Blocks.SCULK,Blocks.SCULK_VEIN,Blocks.SCULK_CATALYST,Blocks.SCULK_SENSOR,Blocks.SCULK_SHRIEKER,Blocks.CALIBRATED_SCULK_SENSOR))
            check(h,VanillaReplacements.state(block.defaultBlockState())==block.defaultBlockState()&&!VanillaReplacements.removed(block.asItem()),"Existing and deliberately placed sculk is preserved");
        h.succeed();
    }

    @GameTest public void glowLichenIsRemovedFromBiomeGenerationWithoutReplacingTheBlock(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
        var glowLichen = net.minecraft.data.worldgen.placement.CavePlacements.GLOW_LICHEN;
        var dripstone = net.minecraft.data.worldgen.placement.CavePlacements.DRIPSTONE_CLUSTER;
        boolean hasDripstone = false;
        for (var entry : biomes.entrySet()) {
            for (var step : entry.getValue().getGenerationSettings().features()) {
                for (var feature : step) {
                    check(h, !feature.is(glowLichen), "No glow lichen placement remains in " + entry.getKey());
                    hasDripstone |= feature.is(dripstone);
                }
            }
        }
        check(h, hasDripstone, "Ordinary cave decoration still generates");
        check(h, !VanillaReplacements.replaced(Blocks.GLOW_LICHEN.defaultBlockState())
            && !VanillaReplacements.removed(Items.GLOW_LICHEN), "Existing and placed glow lichen are preserved");
        h.succeed();
    }
}
