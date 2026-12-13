package dev.primitivesurvival.brewing;

import com.google.gson.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.network.HandPayloads;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;

/** Book auto-fill uses copies; no inventory changes occur until every return stack fits. */
public final class BrewingCrafting {
    public static String select(ServerPlayer player,BrewingMenu menu,String id){
        if(!(menu.contents instanceof BrewingBlockEntity be))return "busy";
        var row=RecipeCatalog.all().get(id);if(row==null||!be.supports(row)||row.has("legacy")&&row.get("legacy").getAsBoolean())return "missing_station";
        var recipe=RecipeCatalog.resolve(id,row,true);
        var normal=new SimpleContainer(java.util.stream.IntStream.range(0,36).mapToObj(i->player.getInventory().getItem(i).copy()).toArray(ItemStack[]::new));
        var bag=new SimpleContainer(java.util.stream.IntStream.range(0,54).mapToObj(i->MaterialPouch.get(player).getItem(i).copy()).toArray(ItemStack[]::new));
        var pool=new ArrayList<ItemStack>();for(int i=0;i<9;i++)pool.add(be.getItem(i).copy());for(int i=0;i<36;i++)pool.add(normal.getItem(i));for(int i=0;i<54;i++)pool.add(bag.getItem(i));
        var grid=new SimpleContainer(9);
        for(var cell:RecipeLayout.cells(row,0,recipe.materials())){
            var ingredient=recipe.materials().get(cell.ingredient());ItemStack assembled=ItemStack.EMPTY;
            for(var stack:pool){
                if(stack.isEmpty()||!ingredient.items().contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))continue;
                if(row.has("water_slots")&&row.getAsJsonArray("water_slots").asList().stream().anyMatch(e->e.getAsInt()==cell.slot())&&!BrewingItems.water(stack))continue;
                if(!assembled.isEmpty()&&!ItemStack.isSameItemSameComponents(assembled,stack))continue;
                int take=Math.min(cell.count()-assembled.getCount(),stack.getCount());
                if(assembled.isEmpty())assembled=stack.split(take);else{assembled.grow(take);stack.shrink(take);}
                if(assembled.getCount()==cell.count())break;
            }
            if(assembled.getCount()!=cell.count())return "missing_materials_tools_or_space";grid.setItem(cell.slot(),assembled);
        }
        if(!BrewingItems.validInputs(row,grid))return "missing_materials_tools_or_space";
        // Only displaced machine inputs need to be returned; inventory copies already hold consumption.
        for(int i=0;i<9;i++){var left=pool.get(i);MaterialPouch.insert(normal,left);if(!MaterialPouch.insert(bag,left))return "missing_materials_tools_or_space";}
        for(int i=0;i<9;i++)be.setItem(i,grid.getItem(i));
        for(int i=0;i<36;i++)player.getInventory().setItem(i,normal.getItem(i));for(int i=0;i<54;i++)MaterialPouch.get(player).setItem(i,bag.getItem(i));
        be.selected=id;be.setChanged();player.getInventory().setChanged();menu.broadcastChanges();return "";
    }
    public static void request(ServerPlayer player,JsonObject request){
        if(!player.isAlive()||player.isSpectator()||!(player.containerMenu instanceof BrewingMenu menu)||!menu.stillValid(player)||!(menu.contents instanceof BrewingBlockEntity be))return;
        var message=new JsonObject();message.addProperty("status",request.has("select")?select(player,menu,request.get("select").getAsString()):"");
        message.addProperty("station",be.station());message.addProperty("selected",be.selected);var rows=new JsonArray();
        RecipeCatalog.all().entrySet().stream().filter(e->dev.primitivesurvival.crafting.RecipeKnowledge.known(player).contains(e.getKey())&&be.supports(e.getValue())&&!(e.getValue().has("legacy")&&e.getValue().get("legacy").getAsBoolean())).sorted(Map.Entry.comparingByKey()).forEach(e->{
            var row=e.getValue().deepCopy();row.addProperty("id",e.getKey());row.addProperty("available",HandCrafting.canPrepare(player,RecipeCatalog.resolve(e.getKey(),row,true),be,Set.of(0,1,2,3,4,5,6,7,8),Set.of()));row.addProperty("tools_available",true);rows.add(row);
        });message.add("recipes",rows);ServerPlayNetworking.send(player,new HandPayloads.Sync(message.toString()));
    }
}
