package dev.primitivesurvival.metallurgy;

import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;

/** Quartz and bottles use vanilla IDs; retired cut-gem IDs only decode old saves. */
public final class Minerals {
    public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    private static Item add(String name){
        var id=Identifier.parse("primitive_survival:"+name);
        var properties=new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id));
        if(name.equals("mercury_bottle"))properties.stacksTo(16);
        if(name.endsWith("coin_mold"))properties.stacksTo(16);
        if(Set.of("rough_opal","opal","rough_ruby","ruby","rough_sapphire","sapphire").contains(name))properties.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true);
        var item=Registry.register(BuiltInRegistries.ITEM,id,name.equals("whetstone")?new MeteoricFinish.WhetstoneItem(properties):new Item(properties));ITEMS.put(name,item);return item;
    }
    public static final Item CASSITERITE=add("cassiterite"),GALENA=add("galena"),SPHALERITE=add("sphalerite"),HALITE=add("halite"),CINNABAR=add("cinnabar");
    public static final Item ROUGH_RUBY=add("rough_ruby"),RUBY=add("ruby"),ROUGH_SAPPHIRE=add("rough_sapphire"),SAPPHIRE=add("sapphire"),ROUGH_GARNET=add("rough_garnet"),GARNET=add("garnet"),ROUGH_OPAL=add("rough_opal"),OPAL=add("opal");
    public static final Item ZINC_NUGGET=add("zinc_nugget"),ZINC_INGOT=add("zinc_ingot"),MERCURY_BOTTLE=add("mercury_bottle"),ASH=add("ash"),LIMESTONE_POWDER=add("limestone_powder"),GLASS_BATCH=add("glass_batch"),WHETSTONE=add("whetstone");
    public static final Item TIN_NUGGET=add("tin_nugget"),LEAD_NUGGET=add("lead_nugget"),TIN_INGOT=add("tin_ingot"),LEAD_INGOT=add("lead_ingot"),BRONZE_INGOT=add("bronze_ingot"),BRASS_INGOT=add("brass_ingot");
    public static final Item UNFIRED_COIN_MOLD=add("unfired_coin_mold"),COIN_MOLD=add("coin_mold"),GOLD_COIN=add("gold_coin"),COUNTERFEIT_GOLD_COIN=add("counterfeit_gold_coin");
    public static final Item BRONZE_NUGGET=add("bronze_nugget");
    public static final Map<Item,Item> RETIRED_GEMS=Map.of(RUBY,ROUGH_RUBY,SAPPHIRE,ROUGH_SAPPHIRE,GARNET,ROUGH_GARNET,OPAL,ROUGH_OPAL);
    public static void initialize(){for(String name:List.of("diamond","emerald","amethyst_shard","quartz"))BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM,Identifier.parse("minecraft:"+name)),(components,context,key)->components.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true));}
}
