package dev.primitivesurvival.tribes;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;

/** One-time, position-seeded natural supplies. No refills or periodic inventory writes. */
public final class CampSupplies {
    private static final String EMMER = "primitive_survival:emmer_grain";
    private static final Map<String,List<String>> GROUPS=Map.of(
        "meat",List.of("minecraft:beef","minecraft:porkchop","minecraft:mutton","minecraft:rabbit","minecraft:chicken","minecraft:salmon","minecraft:cod","primitive_survival:venison","primitive_survival:game_meat","primitive_survival:seafood_meat"),
        "stone",List.of("primitive_survival:stone_pebble","primitive_survival:chert_pebble","primitive_survival:granite_pebble","primitive_survival:quartzite_pebble","primitive_survival:shale_pebble","minecraft:gravel","minecraft:sand"),
        "herbs",List.of("primitive_survival:ginseng","primitive_survival:willow_bark","primitive_survival:tea_leaves","primitive_survival:chili","primitive_survival:coca_leaves","minecraft:shelf_mushroom"),
        "materials",List.of("primitive_survival:branch","primitive_survival:plant_fiber",EMMER,"minecraft:clay_ball","minecraft:bone","minecraft:leather","minecraft:feather","minecraft:egg"));
    public static String category(Item item){
        String id=BuiltInRegistries.ITEM.getKey(item).toString();
        if(GROUPS.get("meat").contains(id)||Set.of("cooked_beef","cooked_porkchop","cooked_mutton","cooked_rabbit","cooked_chicken","cooked_salmon","cooked_cod","cooked_venison","cooked_game_meat","cooked_seafood_meat").contains(BuiltInRegistries.ITEM.getKey(item).getPath()))return "meat";
        if(GROUPS.get("herbs").contains(id))return "herbs";
        if(GROUPS.get("stone").contains(id)||id.startsWith("primitive_survival:")&&id.endsWith("_pebble"))return "stone";
        return "materials";
    }
    public static void fill(Container inventory,long seed,String culture,Item timber,String category){
        if(!GROUPS.containsKey(category)){fill(inventory,seed,culture,timber);return;}
        var random=new Random(seed);var pool=new ArrayList<Item>();for(String id:GROUPS.get(category)){var item=BuiltInRegistries.ITEM.getValue(Identifier.parse(id));if(item!=null&&item!=Items.AIR)pool.add(item);}if(category.equals("materials")&&timber!=Items.AIR)pool.add(timber);
        var slots=new ArrayList<Integer>();for(int i=0;i<inventory.getContainerSize();i++)if(inventory.getItem(i).isEmpty())slots.add(i);Collections.shuffle(slots,random);Collections.shuffle(pool,random);
        int count=Math.min(slots.size(),8+random.nextInt(7));for(int i=0;i<count&&!pool.isEmpty();i++){var item=pool.get(i%pool.size());int amount=category.equals("herbs")?3+random.nextInt(10):category.equals("meat")?8+random.nextInt(17):20+random.nextInt(45);inventory.setItem(slots.get(i),new ItemStack(item,Math.min(item.getDefaultMaxStackSize(),amount)));}inventory.setChanged();
    }
    public static void fill(Container inventory,long seed,String culture,Item timber){
        var random=new Random(seed);var pool=new ArrayList<Item>();
        for(String name:List.of("primitive_survival:branch","primitive_survival:plant_fiber","primitive_survival:stone_pebble","primitive_survival:chert_pebble","primitive_survival:granite_pebble","primitive_survival:quartzite_pebble","primitive_survival:shale_pebble",EMMER,"primitive_survival:ginseng","primitive_survival:willow_bark","primitive_survival:tea_leaves","primitive_survival:chili","minecraft:clay_ball","minecraft:sand","minecraft:gravel","minecraft:bone","minecraft:leather","minecraft:feather","minecraft:egg","minecraft:beef","minecraft:rabbit","minecraft:salmon")){
            var id=Identifier.parse(name);if(BuiltInRegistries.ITEM.containsKey(id)){var item=BuiltInRegistries.ITEM.getValue(id);if(item!=Items.AIR&&!pool.contains(item))pool.add(item);}
        }
        if(timber!=Items.AIR)pool.add(timber);Collections.shuffle(pool,random);
        var slots=new ArrayList<Integer>();for(int i=0;i<inventory.getContainerSize();i++)if(inventory.getItem(i).isEmpty())slots.add(i);Collections.shuffle(slots,random);
        int count=Math.min(Math.min(slots.size(),pool.size()),8+random.nextInt(7));
        for(int i=0;i<count;i++){
            var item=pool.get(i);String id=BuiltInRegistries.ITEM.getKey(item).getPath();boolean herb=Set.of("ginseng","tea_leaves","willow_bark","chili").contains(id),animal=Set.of("leather","egg","beef","rabbit","salmon").contains(id);
            int amount=herb?3+random.nextInt(10):animal?8+random.nextInt(17):20+random.nextInt(45);inventory.setItem(slots.get(i),new ItemStack(item,Math.min(item.getDefaultMaxStackSize(),amount)));
        }inventory.setChanged();
    }
    private CampSupplies(){}
}
