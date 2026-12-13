package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

public final class LandscapeRevisionGameTests {
    @GameTest public void geologicalBlocksKeepRealSurfaceHeightDuringReplacement(GameTestHelper h){
        var world=h.getLevel();var at=new BlockPos(36008,world.getMaxY()-8,36008);
        world.setBlock(at,Blocks.STONE.defaultBlockState(),2);
        var rocks=new ArrayList<>(Geology.ROCKS.values());rocks.addAll(Geology.ORES.values());
        for(var block:rocks){
            world.setBlock(at,block.defaultBlockState(),2);
            for(var type:List.of(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR))
                check(h,world.getHeight(type,at.getX(),at.getZ())==at.getY()+1,"Replacing real stone with "+block+" preserves the actual surface in "+type);
        }
        h.succeed();
    }
    @GameTest public void normalPresetMenuAndHighlandObsidianSettings(GameTestHelper h){
        var access=h.getLevel().registryAccess();
        var presets=access.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET);
        var normal=presets.getOrThrow(net.minecraft.tags.WorldPresetTags.NORMAL).stream().map(v->v.unwrapKey().orElseThrow().identifier().toString()).toList();
        check(h,normal.getFirst().equals("minecraft:normal")&&normal.size()==5&&normal.stream().allMatch(v->v.startsWith("minecraft:")),"New worlds use native presets with Normal first; Earth is retired from the menu");
        var extended=presets.getOrThrow(net.minecraft.tags.WorldPresetTags.EXTENDED).stream().map(v->v.unwrapKey().orElseThrow().identifier().getNamespace()).toList();
        check(h,extended.stream().allMatch(v->v.equals("minecraft")),"Earth is also absent from the alternate preset menu");
        check(h,presets.get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.WORLD_PRESET,net.minecraft.resources.Identifier.parse("primitive_survival:earth_small"))).isPresent(),"Old Earth save codecs and data remain readable");
        var feature=access.lookupOrThrow(net.minecraft.core.registries.Registries.FEATURE).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.FEATURE,net.minecraft.resources.Identifier.parse("primitive_survival:highland_obsidian"))).value();
        check(h,feature instanceof HighlandObsidian,"Data-driven mountain feature is registered");
        var settings=(HighlandObsidian)feature;
        check(h,settings.minimumY()==128&&settings.maximumDepth()==3&&settings.patchChance()==.7&&settings.minimumRockFraction()==.55,"Moderate default lens density and high rocky terrain filters loaded");
        check(h,!Geology.host(Blocks.WATER.defaultBlockState())&&!Geology.host(Blocks.AIR.defaultBlockState())&&!Geology.host(Blocks.GRASS_BLOCK.defaultBlockState())&&!Geology.host(Blocks.IRON_ORE.defaultBlockState()),"Water, cave air, soil and ores are protected");
        h.succeed();
    }
    private static void check(GameTestHelper h,boolean condition,String message){h.assertTrue(condition,Component.literal(message));}
    @GameTest public void allHardPebblesKnappWithoutWearThenBreakOneAtTheirOwnLimit(GameTestHelper h){
        for(var item:new Item[]{ModItems.STONE_PEBBLE,ModItems.BASALT_PEBBLE,ModItems.HORNFELS_PEBBLE,ModItems.GRANITE_PEBBLE,ModItems.QUARTZITE_PEBBLE}){
            var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);p.getInventory().clearContent();
            var stones=new ItemStack(item,3);ToolWear.set(stones,ToolWear.maximum(stones)-1);p.getInventory().setItem(0,stones);p.getInventory().setItem(1,new ItemStack(ModItems.CHERT_PEBBLE));
            HandCrafting.select(p,"primitive_survival:chert_flakes");check(h,HandCrafting.craft(p,"primitive_survival:chert_flakes",1,Map.of()).equals("crafted:1"),"Each hard stone is a valid flake striker");
            check(h,stones.getCount()==3&&ToolWear.damage(p.getInventory().getItem(0))==ToolWear.maximum(stones)-1,"Knapping leaves stone count and wear unchanged");
            p.getInventory().setItem(1,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(2,new ItemStack(Items.OAK_LOG));
            HandCrafting.select(p,"primitive_survival:oak_planks");check(h,HandCrafting.craft(p,"primitive_survival:oak_planks",1,Map.of(),true).equals("crafted:1"),"Last wear point permits other crafting");
            var next=p.getInventory().getItem(0);check(h,next.is(item)&&next.getCount()==2&&ToolWear.damage(next)==0,"Exactly one stone breaks and next starts fresh");
            check(h,p.getInventory().getNonEquipmentItems().stream().noneMatch(s->s.is(ModItems.KINDLING)),"Bare stone never becomes fuel");
        }
        h.succeed();
    }
    @GameTest public void nestedShulkerAndBundleMigrationConserveAllItems(GameTestHelper h){
        var shulker=new ItemStack(Items.SHULKER_BOX);var slots=NonNullList.withSize(27,ItemStack.EMPTY);slots.set(0,new ItemStack(Items.TORCH,64));slots.set(1,new ItemStack(Items.STICK,12));
        shulker.set(DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.fromItems(slots));
        var overflow=new ArrayList<ItemStack>();var converted=VanillaReplacements.convertSplit(shulker,overflow::add);var contents=converted.get(DataComponents.CONTAINER).itemCopies().toList();
        check(h,contents.stream().noneMatch(VanillaReplacements::needs)&&overflow.stream().noneMatch(VanillaReplacements::needs),"Nested native items are fully converted");
        int torches=contents.stream().filter(s->s.is(Torches.ITEM)).mapToInt(ItemStack::getCount).sum()+overflow.stream().filter(s->s.is(Torches.ITEM)).mapToInt(ItemStack::getCount).sum();
        check(h,torches==64&&contents.stream().filter(s->s.is(ModItems.BRANCH)).mapToInt(ItemStack::getCount).sum()==12,"Shulker overflow loses no torches or sticks");
        var mutable=new net.minecraft.world.item.component.BundleContents.Mutable();mutable.tryInsert(new ItemStack(Items.TORCH,64));var bundle=new ItemStack(Items.BUNDLE);bundle.set(DataComponents.BUNDLE_CONTENTS,mutable.toImmutable());overflow.clear();
        converted=VanillaReplacements.convertSplit(bundle,overflow::add);var remaining=converted.get(DataComponents.BUNDLE_CONTENTS).itemCopies().toList();
        check(h,remaining.stream().noneMatch(VanillaReplacements::needs)&&remaining.stream().mapToInt(ItemStack::getCount).sum()+overflow.stream().mapToInt(ItemStack::getCount).sum()==64,"Bundle weight overflow preserves all 64 nonstacking torches");
        check(h,!VanillaReplacements.needs(converted)&&VanillaReplacements.convertSplit(converted,s->{throw new AssertionError("Second migration must emit no overflow");})==converted,"Nested conversion is idempotent");h.succeed();
    }
    @GameTest public void legacyTradesLootAndPortalFramesUseUnifiedItems(GameTestHelper h){
        var offer=new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.STICK,32),new ItemStack(Items.STONE_AXE),10,1,.05F);
        check(h,offer.getCostA().is(ModItems.BRANCH)&&offer.getCostA().getCount()==32&&offer.getResult().is(ModItems.STONE_AXE),"Native and saved merchant offer construction uses unified buy and sell items");
        var drops=new ArrayList<ItemStack>();VanillaReplacements.loot(drops::add).accept(new ItemStack(Items.TORCH,64));check(h,drops.size()==64&&drops.stream().allMatch(s->s.is(Torches.ITEM)&&s.getCount()==1),"Loot consumer splits every ordinary torch");
        var actualLoot=Block.getDrops(Blocks.TORCH.defaultBlockState(),h.getLevel(),h.absolutePos(BlockPos.ZERO),null);check(h,actualLoot.size()==1&&actualLoot.getFirst().is(Torches.ITEM),"The actual vanilla torch loot table is intercepted and returns only a primitive torch");
        var at=new BlockPos(34008,120,34008);for(int x=0;x<4;x++)for(int y=0;y<5;y++)h.getLevel().setBlock(at.offset(x,y,0),(x==0||x==3||y==0||y==4?Blocks.OBSIDIAN:Blocks.AIR).defaultBlockState(),2);
        check(h,h.getLevel().getBlockState(at).is(Geology.ROCKS.get("obsidian")),"Legacy obsidian frame is unified");
        var portal=net.minecraft.world.level.portal.PortalShape.findEmptyPortalShape(h.getLevel(),at.offset(1,1,0),Direction.Axis.X);check(h,portal.isPresent()&&portal.get().isValid(),"Unified obsidian retains real vanilla portal recognition");h.succeed();
    }
    @GameTest(maxTicks=80) public void existingLoadedChestsAndItemEntitiesConvertWithoutLoss(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at,Blocks.CHEST.defaultBlockState(),3);var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getLevel().getBlockEntity(at);chest.setItem(0,new ItemStack(Items.TORCH,64));chest.setItem(1,new ItemStack(Items.STICK,9));
        var drop=new ItemEntity(h.getLevel(),at.getX()+4,at.getY(),at.getZ(),new ItemStack(Items.FLINT,3));h.getLevel().addFreshEntity(drop);
        h.runAfterDelay(25,()->{check(h,chest.getItem(1).is(ModItems.BRANCH)&&chest.getItem(1).getCount()==9,"Existing chest inventory is normalized on server");
            int count=0;for(int i=0;i<chest.getContainerSize();i++){var s=chest.getItem(i);check(h,!VanillaReplacements.needs(s),"No removed vanilla item remains in chest");if(s.is(Torches.ITEM))count+=s.getCount();}
            var entities=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(7));count+=entities.stream().filter(e->e.getItem().is(Torches.ITEM)).mapToInt(e->e.getItem().getCount()).sum();check(h,count==64,"Full chest overflow conserves 64 torches");check(h,drop.getItem().is(ModItems.CHERT_PEBBLE)&&drop.getItem().getCount()==3,"Loaded native flint entity becomes raw chert");h.succeed();});
    }
    @GameTest public void vanillaStackConversionPreservesCountsAndNames(GameTestHelper h){
        var old=new ItemStack(Items.TORCH,64);old.set(DataComponents.CUSTOM_NAME,Component.literal("Old named torch"));var rest=new ArrayList<ItemStack>();var first=VanillaReplacements.convertSplit(old,rest::add);
        check(h,first.is(Torches.ITEM)&&first.getCount()==1&&rest.size()==63,"All 64 legacy torches become separate primitive torches");
        rest.add(first);for(var item:rest)check(h,item.is(Torches.ITEM)&&item.getCount()==1&&item.has(ModComponents.TORCH_DEADLINE)&&item.getHoverName().getString().equals("Old named torch"),"Lifetime and user name preserved");
        var stone=new ItemStack(Items.STONE_AXE);stone.setDamageValue(40);var axe=VanillaReplacements.convert(stone);
        check(h,axe.is(ModItems.STONE_AXE)&&axe.getDamageValue()==(long)40*axe.getMaxDamage()/stone.getMaxDamage(),"Tool wear ratio preserved");
        check(h,VanillaReplacements.convert(new ItemStack(Items.STONE_PICKAXE)).is(ModItems.STONE_HAMMER),"Obsolete stone pickaxe becomes stone hammer");
        check(h,VanillaReplacements.convert(new ItemStack(Items.FURNACE)).is(dev.primitivesurvival.metallurgy.Facilities.BLOCKS[3].asItem()),"Legacy furnace is replaced by the small hearth gameplay item");h.succeed();
    }
    @GameTest public void legacyChunkMigrationAndImmediatePlacementReplaceNativeBlocks(GameTestHelper h){
        var world=h.getLevel();var at=new BlockPos(11208,120,11208);var chunk=world.getChunkAt(at);
        world.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);
        // Section write simulates an old on-disk chunk, bypassing new placement normalization.
        chunk.getSection(world.getSectionIndex(at.getY())).setBlockState(at.getX()&15,at.getY()&15,at.getZ()&15,Blocks.TORCH.defaultBlockState());
        var granite=at.east(2);chunk.getSection(world.getSectionIndex(granite.getY())).setBlockState(granite.getX()&15,granite.getY()&15,granite.getZ()&15,Blocks.GRANITE.defaultBlockState());
        check(h,VanillaReplacements.migrate(world,chunk)>=2,"Existing chunk replaces both legacy blocks");
        check(h,world.getBlockState(at).is(Torches.STANDING)&&world.getBlockEntity(at) instanceof Torches.TorchEntity,"Migrated torch has real primitive lifetime tile");
        check(h,world.getBlockState(granite).is(Geology.ROCKS.get("granite")),"Old granite becomes unified geological granite");
        var placed=at.west(2);world.setBlock(placed.below(),Blocks.STONE.defaultBlockState(),3);world.setBlock(placed,Blocks.TORCH.defaultBlockState(),3);
        check(h,world.getBlockState(placed).is(Torches.STANDING),"Commands/placement cannot recreate ordinary torches");check(h,VanillaReplacements.migrate(world,chunk)==0,"Migration is idempotent");h.succeed();
    }
    @GameTest public void actualStandingAndWallTorchBreaksKeepLifetime(GameTestHelper h){
        var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));world.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);world.setBlock(at,Torches.STANDING.defaultBlockState(),3);
        long deadline=dev.primitivesurvival.fire.LightingClock.now()+300000;((Torches.TorchEntity)world.getBlockEntity(at)).deadline=deadline;
        world.destroyBlock(at,true);
        var wall=at.east(3);world.setBlock(wall.west(),Blocks.STONE.defaultBlockState(),3);world.setBlock(wall,Torches.WALL.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST),3);((Torches.TorchEntity)world.getBlockEntity(wall)).deadline=deadline;
        world.destroyBlock(wall,true);
        h.runAfterDelay(2,()->{var drops=world.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(5));int count=0;for(var drop:drops){var s=drop.getItem();check(h,!s.is(Items.TORCH),"Real break never creates vanilla torch");if(s.is(Torches.ITEM)){count++;check(h,s.get(ModComponents.TORCH_DEADLINE)==deadline,"Real break preserves remaining UTC lifetime");}}check(h,count==2,"Both mounted variants recover primitive torches");h.succeed();});
    }
    @GameTest public void sheepColorAndShearingPersistAndMatchRenderedAnimal(GameTestHelper h){
        var world=h.getLevel();for(var color:DyeColor.values()){
            var sheep=EntityTypes.SHEEP.create(world,EntitySpawnReason.COMMAND);sheep.setColor(color);sheep.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2,2,2)));var body=Carcasses.create(world,sheep);
            check(h,body.woolColor()==color&&body.getItem(1).is(Items.WOOL.pick(color)),"Wool resource and original fleece match "+color);
            var visual=(Sheep)body.clientVisual();check(h,visual.getColor()==color&&!visual.isSheared(),"Rendered fleece matches original");
            var legacyOut=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess());body.saveWithoutId(legacyOut);var legacyTag=legacyOut.buildResult();legacyTag.remove("PrimitiveWoolColor");legacyTag.remove("PrimitiveSheared");var legacy=Carcasses.TYPE.create(world,EntitySpawnReason.LOAD);legacy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess(),legacyTag));check(h,legacy.woolColor()==color&&!legacy.sheared(),"Legacy carcass infers original fleece color from its stored wool");
            var taken=body.removeItem(1,1);check(h,taken.getCount()==1&&body.sheared()&&((Sheep)body.clientVisual()).isSheared(),"Taking wool updates synchronized appearance");
            var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess());body.saveWithoutId(out);var loaded=Carcasses.TYPE.create(world,EntitySpawnReason.LOAD);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess(),out.buildResult()));
            check(h,loaded.woolColor()==color&&loaded.sheared(),"Fleece state persists across saves");body.discard();
        }
        var sheep=EntityTypes.SHEEP.create(world,EntitySpawnReason.COMMAND);sheep.setSheared(true);var body=Carcasses.create(world,sheep);check(h,body.sheared()&&body.getItem(1).isEmpty(),"Already sheared sheep stays sheared");body.discard();h.succeed();
    }
    @GameTest public void toolsGuideIsIndependentFromMissingMaterials(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);String id="primitive_survival:oak_planks";var recipe=RecipeCatalog.resolve(id,RecipeCatalog.all().get(id),true);
        p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(1,new ItemStack(ModItems.GRANITE_PEBBLE));
        check(h,HandCrafting.toolsAvailable(p,recipe,null,Set.of())&&!HandCrafting.canDiscover(p,recipe),"Tool presence is distinguished from absent log");
        p.getInventory().setItem(0,ItemStack.EMPTY);check(h,!HandCrafting.toolsAvailable(p,recipe,null,Set.of()),"Missing axe is explicitly reported");h.succeed();
    }
    @GameTest public void geologyOnlyReplacesSolidAndPreservesCaveAirAndWater(GameTestHelper h){
        var world=h.getLevel();int x0=32000,z0=32000;var origin=new BlockPos(x0,0,z0);
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<=32;y++)world.setBlock(new BlockPos(x0+x,y,z0+z),Blocks.STONE.defaultBlockState(),2);
        var protectedCells=new HashMap<BlockPos,BlockState>();
        for(int x=0;x<16;x++)for(int z=5;z<=8;z++)for(int y=12;y<=16;y++){var at=new BlockPos(x0+x,y,z0+z);var state=y==12?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState();world.setBlock(at,state,2);protectedCells.put(at,state);}
        long before=System.nanoTime();new Geology.GeologyFeature().place(world,world.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(42),origin);
        protectedCells.forEach((pos,state)->check(h,world.getBlockState(pos).equals(state),"Geology preserves every cave/fluid cell"));
        System.out.printf("GEOLOGY_SOLID_ONLY cells=%d millis=%.2f%n",protectedCells.size(),(System.nanoTime()-before)/1_000_000.0);h.succeed();
    }
    @GameTest(maxTicks=160) public void staticLakeHasClosedRimAndCannotFlow(GameTestHelper h){
        var world=h.getLevel();var at=new BlockPos(33008,world.getMaxY()-8,33008);
        for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)for(int y=-2;y<=7;y++)world.setBlock(at.offset(x,y,z),(y<=0?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);
        var hole=at.offset(2,-1,0);world.setBlock(hole,Blocks.AIR.defaultBlockState(),2);check(h,!Volcanoes.basin(world,at,3,"lava"),"Reject a lake above cave air before modifying anything");check(h,world.getBlockState(at).is(Blocks.STONE)&&world.isEmptyBlock(hole),"Rejected lake preserves terrain and cave");
        world.setBlock(hole,Blocks.STONE.defaultBlockState(),2);check(h,Volcanoes.basin(world,at,3,"lava"),"Valid contained lava lake places");
        var lake=at.above();int count=0;for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)if(world.getBlockState(lake.offset(x,0,z)).is(Volcanoes.STATIC_LAVA))count++;
        int expected=count;check(h,expected>10,"Lake is larger than a single decoration block");
        h.runAfterDelay(100,()->{int after=0;for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){var s=world.getBlockState(lake.offset(x,0,z));if(s.is(Volcanoes.STATIC_LAVA)){after++;check(h,s.getFluidState().isEmpty(),"Static lava has no flowing fluid state");for(var d:Direction.Plane.HORIZONTAL){var next=world.getBlockState(lake.offset(x,0,z).relative(d));check(h,next.is(Volcanoes.STATIC_LAVA)||next.isSolid(),"Every lake edge has a solid rim");}}check(h,!s.is(Blocks.LAVA),"Native lava never appears");}check(h,after==expected,"No lava spreads after ticks");h.succeed();});
    }
    @GameTest public void steepGeyserVentUsesExistingSolidCapWithoutFillingCaves(GameTestHelper h){
        var world=h.getLevel();var at=new BlockPos(35008,world.getMaxY()-12,35008);
        world.setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);world.setBlock(at,Blocks.STONE.defaultBlockState(),2);world.setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);world.setBlock(at.east(),Blocks.AIR.defaultBlockState(),2);
        check(h,Volcanoes.vent(world,at),"Steam vent can decorate a steep solid outcrop without a flat basin");check(h,world.getBlockState(at).is(Volcanoes.GEYSER)&&world.isEmptyBlock(at.east()),"Vent preserves adjacent open cave/air space");h.succeed();
    }
}
