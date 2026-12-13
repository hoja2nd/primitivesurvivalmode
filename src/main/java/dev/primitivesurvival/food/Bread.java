package dev.primitivesurvival.food;

import com.google.gson.*;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.brewing.HerbalDose;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.world.Container;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;

public final class Bread {
    private static final JsonObject RULES=read();
    private static final Set<String> INGREDIENTS=ingredients();
    public static final BreadContents PLAIN=new BreadContents(List.of(),RULES.get("nutrition").getAsInt(),RULES.get("saturation").getAsFloat(),new HerbalDose(List.of(),List.of()));
    public static final Item FLOUR=add("emmer_flour",new Item.Properties());
    public static final Item DOUGH=add("bread_dough",new Item.Properties().stacksTo(16).component(ModComponents.BREAD,PLAIN));
    private static JsonObject read(){try(var in=Bread.class.getResourceAsStream("/data/primitive_survival/food/bread.json");var r=new InputStreamReader(Objects.requireNonNull(in),StandardCharsets.UTF_8)){return JsonParser.parseReader(r).getAsJsonObject();}catch(IOException e){throw new IllegalStateException("Missing bread rules",e);}}
    private static Set<String> ingredients(){var result=new TreeSet<String>();for(var v:RULES.getAsJsonArray("ingredients")){String id=v.getAsString();Identifier.parse(id);if(FoodRules.profile(id)==null)throw new IllegalArgumentException("Missing bread ingredient profile: "+id);result.add(id);}return Set.copyOf(result);}
    private static Item add(String name,Item.Properties p){var id=Identifier.parse("primitive_survival:"+name);return Registry.register(BuiltInRegistries.ITEM,id,new Item(p.setId(ResourceKey.create(Registries.ITEM,id))));}
    public static FoodRules.Profile profile(ItemStack s){String id=BuiltInRegistries.ITEM.getKey(s.getItem()).toString();return !s.isEmpty()&&INGREDIENTS.contains(id)?FoodRules.profile(id):null;}
    public static boolean plain(ItemStack s){return s.is(DOUGH)&&contents(s).ingredients().isEmpty();}
    public static BreadContents contents(ItemStack s){return s.getOrDefault(ModComponents.BREAD,PLAIN);}
    public static ItemStack mixed(Container grid){var parts=FoodRules.contents(grid,Bread::profile);var data=new BreadContents(parts.ingredients(),Math.min(20,PLAIN.nutrition()+parts.nutrition()),Math.min(20,PLAIN.saturation()+parts.saturation()),parts.herbs());var s=new ItemStack(DOUGH);s.set(ModComponents.BREAD,data);return s;}
    public static ItemStack baked(ItemStack dough){var data=contents(dough);var s=new ItemStack(Items.BREAD);
        if(data.equals(PLAIN)&&data.nutrition()==5&&data.saturation()==6)return s;
        s.set(ModComponents.BREAD,data);s.set(DataComponents.FOOD,new FoodProperties(data.nutrition(),data.saturation(),!data.herbs().herbs().isEmpty()));
        s.set(DataComponents.CONSUMABLE,FoodRules.stewConsumable(new StewContents(data.ingredients(),data.nutrition(),data.saturation(),data.herbs(),List.of(),true)));return s;
    }
    public static void tooltip(ItemStack s,Consumer<Component> out){var data=s.get(ModComponents.BREAD);if(data==null)return;
        out.accept(Component.translatable("primitive.bread.ingredients",data.portions()).withStyle(ChatFormatting.GRAY));
        for(var part:data.ingredients())out.accept(Component.literal(" • ").append(Component.translatable(BuiltInRegistries.ITEM.getValue(Identifier.parse(part.item())).getDescriptionId())).append(" ×"+part.count()).withStyle(ChatFormatting.GRAY));
        if(s.is(DOUGH))out.accept(Component.translatable("primitive.stew.needs_heat").withStyle(ChatFormatting.GOLD));
        out.accept(Component.translatable("primitive.stew.nutrition",data.nutrition(),java.math.BigDecimal.valueOf(data.saturation()).setScale(1,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()).withStyle(ChatFormatting.GRAY));
        for(var e:data.herbs().effects())out.accept(Component.translatable(dev.primitivesurvival.brewing.BrewingEffects.effect(e.id()).value().getDescriptionId()).copy().append(" "+(e.amplifier()+1)+" ("+e.ticks()/20+"s)").withStyle(ChatFormatting.BLUE));
    }
    public static void initialize(){}
    private Bread(){}
}
