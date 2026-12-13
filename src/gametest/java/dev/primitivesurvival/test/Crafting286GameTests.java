package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.GameType;

public final class Crafting286GameTests {
    private static final String P="primitive_survival:";
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);Recipe282Cases.reset(p);CraftingGridReturns.forget(p);return p;}
    private static ItemStack named(Item item,int count){var stack=new ItemStack(item,count);stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Original components"));return stack;}
    @GameTest public void unfiredSeparatorUsesExactlyThreeBottomCellsAndOneResult(GameTestHelper h){
        var row=RecipeCatalog.all().get(P+"sand_separator");var recipe=RecipeCatalog.resolve(P+"sand_separator",row,true);var grid=new SimpleContainer(9);
        for(int i:new int[]{6,7,8})grid.setItem(i,new ItemStack(Items.CLAY_BALL));check(h,RecipeLayout.forGrid(row,recipe,grid)!=null,"Screenshot bottom row is accepted");grid.clearContent();grid.setItem(4,new ItemStack(Items.CLAY_BALL,4));check(h,RecipeLayout.forGrid(row,recipe,grid)==null,"Old stacked four-clay recipe is rejected");grid.clearContent();for(int i:new int[]{3,4,5})grid.setItem(i,new ItemStack(Items.CLAY_BALL));check(h,RecipeLayout.forGrid(row,recipe,grid)==null,"Middle-row translation is rejected");
        var p=player(h);p.getInventory().setItem(23,new ItemStack(Items.CLAY_BALL,3));check(h,HandCrafting.select(p,P+"sand_separator").isEmpty(),"Book prepares separator");for(int i:new int[]{6,7,8})check(h,p.inventoryMenu.getCraftSlots().getItem(i).getCount()==1,"One clay per bottom cell");check(h,HandCrafting.craft(p,P+"sand_separator",1,Map.of()).equals("crafted:1"),"Native server crafts one");check(h,p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.UNFIRED_SAND_SEPARATOR)).mapToInt(ItemStack::getCount).sum()==1,"Three clay gives exactly one unfired pan");h.succeed();
    }
    @GameTest public void unavailableRecipeReturnsRepeatedBookBatchesToExactOriginalSlot(GameTestHelper h){
        var p=player(h);var original=named(Items.CLAY_BALL,6);p.getInventory().setItem(23,original.copy());check(h,HandCrafting.select(p,P+"sand_separator").isEmpty()&&HandCrafting.select(p,P+"sand_separator").isEmpty(),"Same recipe accumulates two batches");check(h,p.inventoryMenu.getCraftSlots().getItem(6).getCount()==2,"Repeated click retains batch behavior");check(h,!HandCrafting.select(p,P+"rope").isEmpty(),"New recipe lacks fibers");check(h,p.inventoryMenu.getCraftSlots().isEmpty()&&ItemStack.matches(original,p.getInventory().getItem(23)),"All six clay and exact components return to slot23 despite missing new materials");h.succeed();
    }
    @GameTest public void pouchOffhandAndInventoryMaterialsReturnWithoutToolWear(GameTestHelper h){
        var p=player(h);var flake=named(ModItems.CHERT_FLAKE,1);var branch=named(ModItems.BRANCH,1);var rope=named(ModItems.ROPE,1);p.getInventory().setItem(24,flake.copy());p.getInventory().setItem(8,new ItemStack(ModItems.STONE_KNIFE));MaterialPouch.get(p).setItem(42,branch.copy());p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,rope.copy());
        check(h,HandCrafting.select(p,P+"stone_axe").isEmpty(),"Axe loads all three source types");HandCrafting.select(p,P+"sand_separator");check(h,p.inventoryMenu.getCraftSlots().isEmpty()&&ItemStack.matches(flake,p.getInventory().getItem(24))&&ItemStack.matches(branch,MaterialPouch.get(p).getItem(42))&&ItemStack.matches(rope,p.getOffhandItem()),"Inventory/pouch/offhand each regain the original named stack");check(h,p.getInventory().getItem(8).getDamageValue()==0,"Recipe changes do not wear the knife");h.succeed();
    }
    @GameTest public void partialCraftReturnsOnlyRemainingMaterials(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(21,named(ModItems.PLANT_FIBER,9));HandCrafting.select(p,P+"rope");HandCrafting.select(p,P+"rope");check(h,HandCrafting.craft(p,P+"rope",1,Map.of()).equals("crafted:1"),"One actual craft consumes three fibers");HandCrafting.select(p,P+"sand_separator");check(h,p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().getItem(21).getCount()==6,"Only the three unconsumed grid fibers return to the three remaining at origin");check(h,p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.PLANT_FIBER)).mapToInt(ItemStack::getCount).sum()==6&&p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.ROPE)).mapToInt(ItemStack::getCount).sum()==1,"Consumed inputs are never restored or duplicated");h.succeed();
    }
    @GameTest public void occupiedOriginsFallBackAndFullStorageRejectsAtomically(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(23,named(Items.CLAY_BALL,3));HandCrafting.select(p,P+"sand_separator");p.getInventory().setItem(23,new ItemStack(Items.COBBLESTONE,64));HandCrafting.select(p,P+"rope");check(h,p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().getItem(23).is(Items.COBBLESTONE)&&p.getInventory().getItem(0).is(Items.CLAY_BALL)&&p.getInventory().getItem(0).getCount()==3,"Occupied origin is preserved; clay uses safe empty inventory slot");
        Recipe282Cases.reset(p);CraftingGridReturns.forget(p);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));for(int i=0;i<54;i++)MaterialPouch.get(p).setItem(i,new ItemStack(Items.COBBLESTONE,64));p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(Items.COBBLESTONE,64));p.inventoryMenu.getCraftSlots().setItem(4,named(Items.CLAY_BALL,3));((SelectedRecipe)p.inventoryMenu).primitive$select(P+"sand_separator");
        check(h,HandCrafting.select(p,P+"rope").equals("return_space")&&HandCrafting.selected(p).equals(P+"sand_separator")&&p.inventoryMenu.getCraftSlots().getItem(4).getCount()==3,"Full storage keeps old choice and grid intact");check(h,p.inventoryMenu.getCarried().isEmpty()&&p.getInventory().getItem(23).getCount()==64&&MaterialPouch.get(p).getItem(53).getCount()==64,"Failed return overwrites no stack and never uses cursor");h.succeed();
    }
    @GameTest public void nativeManualPlacementRemembersSourceBeforeCursorPickup(GameTestHelper h){
        var p=player(h);var original=named(Items.CLAY_BALL,3);p.getInventory().setItem(23,original.copy());var source=p.inventoryMenu.slots.stream().filter(s->s.container==p.getInventory()&&s.getContainerSlot()==23).findFirst().orElseThrow();var target=p.inventoryMenu.getInputGridSlots().get(0);
        ((SelectedRecipe)p.inventoryMenu).primitive$select(P+"rope");
        p.inventoryMenu.clicked(source.index,0,ContainerInput.PICKUP,p);p.inventoryMenu.clicked(target.index,0,ContainerInput.PICKUP,p);check(h,p.inventoryMenu.getCraftSlots().getItem(0).getCount()==3&&p.getInventory().getItem(23).isEmpty(),"Real native cursor pickup/placement moved original clay");HandCrafting.select(p,P+"rope");check(h,p.inventoryMenu.getCraftSlots().isEmpty()&&ItemStack.matches(original,p.getInventory().getItem(23)),"Manual placement returns to exact pre-pickup source even after an old unavailable book choice");h.succeed();
    }
}
