package dev.primitivesurvival.world;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.fire.Torches;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.data.worldgen.placement.CavePlacements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;

/** Vanilla IDs stay registered for save compatibility; gameplay has one version of each replacement. */
public final class VanillaReplacements {
    private static final Map<Item,Item> ITEMS=new IdentityHashMap<>();
    private static final Map<Block,Block> BLOCKS=new IdentityHashMap<>();
    private static final Map<ServerLevel,Set<Container>> CONTAINERS=new IdentityHashMap<>();
    public static boolean removed(Item item){return ITEMS.containsKey(item)||item==Items.STONE_PICKAXE;}
    public static boolean retiredOre(Item item){
        if(!(item instanceof BlockItem block))return false;
        var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block.getBlock());
        return id.getNamespace().equals("minecraft")&&(block.getBlock()==Blocks.IRON_ORE||block.getBlock()==Blocks.REDSTONE_ORE||id.getPath().startsWith("deepslate_")&&id.getPath().endsWith("_ore"));
    }
    public static boolean replaced(BlockState state){return BLOCKS.containsKey(state.getBlock());}
    private static void block(Block from,Block to){BLOCKS.put(from,to);if(from.asItem()!=Items.AIR)ITEMS.put(from.asItem(),to.asItem());}
    public static void initialize(){
        ITEMS.putAll(dev.primitivesurvival.metallurgy.Minerals.RETIRED_GEMS);
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.create(net.minecraft.resources.Identifier.parse("primitive_survival:no_glow_squid"))
            .add(net.fabricmc.fabric.api.biome.v1.ModificationPhase.REMOVALS,net.fabricmc.fabric.api.biome.v1.BiomeSelectors.all(),
                context->context.getMobSpawnSettings().removeSpawnsOfEntityType(net.minecraft.world.entity.EntityTypes.GLOW_SQUID));
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.create(net.minecraft.resources.Identifier.parse("primitive_survival:no_glow_lichen"))
            .add(net.fabricmc.fabric.api.biome.v1.ModificationPhase.POST_PROCESSING,net.fabricmc.fabric.api.biome.v1.BiomeSelectors.all(),
                context->context.getGenerationSettings().removeFeature(CavePlacements.GLOW_LICHEN));
        ITEMS.put(dev.primitivesurvival.brewing.HerbPlants.SEEDS,dev.primitivesurvival.brewing.BrewingItems.EMMER);
        ITEMS.put(dev.primitivesurvival.brewing.BrewingItems.SPROUTED,dev.primitivesurvival.brewing.BrewingItems.MALT);
        ITEMS.put(dev.primitivesurvival.brewing.Brewing.VAT.asItem(),ModItems.FIRED_POT);
        ITEMS.put(dev.primitivesurvival.brewing.BrewingItems.WORT,dev.primitivesurvival.brewing.BrewingItems.FILLED_POT);
        ITEMS.put(dev.primitivesurvival.brewing.BrewingItems.BEER,dev.primitivesurvival.brewing.BrewingItems.FILLED_POT);
        ITEMS.put(dev.primitivesurvival.brewing.BrewingItems.MEAD,dev.primitivesurvival.brewing.BrewingItems.FILLED_POT);
        ITEMS.put(dev.primitivesurvival.brewing.HerbPlants.GINSENG.asItem(),dev.primitivesurvival.brewing.BrewingItems.GINSENG);
        ITEMS.put(ModItems.WOODEN_WEDGE,ModItems.KINDLING);
        ITEMS.put(Items.CAMPFIRE,dev.primitivesurvival.fire.Campfires.ITEM);ITEMS.put(Items.TORCH,Torches.ITEM);ITEMS.put(Items.STONE_AXE,ModItems.STONE_AXE);ITEMS.put(Items.STONE_PICKAXE,ModItems.STONE_HAMMER);
        ITEMS.put(Items.STONE_SPEAR,ModItems.STONE_SPEAR);
        ITEMS.put(Items.GOAT_HORN,ModItems.MOUFLON_HORN);
        ITEMS.put(Items.SHIELD,ModItems.PRIMITIVE_SHIELD);
        ITEMS.put(Items.FURNACE,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.SMALL].asItem());
        ITEMS.put(Items.SMOKER,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.SMALL].asItem());
        ITEMS.put(Items.BLAST_FURNACE,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.LARGE].asItem());
        for(int i=0;i<3;i++)ITEMS.put(dev.primitivesurvival.metallurgy.Facilities.BLOCKS[i].asItem(),dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.LARGE].asItem());
        for(var value:net.minecraft.core.registries.BuiltInRegistries.BLOCK)if(value instanceof BedBlock && value!=dev.primitivesurvival.equipment.FiberBed.BLOCK)block(value,dev.primitivesurvival.equipment.FiberBed.BLOCK);
        ITEMS.put(Items.STICK,ModItems.BRANCH);ITEMS.put(Items.FLINT,ModItems.CHERT_PEBBLE);
        BLOCKS.put(Blocks.TORCH,Torches.STANDING);BLOCKS.put(Blocks.WALL_TORCH,Torches.WALL);
        block(Blocks.GRANITE,Geology.ROCKS.get("granite"));block(Blocks.BASALT,Geology.ROCKS.get("basalt"));
        block(Blocks.OBSIDIAN,Geology.ROCKS.get("obsidian"));block(Blocks.SANDSTONE,Geology.ROCKS.get("sandstone"));
        BLOCKS.put(Geology.ORES.get("quartz_vein"),Geology.ROCKS.get("granite"));ITEMS.put(Geology.ORES.get("quartz_vein").asItem(),Items.QUARTZ);
        block(Blocks.IRON_ORE,Geology.ORES.get("hematite_ore"));
        block(Geology.ORES.get("copper_vein"),Blocks.COPPER_ORE);
        block(Blocks.REDSTONE_ORE,Blocks.STONE);
        for(var ore:List.of(Blocks.DEEPSLATE_COAL_ORE,Blocks.DEEPSLATE_COPPER_ORE,Blocks.DEEPSLATE_IRON_ORE,Blocks.DEEPSLATE_GOLD_ORE,
            Blocks.DEEPSLATE_REDSTONE_ORE,Blocks.DEEPSLATE_LAPIS_ORE,Blocks.DEEPSLATE_DIAMOND_ORE,Blocks.DEEPSLATE_EMERALD_ORE))block(ore,Blocks.DEEPSLATE);
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.create(net.minecraft.resources.Identifier.parse("primitive_survival:no_vanilla_structural_features"))
            .add(net.fabricmc.fabric.api.biome.v1.ModificationPhase.REMOVALS,net.fabricmc.fabric.api.biome.v1.BiomeSelectors.foundInOverworld(),context->{
                var generation=context.getGenerationSettings();for(var step:net.minecraft.world.level.levelgen.GenerationStep.Decoration.values())for(var feature:List.copyOf(generation.getFeatures(step))){
                    var key=feature.unwrapKey().orElse(null);if(key==null||!key.identifier().getNamespace().equals("minecraft"))continue;
                    String name=key.identifier().getPath();if(name.startsWith("monster_room")||name.equals("desert_well")||name.startsWith("fossil_"))generation.removeFeature(key);
                }
            });
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.create(net.minecraft.resources.Identifier.parse("primitive_survival:no_natural_sculk"))
            .add(net.fabricmc.fabric.api.biome.v1.ModificationPhase.REMOVALS,net.fabricmc.fabric.api.biome.v1.BiomeSelectors.all(),context->{
                var generation=context.getGenerationSettings();
                for(var step:net.minecraft.world.level.levelgen.GenerationStep.Decoration.values())for(var feature:List.copyOf(generation.getFeatures(step))){
                    var key=feature.unwrapKey().orElse(null);
                    if(key!=null&&key.identifier().getNamespace().equals("minecraft")&&key.identifier().getPath().startsWith("sculk_"))generation.removeFeature(key);
                }
            });
        ServerChunkEvents.CHUNK_LOAD.register((world,chunk,fresh)->migrate(world,chunk));
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player,level,hand,hit)->{
            if(level instanceof ServerLevel world && legacyHearth(level.getBlockState(hit.getBlockPos()))) {
                migrateHearth(world.getChunkAt(hit.getBlockPos()),hit.getBlockPos());
                if(world.getBlockEntity(hit.getBlockPos()) instanceof dev.primitivesurvival.metallurgy.FacilityBlockEntity hearth)player.openMenu(hearth);
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be,world)->{if(be instanceof Container c)CONTAINERS.computeIfAbsent(world,k->Collections.newSetFromMap(new IdentityHashMap<>())).add(c);});
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be,world)->{var set=CONTAINERS.get(world);if(set!=null)set.remove(be);});
        ServerLifecycleEvents.SERVER_STOPPED.register(server->CONTAINERS.clear());
        ServerEntityEvents.ENTITY_LOAD.register((entity,world)->{
            if(entity instanceof ItemEntity item)itemEntity(item);
            if(entity instanceof net.minecraft.world.entity.LivingEntity living)for(var slot:net.minecraft.world.entity.EquipmentSlot.values())if(needs(living.getItemBySlot(slot)))living.setItemSlot(slot,convertSplit(living.getItemBySlot(slot),s->Block.popResource(world,living.blockPosition(),s)));
            if(entity instanceof Container c)CONTAINERS.computeIfAbsent(world,k->Collections.newSetFromMap(new IdentityHashMap<>())).add(c);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity,world)->{if(entity instanceof Container c){var set=CONTAINERS.get(world);if(set!=null)set.remove(c);}});
        ServerTickEvents.END_SERVER_TICK.register(server->{
            // Player-visible stacks are normalized immediately; unopened loot remains lazy.
            for(var player:server.getPlayerList().getPlayers()){
                container(player.getInventory(),player.level(),player.blockPosition());
                container(player.getEnderChestInventory(),player.level(),player.blockPosition());
                container(dev.primitivesurvival.storage.MaterialPouch.get(player),player.level(),player.blockPosition());
                container(player.inventoryMenu.getCraftSlots(),player.level(),player.blockPosition());
                var shield=dev.primitivesurvival.equipment.ArmShield.get(player);if(needs(shield))dev.primitivesurvival.equipment.ArmShield.set(player,convert(shield));
                for(var slot:player.containerMenu.slots)if(needs(slot.getItem()))slot.set(convertSplit(slot.getItem(),s->Block.popResource(player.level(),player.blockPosition(),s)));
                if(needs(player.containerMenu.getCarried()))player.containerMenu.setCarried(convertSplit(player.containerMenu.getCarried(),s->Block.popResource(player.level(),player.blockPosition(),s)));
            }
            if(server.getTickCount()%20==0)CONTAINERS.forEach((world,set)->new ArrayList<>(set).forEach(c->{
                if(c instanceof RandomizableContainer loot&&loot.getLootTable()!=null)return;
                var pos=c instanceof net.minecraft.world.level.block.entity.BlockEntity be?be.getBlockPos():c instanceof net.minecraft.world.entity.Entity entity?entity.blockPosition():BlockPos.ZERO;
                container(c,world,pos);
            }));
        });
    }
    public static ItemStack convert(ItemStack stack){
        var item=ITEMS.get(stack.getItem());if(item==null)return stack;
        int oldMaximum=stack.getMaxDamage(),oldDamage=stack.getDamageValue();
        var result=stack.transmuteCopy(item);if(result.isDamageableItem())result.setDamageValue(oldMaximum>0?(int)((long)oldDamage*result.getMaxDamage()/oldMaximum):0);
        else result.remove(net.minecraft.core.component.DataComponents.DAMAGE);
        if(item==ModItems.MOUFLON_HORN)result.remove(net.minecraft.core.component.DataComponents.INSTRUMENT);
        if(item==dev.primitivesurvival.brewing.BrewingItems.FILLED_POT){
            String stage=stack.is(dev.primitivesurvival.brewing.BrewingItems.WORT)?"ferment_beer":stack.is(dev.primitivesurvival.brewing.BrewingItems.MEAD)?"mead":"beer";
            dev.primitivesurvival.brewing.PotBrews.set(result,new dev.primitivesurvival.brewing.PotBrew(stage,600,stage.equals("ferment_beer")?0:2400,-1,600,2400));
        }
        Torches.start(result);return result;
    }
    public static ItemStack convertSplit(ItemStack stack,Consumer<ItemStack> excess){
        return deep(stack,excess,0);
    }
    public static boolean needs(ItemStack stack){return needs(stack,0);}
    private static boolean needs(ItemStack stack,int depth){
        if(removed(stack.getItem()))return true;if(depth>=16)return false;
        var contents=stack.get(net.minecraft.core.component.DataComponents.CONTAINER);var bundle=stack.get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
        return contents!=null&&contents.itemCopies().anyMatch(s->needs(s,depth+1))||bundle!=null&&bundle.itemCopies().anyMatch(s->needs(s,depth+1));
    }
    private static ItemStack deep(ItemStack stack,Consumer<ItemStack> excess,int depth){
        if(depth>=16||!needs(stack,depth))return stack;var result=convert(stack);
        int count=result.getCount(),maximum=result.getMaxStackSize();result.setCount(Math.min(count,maximum));
        for(int left=count-maximum;left>0;left-=maximum)excess.accept(result.copyWithCount(Math.min(left,maximum)));
        var contents=result.get(net.minecraft.core.component.DataComponents.CONTAINER);
        if(contents!=null){
            int capacity=result.getItem() instanceof BlockItem block&&block.getBlock() instanceof ShulkerBoxBlock?27:contents.size();
            var items=net.minecraft.core.NonNullList.withSize(capacity,ItemStack.EMPTY);contents.copyInto(items);var overflow=new ArrayList<ItemStack>();
            for(int i=0;i<items.size();i++)items.set(i,deep(items.get(i),overflow::add,depth+1));
            for(var item:overflow){for(int i=0;i<items.size();i++)if(items.get(i).isEmpty()){items.set(i,item);item=ItemStack.EMPTY;break;}if(!item.isEmpty())excess.accept(item);}
            if(result==stack)result=stack.copy();result.set(net.minecraft.core.component.DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.fromItems(items));
        }
        var bundle=result.get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
        if(bundle!=null){
            var items=new ArrayList<ItemStack>();for(var item:bundle.itemCopies().toList())items.add(deep(item,items::add,depth+1));
            var mutable=new net.minecraft.world.item.component.BundleContents.Mutable();
            for(int i=items.size()-1;i>=0;i--){var item=items.get(i);int before=item.getCount(),inserted=mutable.tryInsert(item);if(item.getCount()==before)item.shrink(inserted);if(!item.isEmpty())excess.accept(item);}
            if(result==stack)result=stack.copy();result.set(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS,mutable.toImmutable());
        }
        return result;
    }
    public static Consumer<ItemStack> loot(Consumer<ItemStack> consumer){return stack->consumer.accept(convertSplit(stack,consumer));}
    public static void itemEntity(ItemEntity entity){
        if(entity.level().isClientSide()||!needs(entity.getItem()))return;
        entity.setItem(convertSplit(entity.getItem(),stack->{var other=new ItemEntity(entity.level(),entity.getX(),entity.getY(),entity.getZ(),stack);other.setDeltaMovement(entity.getDeltaMovement());other.setDefaultPickUpDelay();entity.level().addFreshEntity(other);}));
    }
    private static void container(Container container,ServerLevel world,BlockPos pos){
        for(int i=0;i<container.getContainerSize();i++){
            var before=container.getItem(i);if(!needs(before))continue;
            List<ItemStack> extra=new ArrayList<>();container.setItem(i,convertSplit(before,extra::add));
            for(var stack:extra){for(int j=0;j<container.getContainerSize();j++)if(container.getItem(j).isEmpty()){container.setItem(j,stack);stack=ItemStack.EMPTY;break;}if(!stack.isEmpty())Block.popResource(world,pos,stack);}
            container.setChanged();
        }
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    public static BlockState state(BlockState original){
        var quartz=Geology.ORES.get("quartz_vein");if(quartz!=null&&original.is(quartz)&&original.hasProperty(Geology.ORE_HOST))return Geology.rock(original.getValue(Geology.ORE_HOST)).defaultBlockState();
        var replacement=BLOCKS.get(original.getBlock());if(replacement==null)return original;
        var result=replacement.defaultBlockState();for(Property property:original.getProperties())if(result.hasProperty(property))result=result.setValue(property,original.getValue(property));return result;
    }
    public static int migrate(ServerLevel world,LevelChunk chunk){
        int changed=0;var pos=new BlockPos.MutableBlockPos();var sections=chunk.getSections();
        // Migrate occupied facilities before ordinary palette normalization; every old stack keeps its components.
        for(var at:new ArrayList<>(chunk.getBlockEntities().keySet()))if(legacyHearth(chunk.getBlockState(at))){migrateHearth(chunk,at);changed++;}
        for(int section=0;section<sections.length;section++){
            if(!sections[section].maybeHas(state->replaced(state)||state.is(Pines.RESIN)))continue;
            int y0=world.getMinY()+section*16;
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<16;y++){
                var before=sections[section].getBlockState(x,y,z);if(!replaced(before)&&!before.is(Pines.RESIN))continue;
                pos.set(chunk.getPos().getMinBlockX()+x,y0+y,chunk.getPos().getMinBlockZ()+z);
                if(before.is(Pines.RESIN)){if(Pines.migrateResin(world,chunk,pos))changed++;continue;}
                // CHUNK_LOAD runs before its future completes. Asking Level for this chunk here deadlocks.
                // Direct chunk writes update palettes, heightmaps and block entities before its first packet/save.
                chunk.setBlockState(pos,state(before),Block.UPDATE_CLIENTS);changed++;
            }
        }
        return changed;
    }
    public static boolean legacyHearth(BlockState state) {
        return state.is(Blocks.FURNACE)||state.is(Blocks.SMOKER)||state.is(Blocks.BLAST_FURNACE) || state.getBlock() instanceof dev.primitivesurvival.metallurgy.Facilities.FacilityBlock block && block.station<3;
    }
    public static void migrateHearth(LevelChunk chunk,BlockPos pos) {
        var oldState=chunk.getBlockState(pos);
        var old=chunk.getBlockEntity(pos);if(!(old instanceof Container source))return;
        var copies=new ArrayList<ItemStack>();for(int i=0;i<source.getContainerSize();i++)copies.add(source.getItem(i).copy());
        var saved=old.saveWithFullMetadata(chunk.getLevel().registryAccess());
        int burn=0;String selected="";int batch=0;
        if(old instanceof dev.primitivesurvival.metallurgy.FacilityBlockEntity facility){burn=facility.burn;selected=facility.selected;batch=facility.batch;}
        if(old instanceof dev.primitivesurvival.furnace.FurnaceAccess furnace){burn=furnace.primitive$data().get(0);selected=furnace.primitive$recipe().replace("primitive_survival:furnace/","primitive_survival:hearth/");}
        source.clearContent();
        var replacement=dev.primitivesurvival.metallurgy.Facilities.BLOCKS[dev.primitivesurvival.metallurgy.Facilities.LARGE];
        var facing=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        chunk.setBlockState(pos,replacement.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,burn>0)
            .setValue(facing,oldState.hasProperty(facing)?oldState.getValue(facing):net.minecraft.core.Direction.NORTH),Block.UPDATE_CLIENTS);
        var target=(dev.primitivesurvival.metallurgy.FacilityBlockEntity)chunk.getBlockEntity(pos);
        if(target==null) { target=new dev.primitivesurvival.metallurgy.FacilityBlockEntity(pos,chunk.getBlockState(pos));chunk.setBlockEntity(target); }
        if(old instanceof dev.primitivesurvival.metallurgy.FacilityBlockEntity)for(int i=0;i<copies.size();i++)target.setItem(i,copies.get(i));
        else {
            target.setItem(4,copies.get(0));target.setItem(9,copies.get(2));target.setItem(10,copies.get(1));
            for(int i=3;i<copies.size();i++)target.setItem(8+i,copies.get(i));
        }
        target.burn=burn;target.totalBurn=burn;target.selected=selected;target.batch=batch;target.setChanged();
        if(old instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity)target.restoreNativeAwards(saved,(ServerLevel)chunk.getLevel());
    }
}
