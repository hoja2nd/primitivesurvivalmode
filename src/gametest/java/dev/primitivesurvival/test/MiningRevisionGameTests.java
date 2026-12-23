package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

public final class MiningRevisionGameTests {
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h,Item tool){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(tool));p.setOnGround(true);return p;}
    @GameTest public void stoneFractureGroupsIgnoreHostAndKeepMetalPerformanceAndOreLoot(GameTestHelper h){
        var p=player(h,ModItems.STONE_HAMMER);var at=h.absolutePos(new BlockPos(2,2,2));
        var groups=List.of(
            List.of("primitive_survival:galena_ore","primitive_survival:halite_ore","minecraft:coal_ore","minecraft:sulfur"),
            List.of("minecraft:copper_ore","primitive_survival:sphalerite_ore","primitive_survival:opal_ore"),
            List.of("primitive_survival:hematite_ore","primitive_survival:cassiterite_ore","minecraft:gold_ore","primitive_survival:quartz_vein","primitive_survival:garnet_ore","minecraft:diamond_ore"),
            List.of("primitive_survival:ruby_ore","primitive_survival:sapphire_ore","minecraft:emerald_ore"));
        float previousMinimum=Float.MAX_VALUE;
        for(var group:groups){float minimum=Float.MAX_VALUE,maximum=0;
            for(String id:group){var base=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(id)).defaultBlockState();
                for(int host=0;host<(base.hasProperty(Geology.ORE_HOST)?10:1);host++){
                    var state=base.hasProperty(Geology.ORE_HOST)?base.setValue(Geology.ORE_HOST,host):base;
                    var hammer=new ItemStack(ModItems.STONE_HAMMER);p.setItemInHand(InteractionHand.MAIN_HAND,hammer);
                    check(h,SurvivalRules.canBreak(p,state)&&hammer.isCorrectToolForDrops(state),"Ore fracture overrides even a hard host and the native tier: "+id+" host="+host);
                    float progress=state.getDestroyProgress(p,h.getLevel(),at);minimum=Math.min(minimum,progress);maximum=Math.max(maximum,progress);
                    var drops=Block.getDrops(state,h.getLevel(),at,null,p,hammer);check(h,!drops.isEmpty(),"Every requested ore produces real loot: "+id);
                    if(id.equals("primitive_survival:halite_ore"))check(h,drops.size()==1&&drops.getFirst().is(Minerals.HALITE)&&drops.getFirst().getCount()>=4&&drops.getFirst().getCount()<=9,"Halite yields4..9 powder without host");
                    else if(id.equals("primitive_survival:hematite_ore"))check(h,drops.size()==1&&drops.getFirst().is(ModItems.HEMATITE)&&drops.getFirst().getCount()==1,"Hematite yields ore without a host pebble");
                    else if(!id.equals("minecraft:sulfur")){
                        check(h,drops.size()==2,"Handled ore hammer retains one mineral and one host fragment: "+id);
                        if(state.hasProperty(Geology.ORE_HOST))check(h,drops.getLast().is(RecipeCatalog.item("primitive_survival:"+net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(Geology.rock(host)).getPath()+"_pebble")),"Fragment follows actual hosted state, without preventing mining");
                    }
                    for(Item metal:List.of(ModItems.IRON_HAMMER,Items.IRON_PICKAXE)){
                        var stack=new ItemStack(metal);p.setItemInHand(InteractionHand.MAIN_HAND,stack);
                        check(h,stack.getDestroySpeed(state)==(metal==ModItems.IRON_HAMMER?8:6)&&state.getDestroyProgress(p,h.getLevel(),at)>progress,"Existing metal speed and mining advantage remain: "+id);
                        if(id.equals("primitive_survival:hematite_ore")){
                            var metalDrops=Block.getDrops(state,h.getLevel(),at,null,p,stack);
                            check(h,metalDrops.size()==1&&metalDrops.getFirst().is(ModItems.HEMATITE)&&metalDrops.getFirst().getCount()==1,"Metal tools also yield only hematite");
                        }
                    }
                }
            }
            check(h,maximum<previousMinimum,"All ore speeds in successive groups are strictly slower after actual hardness is applied");previousMinimum=minimum;
        }
        var diamond=Block.getDrops(Blocks.DIAMOND_ORE.defaultBlockState(),h.getLevel(),at,null,p,new ItemStack(ModItems.STONE_HAMMER));
        check(h,diamond.getFirst().is(Items.DIAMOND)&&diamond.getFirst().getCount()==1&&diamond.getLast().is(ModItems.STONE_PEBBLE),"Kimberlite retains native diamond and uses existing generic matrix fragments, without a new plain rock/item");
        h.succeed();
    }
    @GameTest public void stoneHammerFourHardRocksHaveZeroProgressAndCannotBeBroken(GameTestHelper h){
        var p=player(h,ModItems.STONE_HAMMER);var at=h.absolutePos(new BlockPos(2,2,2));
        var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),connection,p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));
        for(String name:List.of("granite","quartzite","basalt","hornfels")){
            var state=Geology.ROCKS.get(name).defaultBlockState();h.getLevel().setBlock(at,state,3);
            check(h,!SurvivalRules.canBreak(p,state)&&state.getDestroyProgress(p,h.getLevel(),at)==0,"Stone hammer cannot start cracks on "+name);
            check(h,!p.gameMode.destroyBlock(at)&&h.getLevel().getBlockState(at).equals(state),"Authoritative callback rejects even forged completion on "+name);
            check(h,Block.getDrops(state,h.getLevel(),at,null,p,p.getMainHandItem()).isEmpty(),"No forbidden stone-hammer loot");
        }
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        check(h,Blocks.STONE.defaultBlockState().getDestroyProgress(p,h.getLevel(),at)==0&&Blocks.OAK_LOG.defaultBlockState().getDestroyProgress(p,h.getLevel(),at)==0,"Bare hands cannot crack stone or wood");
        var creative=(ServerPlayer)h.makeMockServerPlayer(GameType.CREATIVE);check(h,SurvivalRules.canBreak(creative,Geology.ROCKS.get("hornfels").defaultBlockState()),"Creative retains native instant breaking");h.succeed();
    }
    @GameTest public void hammerAndPickHaveDisjointRockDropsAndActualNativeWear(GameTestHelper h){
        var p=player(h,ModItems.IRON_HAMMER);var at=h.absolutePos(new BlockPos(2,2,2));
        for(Item held:List.of(ModItems.IRON_HAMMER,Items.IRON_PICKAXE)){
            var dirt=Block.getDrops(Blocks.DIRT.defaultBlockState(),h.getLevel(),at,null,p,new ItemStack(held));
            check(h,dirt.size()==1&&dirt.getFirst().is(Items.DIRT),"Holding a mining tool does not erase unrelated dirt/plant loot");
        }
        for(var entry:Geology.ROCKS.entrySet())for(Item tool:List.of(ModItems.IRON_HAMMER,Items.IRON_PICKAXE)){
            var stack=new ItemStack(tool);var state=entry.getValue().defaultBlockState();
            var drops=Block.getDrops(state,h.getLevel(),at,null,p,stack);
            Item expected=tool==Items.IRON_PICKAXE?entry.getValue().asItem():RecipeCatalog.item("primitive_survival:"+entry.getKey()+"_pebble");
            check(h,drops.size()==1&&drops.getFirst().is(expected)&&drops.getFirst().getCount()==1,"Only one correct rock product: "+entry.getKey()+" "+tool);
        }
        for(Item tool:List.of(ModItems.IRON_HAMMER,Items.IRON_PICKAXE)){
            h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(3)).forEach(ItemEntity::discard);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(tool));h.getLevel().setBlock(at,Blocks.STONE.defaultBlockState(),3);
            check(h,p.gameMode.destroyBlock(at),"Actual survival mining");var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(3));
            check(h,drops.size()==1&&drops.getFirst().getItem().is(tool==Items.IRON_PICKAXE?Items.STONE:ModItems.STONE_PEBBLE),"No extra AFTER callback product");
            check(h,p.getMainHandItem().getDamageValue()==1,"Each real break consumes one native wear");
        }h.succeed();
    }
    @GameTest public void oreHammerAddsExactlyTheActualHostWhilePickKeepsOnlyMinerals(GameTestHelper h){
        var p=player(h,ModItems.IRON_HAMMER);var at=h.absolutePos(new BlockPos(2,2,2));
        for(String ore:List.of("cassiterite_ore","galena_ore","sphalerite_ore","cinnabar_ore","quartz_vein","ruby_ore","sapphire_ore","garnet_ore","opal_ore")){
            var base=Geology.ORES.get(ore).defaultBlockState();
            for(int host=0;host<9;host++)if(GeologyPlan.oreHost("primitive_survival:"+ore,host)){
                var state=base.setValue(Geology.ORE_HOST,host);
                var hammer=Block.getDrops(state,h.getLevel(),at,null,p,new ItemStack(ModItems.IRON_HAMMER));var pick=Block.getDrops(state,h.getLevel(),at,null,p,new ItemStack(Items.IRON_PICKAXE));
                check(h,pick.size()==1&&hammer.size()==2&&hammer.getFirst().is(pick.getFirst().getItem()),"Same mineral, with only hammer's extra host: "+ore);
                String rock=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(Geology.rock(host)).getPath();
                check(h,hammer.getLast().is(RecipeCatalog.item("primitive_survival:"+rock+"_pebble"))&&hammer.getLast().getCount()==1,"Correct actual state host "+host);
            }
        }h.succeed();
    }
    @GameTest public void goldCopperUseNativeNuggetsEvenWithSilkAndFortuneAndIronHammerIsStronger(GameTestHelper h){
        var p=player(h,ModItems.IRON_HAMMER);var at=h.absolutePos(new BlockPos(2,2,2));
        for(var ore:List.of(Blocks.GOLD_ORE,Blocks.COPPER_ORE))for(Item tool:List.of(ModItems.IRON_HAMMER,Items.IRON_PICKAXE))for(int enchant=0;enchant<3;enchant++){
            var stack=new ItemStack(tool);if(enchant>0)stack.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchant==1?Enchantments.SILK_TOUCH:Enchantments.FORTUNE),enchant==1?1:3);
            for(int i=0;i<25;i++){
                var drops=Block.getDrops(ore.defaultBlockState(),h.getLevel(),at,null,p,stack);Item nugget=ore==Blocks.COPPER_ORE?Items.COPPER_NUGGET:Items.GOLD_NUGGET;
                check(h,drops.size()==(tool==ModItems.IRON_HAMMER?2:1)&&drops.getFirst().is(nugget),"Native fragment output under all enchantments");
                check(h,drops.getFirst().getCount()>0,"Native loot count retained");
            }
        }
        var stone=Blocks.STONE.defaultBlockState();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));float pick=stone.getDestroyProgress(p,h.getLevel(),at);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.IRON_HAMMER));float hammer=stone.getDestroyProgress(p,h.getLevel(),at);
        check(h,Math.abs(hammer/pick-8F/6)<.0001,"Iron hammer speed 8 versus pickaxe speed 6");h.succeed();
    }
    @GameTest public void ironMiningToolsExtendSavedLifetimesAndBreakAtTheNewLimits(GameTestHelper h) {
        var world = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var nbt = world.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var expectedDurability = Map.of(ModItems.IRON_HAMMER, 2500, Items.IRON_PICKAXE, 1250);
        for (var entry : expectedDurability.entrySet()) {
            Item item = entry.getKey();
            int maximum = entry.getValue();
            var player = player(h, item);
            check(h, player.getMainHandItem().getMaxDamage() == maximum, "New tool has the increased durability: " + item);

            var savedComponents = new CompoundTag();
            savedComponents.putInt("minecraft:damage", 200);
            var saved = new CompoundTag();
            saved.putString("id", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());
            saved.put("components", savedComponents);
            var restored = ItemStack.CODEC.parse(nbt, saved).getOrThrow();
            check(h, restored.getMaxDamage() == maximum && restored.getDamageValue() == 200,
                "A saved prototype-based tool gains the new maximum and keeps its wear: " + item);

            restored.setDamageValue(maximum - 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, restored);
            world.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            check(h, player.gameMode.destroyBlock(pos) && restored.getDamageValue() == maximum - 1
                && !restored.isEmpty(), "Mining uses one durability before the limit: " + item);
            world.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            check(h, player.gameMode.destroyBlock(pos) && restored.isEmpty() && !player.getMainHandItem().is(item),
                "Mining uses the last point of durability and breaks the tool: " + item);
        }
        check(h, new ItemStack(Items.IRON_AXE).getMaxDamage() == 750
            && new ItemStack(Items.IRON_SHOVEL).getMaxDamage() == 500, "Iron axe and shovel use their distinct material baselines");
        h.succeed();
    }
    @GameTest public void lapisMiningYieldsOneMineralAtEveryFortuneLevel(GameTestHelper h) {
        var p=player(h,Items.IRON_PICKAXE);
        var world=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        var bounds=new AABB(pos).inflate(2);
        var enchants=world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (Item item : List.of(Items.IRON_PICKAXE,ModItems.IRON_HAMMER)) {
            for (int level=0;level<=4;level++) {
                boolean silk=level==4;
                var tool=new ItemStack(item);
                if (level>0) tool.enchant(enchants.getOrThrow(silk?Enchantments.SILK_TOUCH:Enchantments.FORTUNE),silk?1:level);
                p.setItemInHand(InteractionHand.MAIN_HAND,tool);
                world.setBlock(pos,Blocks.LAPIS_ORE.defaultBlockState(),3);
                check(h,p.gameMode.destroyBlock(pos)&&world.getBlockState(pos).isAir(),"Actual survival lapis mining succeeds");
                var drops=world.getEntitiesOfClass(ItemEntity.class,bounds);
                Item expected=silk?Items.LAPIS_ORE:Items.LAPIS_LAZULI;
                check(h,drops.stream().filter(e->e.getItem().is(expected)).mapToInt(e->e.getItem().getCount()).sum()==1,
                    "One lapis item or one Silk Touch ore block: "+item+" level="+level);
                boolean hammer=item==ModItems.IRON_HAMMER;
                check(h,drops.size()==(hammer?2:1)&&drops.stream().filter(e->e.getItem().is(ModItems.LIMESTONE_PEBBLE))
                    .mapToInt(e->e.getItem().getCount()).sum()==(hammer?1:0),"Existing hammer host and pickaxe loot remain exact");
                check(h,p.getMainHandItem().getDamageValue()==1,"Each actual break wears its tool once");
                drops.forEach(ItemEntity::discard);
            }
        }
        h.succeed();
    }
    @GameTest public void nineFragmentsRequireHeatAndGridAndPersistAcrossPartialSmelting(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,2,2));
        for(boolean copper:List.of(false,true)){
            h.getLevel().setBlock(at,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);
            Item nugget=copper?Items.COPPER_NUGGET:Items.GOLD_NUGGET,ingot=copper?Items.COPPER_INGOT:Items.GOLD_INGOT;be.selected="primitive_survival:"+(copper?"copper":"gold")+"_ingot";
            for(int i=0;i<9;i++)be.setItem(i,new ItemStack(nugget));
            tick(h,be,240);check(h,be.progress==0&&be.getItem(9).isEmpty(),"Cold nuggets never craft an ingot");
            be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,2));be.setItem(8,ItemStack.EMPTY);tick(h,be,240);check(h,be.getItem(9).isEmpty(),"Eight cells cannot smelt");be.setItem(8,new ItemStack(nugget));
            tick(h,be,100);check(h,be.progress==100&&be.getItem(0).getCount()==1,"No premature material consumption");
            var loaded=(FacilityBlockEntity)BlockEntity.loadStatic(at,be.getBlockState(),be.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());loaded.setLevel(h.getLevel());
            tick(h,loaded,139);check(h,loaded.getItem(9).isEmpty()&&loaded.progress==239,"Partial heat persists");tick(h,loaded,1);
            check(h,loaded.getItem(9).is(ingot)&&loaded.getItem(9).getCount()==1&&java.util.stream.IntStream.range(0,9).allMatch(i->loaded.getItem(i).isEmpty()),"Exactly nine native nuggets smelt once at240ticks");
        }h.succeed();
    }
    private static void tick(GameTestHelper h,FacilityBlockEntity be,int ticks){for(int i=0;i<ticks;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest public void obsidianMatchesActualGlassMiningTimeAndGemsNeverMergeAcrossCells(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(1,3,1));var w=h.getLevel();var obsidian=Geology.ROCKS.get("obsidian").defaultBlockState();
        check(h,obsidian.getDestroySpeed(w,at)==Blocks.GLASS.defaultBlockState().getDestroySpeed(w,at),"Obsidian hardness equals native glass");
        for(Item tool:List.of(ModItems.STONE_HAMMER,ModItems.IRON_HAMMER,Items.IRON_PICKAXE)){
            var p=player(h,tool);float glass=Blocks.GLASS.defaultBlockState().getDestroyProgress(p,w,at);
            check(h,Math.abs(obsidian.getDestroyProgress(p,w,at)-glass)<.000001,"Actual destroy ticks, including tool speed, equal glass for "+tool);
        }
        var edge=new BlockPos((at.getX()&~15)+15,at.getY(),(at.getZ()&~15)+15);var ruby=Geology.ORES.get("ruby_ore").defaultBlockState();var emerald=Blocks.EMERALD_ORE.defaultBlockState();
        for(int x=-2;x<=3;x++)for(int y=-2;y<=2;y++)for(int z=-2;z<=3;z++)w.setBlock(edge.offset(x,y,z),Blocks.STONE.defaultBlockState(),2);
        check(h,Geology.pocketFits(w,edge,ruby,2,true),"Single boundary gem fits");w.setBlock(edge,ruby,2);
        var diagonal=edge.offset(1,1,1);check(h,Geology.pocketFits(w,diagonal,emerald,2,true),"A second diagonal gem may fit across a chunk corner");w.setBlock(diagonal,emerald,2);
        check(h,!Geology.pocketFits(w,edge.east(),ruby,2,true),"Any third connected gem is rejected including mixed species and diagonal chunk borders");
        check(h,Geology.pocketFits(w,edge.offset(3,0,0),ruby,2,true),"A separated visible pocket remains possible");h.succeed();
    }
}
