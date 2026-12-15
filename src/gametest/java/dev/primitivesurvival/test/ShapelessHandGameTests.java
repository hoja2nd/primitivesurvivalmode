package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class ShapelessHandGameTests {
    private static final String P="primitive_survival:";
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ItemStack ingredient(JsonObject row,CraftingEngine.Recipe recipe,int index){
        var material=recipe.materials().get(index);var stack=new ItemStack(RecipeCatalog.item(material.items().stream().sorted().findFirst().orElseThrow()),material.count());
        for(var cell:RecipeLayout.cells(row,0,recipe.materials()))if(cell.ingredient()==index){
            String key=Integer.toString(cell.slot());
            if(row.has("pot_slots")&&row.getAsJsonObject("pot_slots").has(key))stack=PotBrews.create(row.getAsJsonObject("pot_slots").get(key).getAsString());
            if(row.has("full_blends")&&row.getAsJsonObject("full_blends").has(key))stack.set(ModComponents.HERBAL_DOSE,BrewingData.dose(row.getAsJsonObject("full_blends").getAsJsonArray(key).asList().stream().map(JsonElement::getAsString).toList()));
        }
        if(dev.primitivesurvival.fire.Lanterns.is(stack)&&row.has("operation")&&row.get("operation").getAsString().equals("lantern_ignite"))stack=dev.primitivesurvival.fire.Lanterns.refill(stack,dev.primitivesurvival.fire.LightingClock.now());
        if(dev.primitivesurvival.tobacco.Tobacco.is(stack)&&row.has("operation")&&row.get("operation").getAsString().equals("pipe_ignite"))stack=dev.primitivesurvival.tobacco.Tobacco.fill(stack);
        if(stack.is(dev.primitivesurvival.painting.Paints.PAINT))stack=dev.primitivesurvival.painting.Paints.basic().getFirst();
        stack.setCount(material.count());return stack;
    }
    @GameTest public void realCatalogShapelessRecipesAcceptAllCellRotationsAndRejectExtras(GameTestHelper h){
        int recipes=0,placements=0;
        for(var entry:RecipeCatalog.all().entrySet()){
            var row=entry.getValue();if(!row.has("shapeless")||!row.get("shapeless").getAsBoolean())continue;
            var recipe=RecipeCatalog.resolve(entry.getKey(),row,true);recipes++;
            for(int rotation=0;rotation<9;rotation++){
                var grid=new SimpleContainer(9);
                if(row.has("separate_material_cells")){int i=0;for(var cell:RecipeLayout.cells(row,0,recipe.materials())){var stack=ingredient(row,recipe,cell.ingredient());stack.setCount(cell.count());grid.setItem((rotation+i++*2)%9,stack);}}else for(int i=0;i<recipe.materials().size();i++)grid.setItem((rotation+i*2)%9,ingredient(row,recipe,i));
                check(h,RecipeLayout.forGrid(row,recipe,grid)!=null,"Actual recipe accepts scattered/stacked input: "+entry.getKey()+" rotation="+rotation);placements++;
                for(int slot=0;slot<9;slot++)if(grid.getItem(slot).isEmpty()){grid.setItem(slot,new ItemStack(Items.DIRT));break;}
                check(h,RecipeLayout.forGrid(row,recipe,grid)==null,"Unrelated extra cell rejects "+entry.getKey());
            }
        }
        check(h,recipes==184,"The free-position catalog includes the six-herb infusion and gold block breakdown");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SHAPELESS_CATALOG recipes={} scatteredPlacements={} extrasRejected={}",recipes,placements,placements);h.succeed();
    }
    @GameTest public void hematiteGrindingAcceptsEveryHammerAndConsumesOneUse(GameTestHelper h) {
        String recipe=P+"grind_hematite";
        var hammers=List.of(ModItems.STONE_HAMMER,ModItems.IRON_HAMMER,ModItems.STONE_PEBBLE,ModItems.GRANITE_PEBBLE,
            ModItems.QUARTZITE_PEBBLE,ModItems.BASALT_PEBBLE,ModItems.HORNFELS_PEBBLE);
        for (Item hammer : hammers) {
            var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
            var tool=new ItemStack(hammer);
            p.getInventory().setItem(0,tool);
            var grid=p.inventoryMenu.getCraftSlots();
            grid.setItem(8,new ItemStack(ModItems.HEMATITE,2));
            HandCrafting.refresh(p);
            check(h,p.inventoryMenu.getResultSlot().getItem().is(ModItems.HEMATITE_POWDER),"Manual hematite previews powder with "+hammer);
            check(h,HandCrafting.craft(p,recipe,1,Map.of()).equals("crafted:1"),"Hammer can grind hematite: "+hammer);
            check(h,grid.getItem(8).getCount()==1&&p.getInventory().countItem(ModItems.HEMATITE_POWDER)==1
                &&ToolWear.damage(p.getInventory().getItem(0))==1,"One ore, one powder and one hammer wear: "+hammer);
        }
        for (Item wrongTool : List.of(ModItems.THICK_BRANCH,Items.IRON_PICKAXE)) {
            var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
            p.getInventory().setItem(0,new ItemStack(wrongTool));
            p.getInventory().setItem(1,new ItemStack(ModItems.HEMATITE));
            check(h,HandCrafting.select(p,recipe).equals("missing_tools")&&p.inventoryMenu.getResultSlot().getItem().isEmpty(),
                "Only the hammer function can grind hematite: "+wrongTool);
            check(h,p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().getItem(1).is(ModItems.HEMATITE),
                "Rejected selection preserves the ingredient");
        }
        h.succeed();
    }
    @GameTest public void manualSplitCountsBatchAndToolWearConserveActualMaterials(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var grid=p.inventoryMenu.getCraftSlots();
        grid.setItem(0,new ItemStack(ModItems.PLANT_FIBER,2));grid.setItem(8,new ItemStack(ModItems.PLANT_FIBER,4));HandCrafting.refresh(p);
        check(h,HandCrafting.selected(p).equals(P+"rope")&&HandCrafting.craft(p,P+"rope",64,Map.of()).equals("crafted:2"),"Uneven split stacks batch twice by totals rather than a fixed per-cell quota");
        check(h,grid.isEmpty()&&p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.ROPE)).mapToInt(ItemStack::getCount).sum()==2,"Exactly six fibers become two ropes");
        p.getInventory().setItem(3,new ItemStack(ModItems.BOW_DRILL));grid.setItem(8,new ItemStack(ModItems.PLANT_FIBER));HandCrafting.refresh(p);
        check(h,HandCrafting.selected(p).equals(P+"ember"),"One fiber with a bow drill still infers an ember");
        grid.setItem(8,new ItemStack(ModItems.PLANT_FIBER,3));HandCrafting.refresh(p);
        check(h,HandCrafting.selected(p).equals(P+"rope"),"Adding fibers to a manual stack reevaluates its old one-unit choice and prefers rope");
        check(h,HandCrafting.select(p,P+"ember").isEmpty(),"Book can explicitly choose the smaller recipe");
        grid.getItem(4).setCount(3);HandCrafting.refresh(p);
        check(h,HandCrafting.selected(p).equals(P+"ember"),"Explicit book choice wins over a larger simple recipe");grid.clearContent();
        p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.PLANT_FIBER)).forEach(s->s.setCount(0));
        ((SelectedRecipe)p.inventoryMenu).primitive$select("");((SelectedRecipe)p.inventoryMenu).primitive$batch(0);
        check(h,!HandCrafting.select(p,P+"ember").isEmpty(),"Book can choose a recipe before its materials are present");
        grid.setItem(8,new ItemStack(ModItems.PLANT_FIBER,3));HandCrafting.refresh(p);
        check(h,HandCrafting.selected(p).equals(P+"ember"),"An unprepared ghost book choice also keeps priority");grid.clearContent();
        for(int slot:new int[]{0,2,6,8})grid.setItem(slot,new ItemStack(ModItems.PLANT_FIBER));HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Four occupied cells cannot pretend to be a three-unit recipe");grid.clearContent();
        String ember = P+"ember";
        check(h, Set.copyOf(RecipeBookPresentation.ingredientChoices(RecipeCatalog.bookRow(ember, ember), 4))
            .equals(Set.of(P+"plant_fiber", "minecraft:leaf_litter", "minecraft:shelf_mushroom")), "The book includes all three ember materials");
        for (String tinder : List.of("minecraft:leaf_litter", "minecraft:shelf_mushroom")) {
            grid.setItem(6, new ItemStack(RecipeCatalog.item(tinder)));
            p.getInventory().setItem(3, ItemStack.EMPTY);
            HandCrafting.refresh(p);
            check(h, p.inventoryMenu.getResultSlot().getItem().isEmpty(), tinder+" still requires a bow drill");
            p.getInventory().setItem(3, new ItemStack(ModItems.BOW_DRILL));
            HandCrafting.refresh(p);
            check(h, HandCrafting.craft(p, ember, 1, Map.of(), false).equals("crafted:1")
                && grid.isEmpty() && p.inventoryMenu.getCarried().is(ModItems.EMBER)
                && p.getInventory().getItem(3).getDamageValue()==1, tinder+" makes one ember with the usual drill wear");
            p.inventoryMenu.setCarried(ItemStack.EMPTY);
        }
        p.getInventory().setItem(2,new ItemStack(ModItems.STONE_HAMMER));grid.setItem(2,new ItemStack(ModItems.IRON_PIECE,2));HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,P+"metal_nails",1,Map.of()).equals("crafted:1"),"One-material tool processing works outside reference cell");
        check(h,grid.getItem(2).is(ModItems.IRON_PIECE)&&grid.getItem(2).getCount()==1&&p.getInventory().getItem(2).getDamageValue()==1,"One real iron fragment consumed and one native hammer wear retained");
        check(h,p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.METAL_NAIL)).mapToInt(ItemStack::getCount).sum()==4,"One actual fragment delivers exactly four nails");h.succeed();
    }
    @GameTest public void movedBrewingInputsKeepRawHerbsAndWaterChecks(GameTestHelper h){
        var row=RecipeCatalog.all().get(P+"brewing/ultimate");var recipe=RecipeCatalog.resolve(P+"brewing/ultimate",row,true);int pairs=0;
        for(int first=0;first<9;first++)for(int second=0;second<9;second++)if(first!=second){var grid=new SimpleContainer(9);var a=new ItemStack(BrewingItems.STIMULANT);a.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("chili","tea","coca")));var b=new ItemStack(BrewingItems.RESTORATIVE);b.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("ginseng","willow","reishi")));grid.setItem(first,a);grid.setItem(second,b);check(h,RecipeLayout.forGrid(row,recipe,grid)==null,"Finished medicine mixing is rejected at every cell pair");pairs++;}
        for(int offset=0;offset<9;offset++){var grid=new SimpleContainer(9);for(int i=0;i<recipe.materials().size();i++)grid.setItem((offset+i)%9,ingredient(row,recipe,i));check(h,RecipeLayout.forGrid(row,recipe,grid)!=null,"Seven raw herbs and spirit work at arbitrary translated/scattered cells");}
        var beer=RecipeCatalog.all().get(P+"brewing/prepare_beer_pot");var beerRecipe=RecipeCatalog.resolve(P+"brewing/prepare_beer_pot",beer,true);
        var grid=new SimpleContainer(9);grid.setItem(8,PotBrews.create("water"));grid.setItem(0,new ItemStack(BrewingItems.MALT,8));
        check(h,RecipeLayout.forGrid(beer,beerRecipe,grid)!=null,"Water pot and eight stacked malt mix outside the old ring");
        grid.setItem(8,PotBrews.create("beer"));check(h,RecipeLayout.forGrid(beer,beerRecipe,grid)==null,"Finished beer never substitutes for moved water");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SHAPELESS_BLEND forbiddenMedicinePairs={} rejected={} movedRawHerbs=true movedWater=true",pairs,pairs);h.succeed();
    }
    @GameTest public void retiredCoatingHasNoPreviewAndCannotConsumeResources(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var grid=p.inventoryMenu.getCraftSlots();var axe=new ItemStack(ModItems.STONE_AXE);axe.setDamageValue(7);axe.set(DataComponents.CUSTOM_NAME,Component.literal("Corner axe"));grid.setItem(8,axe);grid.setItem(0,new ItemStack(ModItems.RESIN,2));HandCrafting.refresh(p);
        check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty()&&!HandCrafting.craft(p,HandCrafting.selected(p),1,Map.of(),false).startsWith("crafted")&&grid.getItem(8)==axe&&grid.getItem(0).getCount()==2,"Former coating layout has no output and never spends resin/tool");h.succeed();
    }
}
