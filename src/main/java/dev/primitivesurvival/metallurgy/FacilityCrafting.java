package dev.primitivesurvival.metallurgy;

import com.google.gson.*;
import java.util.*;
import java.util.stream.IntStream;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.network.HandPayloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;

public final class FacilityCrafting {
    public static String select(ServerPlayer player,FacilityMenu menu,String id) {
        return select(player,menu,id,"");
    }
    private static boolean canPrepare(ServerPlayer player, FacilityBlockEntity be, String id) {
        var row = RecipeCatalog.all().get(id);
        return row != null && be.supports(row) && be.apparatusReady(row)
            && RecipeKnowledge.known(player).contains(id) && RecipeKnowledge.bookVisible(player, id)
            && HandCrafting.canPrepare(player, RecipeCatalog.resolve(id, row, true), be, be.materials(), Set.of());
    }

    private static String select(ServerPlayer player,FacilityMenu menu,String id,String preferred) {
        RecipeKnowledge.discover(player);
        id = RecipeCatalog.bookChoice(id, menu.facility.selected, preferred, v -> canPrepare(player, menu.facility, v));
        var be=menu.facility; var row=be.layout(RecipeCatalog.all().get(id));
        if(row == null || !be.supports(row)) return "missing_station";
        String problem = be.apparatusProblem(row);
        if (!problem.isEmpty()) return problem;
        RecipeKnowledge.discover(player); if(!RecipeKnowledge.known(player).contains(id)||!RecipeKnowledge.bookVisible(player,id)) return "locked_recipe";
        boolean same=id.equals(be.selected);
        var recipe=RecipeCatalog.resolve(id,row,true);
        boolean gridPrepared=same&&be.batch>0&&RecipeLayout.forGrid(row,recipe,be)!=null;
        int wanted=gridPrepared?Math.min(64,be.batch+1):1;
        if(gridPrepared && be.batch==64) return "";
        var copies=new ArrayList<ItemStack>();
        for(int i=0;i<FacilityBlockEntity.SIZE;i++) copies.add(be.getItem(i).copy());
        for(int i=0;i<36;i++) copies.add(player.getInventory().getItem(i).copy());
        for(int i=0;i<54;i++) copies.add(MaterialPouch.get(player).getItem(i).copy());
        copies.add(player.getOffhandItem().copy());copies.add(ItemStack.EMPTY);
        // The working tool stays in the player's inventory/pouch/offhand.
        boolean toolReady=false;Set<Integer> reserved=new HashSet<>();
        for(var alternative:recipe.alternatives()) {
            if(alternative.isEmpty()) { toolReady=true; break; }
            int chosen=-1;
            for(int i=22;i<copies.size();i++) {
                var s=copies.get(i);
                if(ToolFunctions.of(s).containsAll(alternative.keySet()) && (ToolFunctions.fragile(s)||ToolWear.maximum(s)==0||ToolWear.maximum(s)>ToolWear.damage(s))) { chosen=i; break; }
            }
            if(chosen<0) continue;
            reserved.add(chosen);
            toolReady=true; break;
        }
        if(!toolReady) return "missing_materials_tools_or_space";
        var snapshots=copies.stream().map(s -> new CraftingEngine.Stack(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),ToolWear.damage(s),ToolWear.maximum(s),s.getMaxStackSize(),
            ToolFunctions.of(s),ToolFunctions.fragile(s),true)).toList();
        var options=recipe.materialOptions().stream().map(option -> RecipeCatalysts.scale(row,option,wanted)).toList();
        var scaled=new CraftingEngine.Recipe(recipe.id(),recipe.category(),options.getFirst(),recipe.alternatives(),recipe.station(),recipe.result(),options);
        Set<Integer> sources=new HashSet<>();
        sources.addAll(be.materials()); IntStream.range(22,114).forEach(sources::add);
        sources.removeIf(i->!dev.primitivesurvival.brewing.BrewingItems.validMaterial(row,copies.get(i)));
        int[] amounts=new CraftingEngine().prepareMaterials(snapshots,scaled,sources,reserved);
        if(amounts==null) return same && be.batch>0 ? "" : "missing_materials_tools_or_space";
        var prepared=new ArrayList<ItemStack>();
        for(int i:sources)if(amounts[i]>0)prepared.add(copies.get(i).split(amounts[i]));
        var positioned=RecipeLayout.place(row,recipe,prepared,wanted);
        if(positioned==null || !be.large() && java.util.stream.IntStream.range(0,9).anyMatch(i->i!=4&&!positioned.get(i).isEmpty()))return same&&be.batch>0?"":"missing_materials_tools_or_space";
        var grid=new SimpleContainer(positioned.toArray(ItemStack[]::new));
        if(!dev.primitivesurvival.brewing.BrewingItems.validInputs(row,grid))return "missing_materials_tools_or_space";
        var normal=new SimpleContainer(copies.subList(22,58).toArray(ItemStack[]::new));
        var bag=new SimpleContainer(copies.subList(58,112).toArray(ItemStack[]::new));
        for(int i=0;i<9;i++) { var left=copies.get(i); MaterialPouch.insert(normal,left); if(!MaterialPouch.insert(bag,left)) return "missing_materials_tools_or_space"; }
        for(int i=0;i<9;i++) be.setItem(i,grid.getItem(i));be.bind(player);
        for(int i=0;i<36;i++) player.getInventory().setItem(i,normal.getItem(i));
        for(int i=0;i<54;i++) MaterialPouch.get(player).setItem(i,bag.getItem(i));
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,copies.get(112));// Cell113 is retired.
        be.selectBookRecipe(id,wanted); be.setChanged(); player.getInventory().setChanged(); menu.broadcastChanges(); return "";
    }
    public static void request(ServerPlayer player,JsonObject request) {
        if (!(player.containerMenu instanceof FacilityMenu menu) || !RecipeBookPackets.validRequest(player, request)) return;
        String status=request.has("select") ? select(player,menu,request.get("select").getAsString(),request.has("variant")?request.get("variant").getAsString():"") : "";
        // A rotating card can suggest a metal other than the one placed in the grid.
        if (request.has("select") && status.isEmpty()) request.addProperty("variant", menu.facility.selected);
        RecipeKnowledge.discover(player);
        var message = RecipeBookPackets.message(menu);
        message.addProperty("selected",RecipeKnowledge.permits(player,menu.facility.selected)?RecipeCatalog.bookGroup(menu.facility.selected):""); message.addProperty("status",status); var rows=new JsonArray();
        RecipeCatalog.bookEntries().forEach(e -> {
            if(!menu.facility.supports(e.getValue()) || RecipeCatalog.bookVariants(e.getKey()).stream().noneMatch(RecipeKnowledge.known(player)::contains)) return;
            var be = menu.facility;
            String active = RecipeCatalog.bookChoice(e.getKey(), be.selected, v -> canPrepare(player, be, v));
            active = RecipeKnowledge.visibleVariant(player, e.getKey(), active);
            if (active.isEmpty()) return;
            var row = be.layout(RecipeKnowledge.bookRow(player, e.getKey(), active));
            var recipe = RecipeCatalog.resolve(active, row, true);
            String problem = be.apparatusProblem(row);
            if (!problem.isEmpty()) row.addProperty("apparatus_problem", problem);
            row.addProperty("available", problem.isEmpty()
                && HandCrafting.canPrepare(player, recipe, be, be.materials(), Set.of()));
            row.addProperty("tools_available", HandCrafting.toolsAvailable(player, recipe, be, Set.of()));
            row.add("missing_tools", HandCrafting.missingTools(player, recipe, be, Set.of()));
            rows.add(row);
        });
        message.add("recipes",rows); ServerPlayNetworking.send(player,new HandPayloads.Sync(message.toString()));
    }
}
