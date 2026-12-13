package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class RecipeNavigationGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void missingToolHintsExcludeFunctionsAlreadyProvidedByActualInventory(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();
        var recipe=RecipeCatalog.resolve("primitive_survival:oak_planks",RecipeCatalog.all().get("primitive_survival:oak_planks"),true);
        p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));
        check(h,HandCrafting.missingTools(p,recipe,null,Set.of()).toString().equals("[[\"hammer\"]]"),"An existing axe must not be listed as missing");
        p.getInventory().setItem(1,new ItemStack(ModItems.IRON_HAMMER));
        check(h,HandCrafting.missingTools(p,recipe,null,Set.of()).isEmpty(),"No missing-tool hint when both actual functions are present");
        check(h,p.getInventory().getItem(0).getDamageValue()==0&&p.getInventory().getItem(1).getDamageValue()==0,"Tool guidance causes no wear");h.succeed();
    }
    @GameTest public void arrowsRejectOldShapelessAndShiftedPatternsWithoutConsumingMaterials(GameTestHelper h){
        var row=RecipeCatalog.all().get("primitive_survival:archery/stone_arrow");var recipe=RecipeCatalog.resolve("primitive_survival:archery/stone_arrow",row,true);var grid=new SimpleContainer(9);
        grid.setItem(0,new ItemStack(ModItems.SMALL_BRANCH));grid.setItem(1,new ItemStack(Items.FEATHER,3));grid.setItem(2,new ItemStack(ModItems.CHERT_FLAKE));
        check(h,RecipeLayout.forGrid(row,recipe,grid)==null&&grid.getItem(1).getCount()==3,"Old stacked/shapeless arrow pattern is rejected without consumption");
        grid.clearContent();grid.setItem(2,new ItemStack(ModItems.CHERT_FLAKE));grid.setItem(4,new ItemStack(ModItems.BRANCH));for(int slot:new int[]{3,6,7})grid.setItem(slot,new ItemStack(Items.FEATHER));
        check(h,RecipeLayout.forGrid(row,recipe,grid)!=null,"Exact top-right point, center medium branch and left/bottom feathers are accepted");
        grid.setItem(1,grid.removeItemNoUpdate(2));check(h,RecipeLayout.forGrid(row,recipe,grid)==null,"Moving the arrowhead to another top cell is rejected");h.succeed();
    }
}
