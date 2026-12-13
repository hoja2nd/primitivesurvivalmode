package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;

public final class MapCraftRevisionGameTests {
    private static void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    @GameTest public void obsidianSoundsLikeGlassAndSeparatesHammerPickProducts(GameTestHelper h){
        var rock=dev.primitivesurvival.world.Geology.ROCKS.get("obsidian");
        var sound=rock.defaultBlockState().getSoundType();var glass=SoundType.GLASS;
        check(h,sound.getHitSound().equals(glass.getHitSound())&&sound.getBreakSound().equals(glass.getBreakSound()),"Obsidian hit and break use glass sounds");
        var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));
        var at=h.absolutePos(new BlockPos(2,2,2));
        var loot=Block.getDrops(rock.defaultBlockState(),h.getLevel(),at,null,p,p.getMainHandItem());
        check(h,loot.size()==1&&loot.getFirst().is(rock.asItem())&&loot.getFirst().getCount()==1,"Pickaxe preserves the obsidian block");
        var hammerLoot=Block.getDrops(rock.defaultBlockState(),h.getLevel(),at,null,p,new ItemStack(ModItems.IRON_HAMMER));
        check(h,hammerLoot.size()==1&&hammerLoot.getFirst().is(ModItems.OBSIDIAN_PEBBLE),"Hammer yields only an obsidian pebble");
        h.getLevel().setBlock(at,rock.defaultBlockState(),3);check(h,p.gameMode.destroyBlock(at),"Native iron pickaxe mines obsidian");
        h.runAfterDelay(2,()->{
            var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(2));
            check(h,drops.size()==1&&drops.getFirst().getItem().is(rock.asItem())&&drops.getFirst().getItem().getCount()==1,"Actual pickaxe mining yields one block without a pebble");h.succeed();
        });
    }
    @GameTest public void gravelHasNoPebblesIncludingVanillaFlintAndRealBreakCallbacks(GameTestHelper h){
        var p=player(h);var pos=h.absolutePos(new BlockPos(2,2,2));
        for(int i=0;i<100;i++)for(var drop:Block.getDrops(Blocks.GRAVEL.defaultBlockState(),h.getLevel(),pos,null,p,ItemStack.EMPTY))
            check(h,drop.is(Items.GRAVEL),"Gravel loot has only gravel, including the old flint chance");
        h.getLevel().setBlock(pos,Blocks.GRAVEL.defaultBlockState(),3);
        check(h,p.gameMode.destroyBlock(pos),"Actual survival block break succeeds");
        h.runAfterDelay(2,()->{
            var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2));
            check(h,!drops.isEmpty()&&drops.stream().allMatch(e->e.getItem().is(Items.GRAVEL)),"After-break callback adds no granite or other pebble");h.succeed();
        });
    }
    @GameTest public void graniteAndQuartziteCraftDurableHammersAndRetainNativeWear(GameTestHelper h){
        int[] durability={5,192,224,160,160};Item[] materials={ModItems.STONE_PEBBLE,ModItems.GRANITE_PEBBLE,ModItems.QUARTZITE_PEBBLE,ModItems.BASALT_PEBBLE,ModItems.HORNFELS_PEBBLE};
        String[] rocks={"stone","granite","quartzite","basalt","hornfels"};
        for(int n=0;n<materials.length;n++){
            var p=player(h);p.getInventory().setItem(0,new ItemStack(materials[n]));p.getInventory().setItem(1,new ItemStack(ModItems.BRANCH));
            p.getInventory().setItem(2,new ItemStack(ModItems.ROPE));p.getInventory().setItem(3,new ItemStack(ModItems.STONE_KNIFE));
            check(h,ToolFunctions.of(new ItemStack(materials[n])).contains("stone_hammer"),"Every hard striking stone including quartzite satisfies function tags");
            check(h,HandCrafting.select(p,"primitive_survival:stone_hammer").isEmpty(),"Book automatically places selected material");
            check(h,p.inventoryMenu.getResultSlot().getItem().getMaxDamage()==durability[n],"Server preview reflects actual head material");
            check(h,StoneHammerItem.material(p.inventoryMenu.getResultSlot().getItem()).equals(rocks[n]),"Server preview identifies the selected rock");
            check(h,HandCrafting.craft(p,"primitive_survival:stone_hammer",1,Map.of()).equals("crafted:1"),"Actual recipe consumes materials atomically");
            ItemStack hammer=ItemStack.EMPTY;for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(ModItems.STONE_HAMMER))hammer=p.getInventory().getItem(i);
            check(h,!hammer.isEmpty()&&hammer.getMaxDamage()==durability[n],"Crafted hammer retains material-specific native maximum durability");
            check(h,rocks[n].equals(hammer.get(ModComponents.STONE_MATERIAL))&&hammer.getHoverName().getString().contains("("),"Crafted name includes its real rock in parentheses");
            hammer.setDamageValue(durability[n]-2);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,hammer);
            hammer.hurtAndBreak(1,p,net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            check(h,hammer.getDamageValue()==durability[n]-1,"Wear consumes the same rate for each material");
            var saved=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,p.registryAccess());p.saveWithoutId(saved);
            var restored=player(h);restored.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,restored.registryAccess(),saved.buildResult()));
            check(h,restored.getMainHandItem().getMaxDamage()==durability[n]&&restored.getMainHandItem().getDamageValue()==durability[n]-1,"Wear and head strength survive player save/load");
            check(h,rocks[n].equals(restored.getMainHandItem().get(ModComponents.STONE_MATERIAL)),"Exact head material persists even when basalt and hornfels have equal strength");
            hammer.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("My hammer"));
            check(h,hammer.getHoverName().getString().equals("My hammer"),"Player-given names retain precedence");
        }
        var legacy=new ItemStack(ModItems.STONE_HAMMER);legacy.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE,160);
        check(h,StoneHammerItem.material(legacy).equals("unknown"),"Ambiguous old hammers never invent a material");
        h.succeed();
    }
    @GameTest public void hammerBookPrefersDurabilityAndKeepsManualHeadSelection(GameTestHelper h){
        var p=player(h);
        String recipe="primitive_survival:stone_hammer";
        p.getInventory().setItem(0,new ItemStack(ModItems.STONE_PEBBLE,2));
        p.getInventory().setItem(1,new ItemStack(ModItems.HORNFELS_PEBBLE));
        p.getInventory().setItem(2,new ItemStack(ModItems.BASALT_PEBBLE));
        p.getInventory().setItem(3,new ItemStack(ModItems.GRANITE_PEBBLE));
        p.getInventory().setItem(4,new ItemStack(ModItems.BRANCH,6));
        p.getInventory().setItem(5,new ItemStack(ModItems.ROPE,6));
        p.getInventory().setItem(6,new ItemStack(ModItems.STONE_KNIFE));
        dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(30,new ItemStack(ModItems.QUARTZITE_PEBBLE));
        var grid=p.inventoryMenu.getCraftSlots();
        var strongest=List.of(ModItems.QUARTZITE_PEBBLE,ModItems.GRANITE_PEBBLE,ModItems.BASALT_PEBBLE,ModItems.HORNFELS_PEBBLE,ModItems.STONE_PEBBLE);
        int[] durability={224,192,160,160,5};
        for(int i=0;i<strongest.size();i++){
            check(h,HandCrafting.select(p,recipe).isEmpty(),"Book selects an eligible head");
            check(h,grid.getItem(1).is(strongest.get(i))&&p.inventoryMenu.getResultSlot().getItem().getMaxDamage()==durability[i],"Book uses the most durable available head");
            if(i==0){
                check(h,HandCrafting.select(p,recipe).isEmpty()&&grid.getItem(1).is(ModItems.QUARTZITE_PEBBLE)&&grid.getItem(1).getCount()==1,"Extra click keeps the lone quartzite instead of replacing it with common stones");
            }
            check(h,HandCrafting.craft(p,recipe,1,Map.of()).equals("crafted:1"),"Prepared hammer can be crafted");
        }
        check(h,p.getInventory().getItem(6).getDamageValue()==5,"Only completed hammers wear the knife");
        p.getInventory().setItem(7,new ItemStack(ModItems.QUARTZITE_PEBBLE));
        grid.setItem(1,new ItemStack(ModItems.STONE_PEBBLE));
        grid.setItem(4,new ItemStack(ModItems.ROPE));
        grid.setItem(7,new ItemStack(ModItems.BRANCH));
        HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().getMaxDamage()==5&&p.getInventory().getItem(7).is(ModItems.QUARTZITE_PEBBLE),"Manual crafting uses the rock placed in the grid");
        grid.getItem(1).setCount(64);
        grid.getItem(4).setCount(64);
        grid.getItem(7).setCount(64);
        ((SelectedRecipe)p.inventoryMenu).primitive$batch(64);
        check(h,HandCrafting.select(p,recipe).isEmpty()&&p.inventoryMenu.getResultSlot().getItem().getMaxDamage()==224,"A stronger head takes priority even when the previous batch was full");
        h.succeed();
    }
    @GameTest public void realPickaxeMiningKeepsStoneGraniteAndQuartziteBlocks(GameTestHelper h){
        var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));
        var at=h.absolutePos(new BlockPos(1,2,1));
        Block[] blocks={Blocks.STONE,dev.primitivesurvival.world.Geology.ROCKS.get("granite"),dev.primitivesurvival.world.Geology.ROCKS.get("quartzite")};
        for(int i=0;i<blocks.length;i++){var pos=at.offset(i*2,0,0);h.getLevel().setBlock(pos,blocks[i].defaultBlockState(),3);check(h,p.gameMode.destroyBlock(pos),"Native rock mining succeeds");}
        h.runAfterDelay(2,()->{
            var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(6));
            for(Item item:new Item[]{Items.STONE,dev.primitivesurvival.world.Geology.ROCKS.get("granite").asItem(),dev.primitivesurvival.world.Geology.ROCKS.get("quartzite").asItem()})
                check(h,drops.stream().anyMatch(e->e.getItem().is(item)),"Pickaxe yields each actual rock block");
            check(h,drops.stream().noneMatch(e->e.getItem().is(ModItems.CHERT_PEBBLE)),"Ordinary stone no longer creates chert");h.succeed();
        });
    }
    @GameTest public void woodenSpearsAreQuarterDurabilityAndStackedFlakesWearOnActualCombatHook(GameTestHelper h){
        check(h,new ItemStack(Items.WOODEN_SPEAR).getMaxDamage()==15&&new ItemStack(ModItems.FIRE_HARDENED_SPEAR).getMaxDamage()==24,"59/4 rounds to 15; hardened 96/4 is 24");
        var p=player(h);var target=net.minecraft.world.entity.EntityTypes.COW.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var flakes=new ItemStack(ModItems.CHERT_FLAKE,3);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,flakes);
        check(h,flakes.getMaxStackSize()==64&&ToolWear.maximum(flakes)==16,"Flakes retain stacking with sixteen uses per active flake");
        for(int i=0;i<15;i++){check(h,flakes.hurtEnemy(target,p),"Native weapon hook recognizes flake");flakes.postHurtEnemy(target,p);}
        check(h,flakes.getCount()==3&&ToolWear.damage(flakes)==15&&flakes.isBarVisible(),"Fifteen hits wear only one flake");
        var split=flakes.split(1);check(h,ToolWear.damage(split)==15&&ToolWear.damage(flakes)==0,"Splitting cannot clone active wear");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,split);split.postHurtEnemy(target,p);
        check(h,split.isEmpty()&&!p.getInventory().contains(s->s.is(ModItems.KINDLING)),"Sixteenth hit consumes one flake without making wooden fuel");
        check(h,flakes.getCount()==2&&ToolWear.damage(flakes)==0,"Remaining flakes start fresh");h.succeed();
    }
    @GameTest public void specifiedShieldAndBedLayoutsAutoFillAndRejectWrongCells(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(Items.OAK_PLANKS,3));p.getInventory().setItem(1,new ItemStack(ModItems.METAL_NAIL,2));
        check(h,HandCrafting.select(p,"primitive_survival:shield").isEmpty(),"Shield selection auto-fills");
        for(int slot=0;slot<9;slot++)check(h,slot==1||slot==4||slot==7?p.inventoryMenu.getCraftSlots().getItem(slot).is(Items.OAK_PLANKS):slot==3||slot==5?p.inventoryMenu.getCraftSlots().getItem(slot).is(ModItems.METAL_NAIL):p.inventoryMenu.getCraftSlots().getItem(slot).isEmpty(),"Shield has middle plank column and two side nails");
        var grid=p.inventoryMenu.getCraftSlots();var a=grid.getItem(1);grid.setItem(1,grid.getItem(3));grid.setItem(3,a);
        check(h,HandCrafting.craft(p,"primitive_survival:shield",1,Map.of()).equals("wrong_layout"),"Wrong nail column consumes nothing");
        a=grid.getItem(1);grid.setItem(1,grid.getItem(3));grid.setItem(3,a);
        check(h,HandCrafting.craft(p,"primitive_survival:shield",1,Map.of()).equals("crafted:1")&&p.getInventory().contains(s->s.is(ModItems.PRIMITIVE_SHIELD)),"Shield uses exactly three planks and two nails and produces the mod shield");
        var b=player(h);b.getInventory().setItem(0,new ItemStack(ModItems.ROPE,2));b.getInventory().setItem(1,new ItemStack(ModItems.PLANT_FIBER,3));b.getInventory().setItem(2,new ItemStack(Items.SPRUCE_PLANKS,2));
        check(h,HandCrafting.select(b,"primitive_survival:bed").isEmpty(),"Bed selection auto-fills alternative plank type");
        Item[] expected={ModItems.ROPE,Items.AIR,ModItems.ROPE,ModItems.PLANT_FIBER,ModItems.PLANT_FIBER,ModItems.PLANT_FIBER,Items.SPRUCE_PLANKS,Items.AIR,Items.SPRUCE_PLANKS};
        for(int slot=0;slot<9;slot++)check(h,b.inventoryMenu.getCraftSlots().getItem(slot).is(expected[slot]),"Bed cell "+(slot+1));
        check(h,HandCrafting.craft(b,"primitive_survival:bed",1,Map.of()).equals("crafted:1")&&b.getInventory().contains(s->s.is(dev.primitivesurvival.equipment.FiberBed.ITEM)),"Bed produces the distinct mod fiber bed");h.succeed();
    }
    @GameTest public void graniteLitterReachesForestFloorAndReflectsObservedBedrock(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));var level=h.getLevel();
        for(int depth=1;depth<=6;depth++)level.setBlock(at.below(depth),dev.primitivesurvival.world.Geology.ROCKS.get("granite").defaultBlockState(),3);
        level.setBlock(at.below(),Blocks.GRASS_BLOCK.defaultBlockState(),3);level.setBlock(at,Blocks.AIR.defaultBlockState(),3);
        level.setBlock(at.above(),Blocks.AIR.defaultBlockState(),3);level.setBlock(at.above(2),Blocks.OAK_LEAVES.defaultBlockState(),3);level.setBlock(at.above(3),Blocks.AIR.defaultBlockState(),3);
        check(h,dev.primitivesurvival.world.SurfaceResources.SurfaceFeature.INSTANCE.place(level,level.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(1),at.above(3)),"Pebble placement walks down from canopy");
        check(h,level.getBlockState(at).is(dev.primitivesurvival.world.SurfaceResources.GRANITE)&&level.getBlockState(at.above(2)).is(Blocks.OAK_LEAVES),"Granite litter lies on forest soil and preserves canopy");h.succeed();
    }
}
