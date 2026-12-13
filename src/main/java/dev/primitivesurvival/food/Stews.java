package dev.primitivesurvival.food;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.PotBrews;
import java.util.*;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumables;

public final class Stews {
    private static Item.Properties properties(String name){return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,Identifier.parse("primitive_survival:"+name)));}
    private static Item add(String name,Item item){return Registry.register(BuiltInRegistries.ITEM,Identifier.parse("primitive_survival:"+name),item);}
    public static final Item WATER_BOWL=add("water_clay_bowl",new Item(properties("water_clay_bowl").stacksTo(16).food(new FoodProperties(0,0,true),Consumables.DEFAULT_DRINK).usingConvertsTo(ModItems.FIRED_BOWL)));
    public static final Item STEW=add("stew",new StewItem(properties("stew").stacksTo(16).usingConvertsTo(ModItems.FIRED_BOWL)));
    public static final Map<String,Item> GRILLED=grilled();
    private static Map<String,Item> grilled(){
        var result=new TreeMap<String,Item>();for(var p:FoodRules.profiles())if(p.cooked()){
            var name=Identifier.parse(p.item()).getPath();result.put(name,add(name,new Item(properties(name).food(FoodRules.food(p),FoodRules.consumable(p)))));
        }return Map.copyOf(result);
    }
    public static ItemStack prepared(StewContents data){return apply(new ItemStack(STEW),data);}
    public static boolean isRaw(ItemStack stack) {
        var contents = stack.get(ModComponents.STEW);
        return stack.is(STEW) && contents != null && !contents.cooked();
    }
    public static ItemStack heat(ItemStack raw) {
        return apply(raw.copyWithCount(1), raw.get(ModComponents.STEW).heated());
    }
    public static ItemStack apply(ItemStack stack,StewContents data){stack.set(ModComponents.STEW,data);
        if(data.cooked()){stack.set(DataComponents.FOOD,new FoodProperties(data.nutrition(),data.saturation(),data.nutrition()==0||!data.herbs().herbs().isEmpty()));stack.set(DataComponents.CONSUMABLE,FoodRules.stewConsumable(data));}
        else{stack.remove(DataComponents.FOOD);stack.remove(DataComponents.CONSUMABLE);}
        stack.set(DataComponents.ITEM_MODEL,Identifier.parse(data.cooked()?"primitive_survival:stew":"primitive_survival:uncooked_stew"));return stack;
    }
    public static void initialize(){
        FoodRules.initialize();UseItemCallback.EVENT.register((player,level,hand)->{
            if(PotBrews.fillFromWater(player,level,hand,ModItems.FIRED_BOWL,()->new ItemStack(WATER_BOWL)))return InteractionResult.SUCCESS;
            return InteractionResult.PASS;
        });
    }
    private Stews(){}
}
