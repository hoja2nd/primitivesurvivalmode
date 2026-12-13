package dev.primitivesurvival.brewing;

import com.google.gson.JsonObject;
import java.util.*;
import dev.primitivesurvival.ModComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;

public final class BrewingItems {
    public static final Item EMMER=emmer(),SPROUTED=add("sprouted_emmer"),MALT=add("emmer_malt");
    public static final Item FILLED_POT=filledPot();
    public static final Item WORT=add("emmer_wort"),BEER=drink("emmer_beer"),MEAD=drink("mead"),SPIRIT=add("neutral_spirit");
    public static final Item STIMULANT=drink("stimulant_liquor"),RESTORATIVE=drink("restorative_liquor"),ULTIMATE=drink("ultimate_potion");
    public static final Item CHILI=add("chili"),TEA=add("tea_leaves"),COCA=add("coca_leaves"),GINSENG=ginseng(),WILLOW=add("willow_bark");
    private static Item ginseng(){var id=Identifier.parse("primitive_survival:ginseng");return Registry.register(BuiltInRegistries.ITEM,id,new GinsengRoots.PlantingItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id))));}
    private static Item add(String name){return register(name,false);}
    private static Item emmer(){var id=Identifier.parse("primitive_survival:emmer_grain");return Registry.register(BuiltInRegistries.ITEM,id,new EmmerGrainItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id))));}
    private static Item filledPot(){var id=Identifier.parse("primitive_survival:filled_pot");return Registry.register(BuiltInRegistries.ITEM,id,new BrewingPotItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1).component(DataComponents.CONSUMABLE,net.minecraft.world.item.component.Consumables.DEFAULT_DRINK).component(ModComponents.POT_BREW,new PotBrew("water",0,0,-1,600,2400))));}
    private static Item drink(String name){return register(name,true);}
    private static Item register(String name,boolean drink){
        var id=Identifier.parse("primitive_survival:"+name);var props=new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id));
        if(drink)props.stacksTo(16);
        if(name.equals("emmer_wort"))props.stacksTo(1);
        if(drink)props.component(DataComponents.CONSUMABLE,net.minecraft.world.item.component.Consumables.DEFAULT_DRINK);
        return Registry.register(BuiltInRegistries.ITEM,id,drink?new HerbalDrinkItem(props):new Item(props));
    }
    public static boolean medicine(ItemStack stack){return stack.is(STIMULANT)||stack.is(RESTORATIVE)||stack.is(ULTIMATE)||stack.has(ModComponents.HERBAL_DOSE);}
    public static boolean water(ItemStack stack){return stack.is(Items.POTION)&&stack.getOrDefault(DataComponents.POTION_CONTENTS,PotionContents.EMPTY).is(Potions.WATER);}
    public static void decorate(JsonObject row,ItemStack output){if(row.has("herbs"))output.set(ModComponents.HERBAL_DOSE,BrewingData.dose(BrewingData.herbs(row)));if(row.has("pot_stage")){var source=PotBrews.create(row.get("pot_stage").getAsString());output.set(ModComponents.POT_BREW,PotBrews.content(source));output.set(DataComponents.ITEM_MODEL,source.get(DataComponents.ITEM_MODEL));}}
    /** The slot is the recipe's reference cell, even when a shapeless input is elsewhere. */
    public static boolean validInput(JsonObject row,int slot,ItemStack stack){
        if(row.has("herbs")&&medicine(stack))return false;
        String key=Integer.toString(slot);
        if(row.has("pot_slots")&&row.getAsJsonObject("pot_slots").has(key)){
            if(!PotBrews.pot(stack)||!PotBrews.content(stack).stage().equals(row.getAsJsonObject("pot_slots").get(key).getAsString()))return false;
        }
        if(row.has("water_slots"))for(var value:row.getAsJsonArray("water_slots"))if(value.getAsInt()==slot&&!water(stack))return false;
        if(row.has("full_blends")&&row.getAsJsonObject("full_blends").has(key)){
            var dose=stack.get(ModComponents.HERBAL_DOSE);
            var wanted=row.getAsJsonObject("full_blends").getAsJsonArray(key).asList().stream().map(e->e.getAsString()).collect(java.util.stream.Collectors.toSet());
            if(dose==null||dose.herbs().size()!=wanted.size()||!new HashSet<>(dose.herbs()).equals(wanted))return false;
        }
        return true;
    }
    public static boolean validInputs(JsonObject row,Container grid){
        if(row.has("herbs"))for(int i=0;i<grid.getContainerSize();i++)if(medicine(grid.getItem(i)))return false;
        if(row.has("pot_slots"))for(var e:row.getAsJsonObject("pot_slots").entrySet()){var s=grid.getItem(Integer.parseInt(e.getKey()));if(!PotBrews.pot(s)||!PotBrews.content(s).stage().equals(e.getValue().getAsString()))return false;}
        if(row.has("water_slots"))for(var i:row.getAsJsonArray("water_slots"))if(!water(grid.getItem(i.getAsInt())))return false;
        if(row.has("full_blends")){
            for(var entry:row.getAsJsonObject("full_blends").entrySet()){
                var dose=grid.getItem(Integer.parseInt(entry.getKey())).get(ModComponents.HERBAL_DOSE);
                var wanted=entry.getValue().getAsJsonArray().asList().stream().map(e->e.getAsString()).collect(java.util.stream.Collectors.toSet());
                if(dose==null||dose.herbs().size()!=wanted.size()||!new HashSet<>(dose.herbs()).equals(wanted))return false;
            }
        }
        return true;
    }
    /** Component-aware source filtering before book allocation, including partial blends. */
    public static boolean validMaterial(JsonObject row,ItemStack stack){
        if(row.has("herbs")&&medicine(stack))return false;
        if(row.has("pot_slots")&&PotBrews.pot(stack)&&row.getAsJsonObject("pot_slots").entrySet().stream().noneMatch(e->PotBrews.content(stack).stage().equals(e.getValue().getAsString())))return false;
        if(row.has("water_slots")&&stack.is(Items.POTION)&&!water(stack))return false;
        if(row.has("full_blends"))for(var entry:row.getAsJsonObject("full_blends").entrySet()){
            int slot=Integer.parseInt(entry.getKey());
            for(var layout:row.getAsJsonArray("layouts").get(0).getAsJsonArray()){
                var cell=layout.getAsJsonObject();if(cell.get("slot").getAsInt()!=slot)continue;
                var ingredient=row.getAsJsonArray("materials").get(cell.get("ingredient").getAsInt()).getAsJsonObject();
                if(!stack.is(dev.primitivesurvival.crafting.RecipeCatalog.item(ingredient.get("item").getAsString())))continue;
                var dose=stack.get(ModComponents.HERBAL_DOSE);var wanted=entry.getValue().getAsJsonArray().asList().stream().map(e->e.getAsString()).collect(java.util.stream.Collectors.toSet());
                if(dose==null||dose.herbs().size()!=wanted.size()||!new HashSet<>(dose.herbs()).equals(wanted))return false;
            }
        }
        return true;
    }
    public static Component herbName(String id){return Component.translatable("primitive.herb."+id);}
    public static void initialize(){}
}
