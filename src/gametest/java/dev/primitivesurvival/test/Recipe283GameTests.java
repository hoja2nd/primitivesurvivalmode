package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.mounts.Mounts;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class Recipe283GameTests {
    private static final String P="primitive_survival:";
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    @GameTest public void wartInfusionAndUltimateDiscovery(GameTestHelper h) {
        var p=player(h);
        String ultimate=P+"brewing/ultimate";
        var materials=RecipeCatalog.all().get(ultimate).getAsJsonArray("materials");
        for(int i=1;i<materials.size();i++) {
            check(h,!RecipeKnowledge.bookVisible(p,ultimate),"All seven herbs required "+i);
            var ingredient=RecipeCatalog.item(materials.get(i).getAsJsonObject().get("item").getAsString());
            p.getInventory().setItem(0,new ItemStack(ingredient));
            RecipeKnowledge.discover(p);
        }
        p.getInventory().clearContent();
        RecipeKnowledge.discover(p);
        check(h,RecipeKnowledge.bookVisible(p,ultimate)&&RecipeCatalog.bookGroup(ultimate).equals(ultimate),
            "Seven separate acquisitions reveal the ultimate card after consumption");
        String main=P+"brewing/infuse_chili";
        var shown=RecipeBookPresentation.displayVariant(RecipeKnowledge.bookRow(p,main,main),20);
        check(h,RecipeBookPresentation.ingredientItem(shown,0,20).equals("minecraft:nether_wart"),"Wart is visible in the infusion cycle");
        h.succeed();
    }
    @GameTest public void noIronToolRecycling(GameTestHelper h) {
        check(h, h.getLevel().getServer().getRecipeManager().getRecipes().stream()
            .noneMatch(holder -> holder.id().identifier().getPath().startsWith("iron_nugget_from_")),
            "No smelting or blasting equipment into iron nuggets");
        check(h, RecipeCatalog.all().keySet().stream().noneMatch(id -> id.contains("/iron_nugget_from_"))
            && RecipeCatalog.all().get(P+"iron_nuggets").getAsJsonObject("result").get("count").getAsInt() == 9,
            "Hearth and furnace imports excluded, hand cutting retained");
        h.succeed();
    }

    @GameTest public void individualNetherDiscoveryAndBottleLayouts(GameTestHelper h) {
        var p = player(h);
        var other = player(h);
        String bottle = P+"fire_bottle";
        var row = RecipeKnowledge.bookRow(p,bottle,bottle);
        check(h, row.getAsJsonArray("book_requirements").size()==2 && !row.toString().contains("nether_flask"),
            "Only ordinary recipes before learning");
        RecipeKnowledge.learn(p, RecipeLessons.NETHER_FLASK);
        row = RecipeKnowledge.bookRow(p,bottle,bottle);
        for (int i=0; i<3; i++) {
            String id = List.of(bottle, P+"fire_bottle_fat", P+"nether_flask").get(i);
            var display = RecipeBookPresentation.displayVariant(row,20*i);
            check(h, display.get("book_id").getAsString().equals(id)
                && display.get("layouts").equals(RecipeCatalog.all().get(id).get("layouts")), "Bottle layout "+id);
        }
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(Items.ENDER_PEARL));
        RecipeKnowledge.discover(p);
        check(h, !RecipeKnowledge.bookVisible(p,P+"ender_eye"), "Pearl alone does not reveal eye");
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,ItemStack.EMPTY);
        p.inventoryMenu.setCarried(new ItemStack(Items.BLAZE_POWDER));
        RecipeKnowledge.discover(p);
        check(h, !RecipeKnowledge.bookVisible(p,P+"ender_eye") && !RecipeKnowledge.bookVisible(p,P+"blaze_powder")
            && !RecipeKnowledge.bookVisible(other,P+"ender_eye"), "Survival eye remains hidden with both inputs");
        p.inventoryMenu.setCarried(new ItemStack(Items.STRIPPED_WARPED_STEM));
        RecipeKnowledge.discover(p);
        var door = P+"warped_door";
        var shown = RecipeKnowledge.bookRow(p,door,door);
        check(h, !shown.toString().contains("warped_planks") && RecipeBookPresentation.ingredientChoices(shown,1)
            .equals(List.of("minecraft:stripped_warped_stem")) && !RecipeKnowledge.bookVisible(p,P+"warped_stem_trough"),
            "Only the discovered door layout with its original two-stem cost");
        h.succeed();
    }

    @GameTest public void oneJavelinCardSelectsEveryRealPayloadWithoutChangingItsState(GameTestHelper h){
        check(h,RecipeCatalog.bookEntries().filter(e->e.getKey().endsWith("_javelin")).count()==1,"Seven javelins have one book card");
        for(var entry:Javelins.ITEMS.entrySet()){
            var p=player(h);var spear=new ItemStack(entry.getValue().spear());spear.setDamageValue(2);spear.set(DataComponents.CUSTOM_NAME,Component.literal("Saved spear "+entry.getKey()));spear.set(ModComponents.RESIN_COATED,true);var expected=spear.copy();
            for(var stack:List.of(new ItemStack(ModItems.ATLATL),new ItemStack(ModItems.ROPE),new ItemStack(ModItems.RESIN),new ItemStack(Items.FEATHER,3),spear))p.getInventory().add(stack);
            check(h,HandCrafting.select(p,P+"wooden_javelin").isEmpty()&&RecipeCatalog.bookGroup(HandCrafting.selected(p)).equals(P+"wooden_javelin"),"The single group selects the available spear variant");
            check(h,HandCrafting.craft(p,HandCrafting.selected(p),1,Map.of(),false).equals("crafted:1"),"Actual grouped selection crafts");var result=p.inventoryMenu.getCarried();check(h,result.is(entry.getValue())&&ItemStack.isSameItemSameComponents(Javelins.payload(result),expected)&&p.getInventory().isEmpty()&&p.inventoryMenu.getCraftSlots().isEmpty(),"Exact result, damage, name, coating and consumption retained");
        }h.succeed();
    }
    @GameTest public void alternativeIconsCoverEveryMaterialWhileDoorRecipesStaySeparate(GameTestHelper h){
        var javelin=RecipeCatalog.bookRow(P+"wooden_javelin",P+"iron_javelin");check(h,javelin.get("recipe_label").getAsString().equals("primitive.recipe.javelin")&&javelin.getAsJsonArray("book_requirements").size()==7,"The network row keeps all variants and a common label");
        for(var pair:Map.of(P+"wooden_javelin",2,P+"bola",6,P+"glass_batch",3,P+"bow_drill",1).entrySet()){
            var row=RecipeCatalog.bookRow(pair.getKey(),pair.getKey());var seen=new HashSet<String>();var choices=RecipeBookPresentation.ingredientChoices(row,pair.getValue());for(int tick=0;tick<choices.size()*20;tick++)seen.add(RecipeBookPresentation.ingredientItem(row,pair.getValue(),tick));check(h,seen.equals(Set.copyOf(choices)),"Every accepted material appears in a full visual cycle");
        }
        check(h,RecipeBookPresentation.ingredientChoices(javelin,2).size()==7&&RecipeBookPresentation.ingredientChoices(RecipeCatalog.bookRow(P+"glass_batch",P+"glass_batch"),3).size()==4,"All seven spears and the full four-item Native sand tag appear");
        check(h,RecipeCatalog.bookEntries().filter(e->e.getKey().endsWith("_planks")).count()==1&&RecipeCatalog.bookVariants(P+"oak_planks").size()==16,"Sixteen single-log plank alternatives share one card");
        int doors=0;for(var entry:RecipeCatalog.all().entrySet())if(entry.getKey().endsWith("_door")){doors++;check(h,RecipeCatalog.bookGroup(entry.getKey()).equals(entry.getKey())&&RecipeCatalog.bookEntries().anyMatch(e->e.getKey().equals(entry.getKey())),"Repeated same-wood door recipes remain independent");}check(h,doors==11,"Eleven wood doors remain visible");
        check(h, RecipeCatalog.all().keySet().stream().noneMatch(id -> id.contains("pale_oak")),
            "Pale oak plank, door and shelf recipes are absent from the server catalog");
        var chest = RecipeCatalog.bookRow(P+"chest", P+"chest");
        check(h, RecipeBookPresentation.ingredientChoices(chest, 0).contains("minecraft:oak_planks")
            && !RecipeBookPresentation.ingredientChoices(chest, 0).contains("minecraft:pale_oak_planks"),
            "Generic wood recipes omit pale oak in the recipe book");
        var recipe = RecipeCatalog.resolve(P+"chest", chest, true);
        var grid = player(h).inventoryMenu.getCraftSlots();
        for (var cell : RecipeLayout.cells(chest, 0, recipe.materials())) grid.setItem(cell.slot(), new ItemStack(Items.OAK_PLANKS));
        check(h, RecipeLayout.forGrid(chest, recipe, grid) != null, "A chest accepts ordinary oak");
        grid.setItem(0, new ItemStack(Items.PALE_OAK_PLANKS));
        check(h, RecipeLayout.forGrid(chest, recipe, grid) == null, "A chest rejects pale oak planks");
        for (var entry : RecipeCatalog.all().entrySet()) {
            var row = entry.getValue();
            if (!row.getAsJsonObject("result").get("item").getAsString().equals("minecraft:charcoal")) continue;
            var fuel = RecipeCatalog.resolve(entry.getKey(), row, true).materials().getFirst().items();
            check(h, fuel.stream().noneMatch(item -> item.contains("pale_oak")), "Charcoal accepts other woods: " + entry.getKey());
        }
        h.succeed();
    }
    @GameTest public void bolaRequiresThreeActualCellsAndConsumesOneFromEachEvenForBatches(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();String id=P+"bola";
        for(int cells=1;cells<=2;cells++){Recipe282Cases.reset(p);grid.setItem(8,new ItemStack(ModItems.ROPE));grid.setItem(0,new ItemStack(ModItems.STONE_PEBBLE,cells==1?3:2));if(cells==2)grid.setItem(3,new ItemStack(ModItems.STONE_PEBBLE));HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty()&&!HandCrafting.craft(p,id,1,Map.of(),false).startsWith("crafted")&&grid.getItem(0).getCount()==(cells==1?3:2),"One/two pebble cells are rejected atomically");}
        Recipe282Cases.reset(p);grid.setItem(8,new ItemStack(ModItems.ROPE,2));for(int slot:new int[]{0,3,5})grid.setItem(slot,new ItemStack(ModItems.STONE_PEBBLE,4));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,id,2,Map.of(),false).equals("crafted:2")&&p.inventoryMenu.getCarried().is(Mounts.BOLA)&&p.inventoryMenu.getCarried().getCount()==2,"Shift/batch crafting remains possible");for(int slot:new int[]{0,3,5})check(h,grid.getItem(slot).getCount()==2,"Every craft consumes one pebble from each occupied stone cell");
        Recipe282Cases.reset(p);p.getInventory().add(new ItemStack(ModItems.ROPE));p.getInventory().add(new ItemStack(ModItems.STONE_PEBBLE,3));check(h,HandCrafting.select(p,id).isEmpty(),"Book accepts a normal inventory stack");for(int slot:new int[]{6,7,8})check(h,grid.getItem(slot).is(ModItems.STONE_PEBBLE)&&grid.getItem(slot).getCount()==1,"Book separates the stack into three cells");h.succeed();
    }
    @GameTest public void teaAndCocaUseTheirOwnPlanksWithOrWithoutBark(GameTestHelper h){
        for(String wood:List.of("tea","coca")){
            var planks=RecipeCatalog.item(P+wood+"_planks");
            for(String prefix:List.of("","stripped_")){
                var p=player(h);
                var log=RecipeCatalog.item(P+prefix+wood+"_log");
                p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));
                p.getInventory().setItem(1,new ItemStack(ModItems.STONE_HAMMER));
                p.inventoryMenu.getCraftSlots().setItem(8,new ItemStack(log));
                HandCrafting.refresh(p);
                check(h,p.inventoryMenu.getResultSlot().getItem().is(planks),"Manual preview "+log);
                check(h,HandCrafting.craft(p,P+wood+"_planks",1,Map.of(),false).equals("crafted:1")
                    &&p.inventoryMenu.getCarried().is(planks)&&p.inventoryMenu.getCarried().getCount()==4
                    &&p.inventoryMenu.getCraftSlots().isEmpty(),"One log becomes four matching planks "+log);
                check(h,p.getInventory().getItem(0).getDamageValue()==1&&p.getInventory().getItem(1).getDamageValue()==1,"Tool wear");
                check(h,new ItemStack(planks).is(net.minecraft.tags.ItemTags.PLANKS),"Generic recipes accept "+wood);
            }
        }
        h.succeed();
    }

    @GameTest public void groupedPlanksStillChooseCorrectWoodAndDoorsRejectMixedWood(GameTestHelper h){
        for(String variant:RecipeCatalog.bookVariants(P+"oak_planks")){var p=player(h);var row=RecipeCatalog.all().get(variant);if(variant.endsWith("crimson_planks")||variant.endsWith("warped_planks"))check(h,!RecipeKnowledge.bookVisible(p,variant),"Nether planks stay hidden until the matching stem is acquired");var recipe=RecipeCatalog.resolve(variant,row,true);p.getInventory().add(new ItemStack(RecipeCatalog.item(recipe.materials().getFirst().items().iterator().next())));p.getInventory().add(new ItemStack(ModItems.STONE_AXE));p.getInventory().add(new ItemStack(ModItems.STONE_HAMMER));check(h,HandCrafting.select(p,P+"oak_planks").isEmpty()&&HandCrafting.craft(p,HandCrafting.selected(p),1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(RecipeCatalog.item(recipe.result().item())),"A single plank card preserves the input wood's original result");}
        var p=player(h);var row=RecipeCatalog.all().get(P+"oak_door");var recipe=RecipeCatalog.resolve(P+"oak_door",row,true);for(var cell:RecipeLayout.cells(row,0,recipe.materials()))p.inventoryMenu.getCraftSlots().setItem(cell.slot(),new ItemStack(Items.OAK_PLANKS,cell.count()));var slot=RecipeLayout.cells(row,0,recipe.materials()).getFirst().slot();p.inventoryMenu.getCraftSlots().setItem(slot,new ItemStack(Items.BIRCH_PLANKS));check(h,RecipeLayout.forGrid(row,recipe,p.inventoryMenu.getCraftSlots())==null,"Mixed oak/birch cannot satisfy the oak door");h.succeed();
    }
    @GameTest public void oneSharpeningCardSupportsEveryWeaponAndKeepsOriginalBonusesAndWear(GameTestHelper h){
        String root=P+"sharpening/primitive_survival/iron_knife";var variants=RecipeCatalog.bookVariants(root);check(h,variants.size()==10&&RecipeCatalog.bookEntries().filter(e->Sharpening.operation(e.getValue())).count()==1,"All ten supported weapons share one sharpening card");var choices=new HashSet<String>();var row=RecipeCatalog.bookRow(root,root);for(int tick=0;tick<variants.size()*20;tick+=20)choices.add(RecipeBookPresentation.resultItem(row,tick));
        for(String id:variants){var p=player(h);if(RecipeLessons.required(id)==RecipeLessons.METEORIC_IRON)RecipeKnowledge.learn(p,RecipeLessons.METEORIC_IRON);var data=RecipeCatalog.all().get(id);var weapon=new ItemStack(RecipeCatalog.item(data.getAsJsonObject("result").get("item").getAsString()));check(h,choices.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(weapon.getItem()).toString()),"Every eligible weapon appears in the icon cycle");weapon.setDamageValue(7);weapon.set(DataComponents.CUSTOM_NAME,Component.literal("Kept weapon"));var expectedItem=weapon.getItem();double base=CombatRules.damage(weapon);p.getInventory().add(weapon);p.getInventory().add(new ItemStack(dev.primitivesurvival.metallurgy.Minerals.WHETSTONE));check(h,HandCrafting.select(p,root).isEmpty()&&HandCrafting.craft(p,HandCrafting.selected(p),1,Map.of(),false).equals("crafted:1"),"Common card chooses the actual unsharpened weapon");var result=p.inventoryMenu.getCarried();check(h,result.is(expectedItem)&&result.getDamageValue()==7&&result.getHoverName().getString().equals("Kept weapon")&&Sharpening.remaining(result)>0&&CombatRules.damage(result)==base+1,"Sharpening preserves weapon/wear/name and adds its original one damage");}
        h.succeed();
    }
}
