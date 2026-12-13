package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.furnace.*;
import dev.primitivesurvival.storage.*;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;

public final class InventoryRevisionGameTests {
    private void check(GameTestHelper h, boolean value, String message) { h.assertTrue(value, Component.literal(message)); }
    private ServerPlayer player(GameTestHelper h) { return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL); }
    @GameTest public void manualPlanksAcceptEveryCellAndConsumeOnlyPlacedLogs(GameTestHelper h) {
        for(var log:new Item[]{Items.OAK_LOG,dev.primitivesurvival.world.Pines.LOG.asItem()})for(int cell=0;cell<9;cell++) {
            var p=player(h);p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));
            p.getInventory().setItem(1,new ItemStack(ModItems.GRANITE_PEBBLE));p.getInventory().setItem(2,new ItemStack(log,5));
            var grid=p.inventoryMenu.getCraftSlots();grid.setItem(cell,new ItemStack(log,2));
            Item planks=log==Items.OAK_LOG?Items.OAK_PLANKS:dev.primitivesurvival.world.Pines.PLANKS.asItem();
            check(h,p.inventoryMenu.getResultSlot().getItem().is(planks),"Manual log previews matching planks in cell "+cell);
            check(h,HandCrafting.craft(p,HandCrafting.selected(p),64,Map.of()).equals("crafted:2"),"Manual batch uses only two placed logs");
            check(h,grid.isEmpty()&&p.getInventory().getItem(2).getCount()==5,"Unplaced inventory logs stay intact");
            check(h,p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(planks)).mapToInt(ItemStack::getCount).sum()==8,"Two logs yield exactly eight planks");
            check(h,p.getInventory().getItem(0).getDamageValue()==2&&ToolWear.damage(p.getInventory().getItem(1))==2,"Manual crafting uses existing tool wear");
        }h.succeed();
    }
    @GameTest public void manualCraftStillRequiresToolsAndRejectsForgedRecipeAndExtraItems(GameTestHelper h) {
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();grid.setItem(4,new ItemStack(dev.primitivesurvival.world.Pines.LOG,2));
        String id="primitive_survival:pine_planks";
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"No tools means no manual output");
        check(h,!HandCrafting.craft(p,id,1,Map.of()).startsWith("crafted"),"Server rejects missing tools");
        p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));MaterialPouch.get(p).setItem(0,new ItemStack(ModItems.QUARTZITE_PEBBLE));HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().is(dev.primitivesurvival.world.Pines.PLANKS.asItem()),"Pouch hammer satisfies manual tool condition");
        check(h,HandCrafting.craft(p,"primitive_survival:oak_door",1,Map.of()).equals("select_recipe"),"Client cannot forge a different result");
        grid.setItem(8,new ItemStack(Items.DIRT));
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty()&&HandCrafting.craft(p,id,1,Map.of()).equals("wrong_layout"),"Extra input blocks consumption");
        check(h,grid.getItem(4).getCount()==2&&p.getInventory().getItem(0).getDamageValue()==0,"Rejected requests consume and wear nothing");h.succeed();
    }
    @GameTest public void manualShieldUsesFixedPatternAndCannotCraftHearthOnlyRecipes(GameTestHelper h) {
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();
        for(int slot:new int[]{1,4,7})grid.setItem(slot,new ItemStack(Items.OAK_PLANKS));
        for(int slot:new int[]{3,5})grid.setItem(slot,new ItemStack(ModItems.METAL_NAIL));
        check(h,p.inventoryMenu.getResultSlot().getItem().is(ModItems.PRIMITIVE_SHIELD),"Multi-material manual pattern chooses shield without book");
        check(h,HandCrafting.craft(p,HandCrafting.selected(p),1,Map.of()).equals("crafted:1"),"Manual shield crafts once");
        for(int slot=0;slot<9;slot++)grid.setItem(slot,new ItemStack(ModItems.IRON_PIECE));
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Nine iron pieces remain exclusive to the large hearth");h.succeed();
    }
    @GameTest public void geologyReplacesOnlyStoneAndProvidesMineableRocks(GameTestHelper h) {
        var world = h.getLevel(); var origin = h.absolutePos(new BlockPos(1,4,1));
        int x0 = Math.floorDiv(origin.getX(),16)*16, z0 = Math.floorDiv(origin.getZ(),16)*16;
        int y = origin.getY();
        for(int x = x0; x < x0 + 16; x++) for(int z = z0; z < z0 + 16; z++) {
            world.setBlock(new BlockPos(x,y,z), Blocks.STONE.defaultBlockState(),2);
            world.setBlock(new BlockPos(x,y+3,z), Blocks.STONE.defaultBlockState(),2);
        }
        var air = new BlockPos(x0+1,y,x0 == z0 ? z0+2 : z0+1);
        var water = new BlockPos(x0+2,y,z0+2); var wood = new BlockPos(x0+3,y,z0+3);
        world.setBlock(air,Blocks.AIR.defaultBlockState(),2); world.setBlock(water,Blocks.WATER.defaultBlockState(),2); world.setBlock(wood,Blocks.OAK_PLANKS.defaultBlockState(),2);
        new dev.primitivesurvival.world.Geology.GeologyFeature().place(world,world.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(1),new BlockPos(x0,y,z0));
        check(h, world.isEmptyBlock(air) && world.getBlockState(water).is(Blocks.WATER) && world.getBlockState(wood).is(Blocks.OAK_PLANKS), "Geology preserves cave air, water and non-stone blocks");
        check(h, dev.primitivesurvival.world.Geology.ROCKS.size() == 9 && dev.primitivesurvival.world.Geology.rules().size() == 17, "Nine unchanged rocks; seventeen active deposits after retiring redstone and quartz veins");
        for(var rock : dev.primitivesurvival.world.Geology.ROCKS.values()) {
            check(h, rock.defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), "Rocks remain mineable with proper tools");
            check(h, !Block.getDrops(rock.defaultBlockState(),world,origin,null,player(h),new ItemStack(Items.IRON_PICKAXE)).isEmpty(), "Each rock has a usable pickaxe block drop");
        }
        h.succeed();
    }
    @GameTest public void unrestrictedPouchDepositsAndPagesConserveItems(GameTestHelper h) {
        var p = player(h); var bag = MaterialPouch.get(p);
        p.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        check(h, p.getInventory().getItem(0).getCount() == 7 && bag.isEmpty(), "Pickups stay in ordinary inventory");
        p.inventoryMenu.setCarried(new ItemStack(Items.DIAMOND_CHESTPLATE)); MaterialPouch.depositCarried(p);
        check(h, bag.getItem(0).is(Items.DIAMOND_CHESTPLATE) && p.inventoryMenu.getCarried().isEmpty(), "Any item can be dropped onto the pouch icon");
        for(int i = 1; i < 54; i++) bag.setItem(i, new ItemStack(Items.DIAMOND, 64));
        p.inventoryMenu.setCarried(new ItemStack(Items.DIAMOND, 7)); MaterialPouch.depositCarried(p);
        check(h, p.inventoryMenu.getCarried().getCount() == 7, "Full pouch leaves cursor intact");
        bag.setItem(53, new ItemStack(Items.DIAMOND, 60)); MaterialPouch.depositCarried(p);
        check(h, bag.getItem(53).getCount() == 64 && p.inventoryMenu.getCarried().getCount() == 3, "Partial insertion conserves cursor remainder");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        var menu = new MaterialPouchMenu(1, p.getInventory(), bag); p.containerMenu = menu;
        check(h, menu.slots.size() == 90 && !menu.getSlot(53).isActive(), "54 stored slots and 36 normal slots remain available across pages");
        menu.clicked(53, 0, ContainerInput.PICKUP, p);
        check(h, menu.getCarried().isEmpty() && bag.getItem(53).getCount() == 64, "Off-page forged clicks cannot extract items");
        check(h, !menu.clickMenuButton(p, 2) && menu.clickMenuButton(p, 1), "Server validates page selection");
        menu.clicked(53, 0, ContainerInput.PICKUP, p);
        check(h, menu.getCarried().getCount() == 64 && bag.getItem(53).isEmpty(), "Page two reaches the original last slot");
        menu.clicked(53, 0, ContainerInput.PICKUP, p);
        check(h, menu.getCarried().isEmpty() && bag.getItem(53).getCount() == 64, "Page two writes the same persistent slot");
        h.succeed();
    }
    @GameTest public void repeatedBookClicksKeepTheLastPreparedBatch(GameTestHelper h) {
        var p = player(h);
        p.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 2));
        p.getInventory().setItem(1, new ItemStack(ModItems.STONE_AXE));
        p.getInventory().setItem(2, new ItemStack(ModItems.GRANITE_PEBBLE));
        String id = "primitive_survival:oak_planks";
        for(int i = 0; i < 6; i++) check(h, HandCrafting.select(p, id).isEmpty(), "Extra selection at material limit is harmless");
        check(h, ((SelectedRecipe)p.inventoryMenu).primitive$batch() == 2 && p.inventoryMenu.getCraftSlots().getItem(4).getCount() == 2, "Limit retains two prepared crafts");
        check(h, HandCrafting.craft(p, id, 64, Map.of()).equals("crafted:2"), "Extra clicks do not reset the batch");
        check(h, p.getInventory().contains(s -> s.is(Items.OAK_PLANKS) && s.getCount() == 8) && MaterialPouch.get(p).isEmpty(), "Craft results use ordinary inventory");
        p.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 64));
        for(int i = 0; i < 67; i++) HandCrafting.select(p, id);
        check(h, ((SelectedRecipe)p.inventoryMenu).primitive$batch() == 64 && p.inventoryMenu.getCraftSlots().getItem(4).getCount() == 64, "Hard 64 limit also remains unchanged");
        h.succeed();
    }
    @GameTest public void furnaceRejectsSecondEmberThroughEveryIngress(GameTestHelper h) {
        var p = player(h); var pos = h.absolutePos(new BlockPos(1,2,1)); p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        h.getLevel().setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
        var f = (FurnaceBlockEntity)h.getLevel().getBlockEntity(pos); var menu = new PrimitiveFurnaceMenu(1, p.getInventory(), f); p.containerMenu = menu;
        menu.setCarried(new ItemStack(ModItems.EMBER)); menu.clicked(2, 0, ContainerInput.PICKUP, p);
        check(h, Embers.is(f.getItem(1)) && menu.getCarried().isEmpty(), "First ember may enter");
        menu.setCarried(new ItemStack(ModItems.EMBER)); menu.clicked(3, 0, ContainerInput.PICKUP, p);
        check(h, f.getItem(3).isEmpty() && Embers.is(menu.getCarried()), "Second cursor ember stays on cursor");
        menu.clicked(-999, 0, ContainerInput.QUICK_CRAFT, p); menu.clicked(3, 1, ContainerInput.QUICK_CRAFT, p); menu.clicked(-999, 2, ContainerInput.QUICK_CRAFT, p);
        check(h, f.getItem(3).isEmpty() && Embers.is(menu.getCarried()), "Drag insertion is rejected");
        menu.setCarried(ItemStack.EMPTY); p.getInventory().setItem(0, new ItemStack(ModItems.EMBER));
        menu.clicked(3, 0, ContainerInput.SWAP, p); menu.quickMoveStack(p, 39);
        check(h, f.getItem(3).isEmpty() && Embers.is(p.getInventory().getItem(0)), "Hotbar swap and Shift insertion are rejected");
        for(int fuel : PrimitiveFurnaces.FUEL_SLOTS) check(h, !f.canPlaceItem(fuel, new ItemStack(ModItems.EMBER)), "Hopper placement rejects second ember");
        check(h, !f.canPlaceItem(0, new ItemStack(ModItems.EMBER)), "Input cannot bypass fuel restrictions");
        var hopper = new net.minecraft.world.SimpleContainer(new ItemStack(ModItems.EMBER));
        var left = HopperBlockEntity.addItem(hopper, f, hopper.removeItem(0, 1), Direction.NORTH);
        check(h, Embers.is(left) && f.getItem(3).isEmpty(), "Actual hopper transfer conserves rejected ember");
        MaterialPouch.get(p).setItem(0, new ItemStack(ModItems.EMBER)); menu.clickMenuButton(p, 1); menu.quickMoveStack(p, 48);
        check(h, Embers.is(MaterialPouch.get(p).getItem(0)), "A manual move leaves the second ember in the pouch");
        menu.clickMenuButton(p, 0);
        f.setItem(1, ItemStack.EMPTY); menu.clicked(3, 0, ContainerInput.SWAP, p);
        check(h, Embers.is(f.getItem(3)) && p.getInventory().getItem(0).isEmpty(), "Insertion works again after the first ember is removed");
        h.succeed();
    }
    @GameTest public void manualFurnaceInputSwitchesRecipesAndBookLimitStays(GameTestHelper h) {
        var p = player(h); var pos = h.absolutePos(new BlockPos(1,2,1)); p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        h.getLevel().setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
        var f = (FurnaceBlockEntity)h.getLevel().getBlockEntity(pos); var access = (FurnaceAccess)f;
        f.setItem(0, new ItemStack(Items.CLAY_BALL)); f.setItem(1, new ItemStack(ModItems.EMBER)); f.setItem(3, new ItemStack(Items.COAL));
        for(int i = 0; i < 200; i++) PrimitiveFurnaces.tick(h.getLevel(), pos, f.getBlockState(), f);
        check(h, f.getItem(2).is(Items.BRICK), "Manually inserted clay cooks without a book click");
        f.setItem(2, ItemStack.EMPTY); f.setItem(0, new ItemStack(Items.RAW_IRON));
        PrimitiveFurnaces.tick(h.getLevel(), pos, f.getBlockState(), f);
        check(h, access.primitive$recipe().endsWith("/iron_ingot_from_smelting_raw_iron") && access.primitive$data().get(2) == 1, "Changing manual input selects compatible recipe and resets progress");
        for(int i = 1; i < 200; i++) PrimitiveFurnaces.tick(h.getLevel(), pos, f.getBlockState(), f);
        check(h, f.getItem(2).is(Items.IRON_INGOT), "Changed input finishes its native recipe");
        f.setItem(2, ItemStack.EMPTY); access.primitive$recipe("");
        p.getInventory().setItem(0, new ItemStack(Items.CLAY_BALL, 2));
        var menu = new PrimitiveFurnaceMenu(1, p.getInventory(), f);
        for(int i = 0; i < 6; i++) check(h, PrimitiveFurnaces.select(p, menu, "primitive_survival:furnace/minecraft/brick").isEmpty(), "Extra furnace book clicks stay at material limit");
        check(h, f.getItem(0).getCount() == 2, "Furnace prepared count stays two");
        h.succeed();
    }
}
