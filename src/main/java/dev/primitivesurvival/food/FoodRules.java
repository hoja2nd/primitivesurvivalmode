package dev.primitivesurvival.food;

import com.google.gson.*;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.brewing.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** Existing native food components are authoritative; profiles cover culinary non-foods. */
public final class FoodRules {
    public record Profile(String key,String item,boolean stew,boolean addRawFood,boolean cooked,int nutrition,float saturation,String herb,String raw,float poison){}
    private static final Map<String,Profile> PROFILES=read();
    private static Map<String,Profile> read(){
        try(var in=FoodRules.class.getResourceAsStream("/data/primitive_survival/food/ingredients.json");var reader=new InputStreamReader(Objects.requireNonNull(in),StandardCharsets.UTF_8)){
            var result=new TreeMap<String,Profile>();
            for(var e:JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("ingredients").entrySet()){
                var j=e.getValue().getAsJsonObject();String key=e.getKey();var p=new Profile(key,j.has("item")?j.get("item").getAsString():key,j.get("stew").getAsBoolean(),j.has("add_raw_food")&&j.get("add_raw_food").getAsBoolean(),j.has("cooked")&&j.get("cooked").getAsBoolean(),j.get("nutrition").getAsInt(),j.get("saturation").getAsFloat(),j.has("herb")?j.get("herb").getAsString():"",j.has("raw")?j.get("raw").getAsString():key,j.has("poison")?j.get("poison").getAsFloat():0);
                Identifier.parse(key);Identifier.parse(p.item);if(p.nutrition<0||p.nutrition>20||p.saturation<0||p.saturation>20||p.poison<0||p.poison>1)throw new IllegalArgumentException("Invalid food profile "+key);result.put(key,p);
            }return Map.copyOf(result);
        }catch(IOException e){throw new IllegalStateException("Cannot load culinary profiles",e);}
    }
    public static Collection<Profile> profiles(){return PROFILES.values();}
    public static Profile profile(String key){return PROFILES.get(key);}
    public static String key(ItemStack stack){return PotBrews.pot(stack)?"primitive_survival:vinegar":BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    public static Profile profile(ItemStack stack){
        if(stack.isEmpty()||stack.has(ModComponents.STEW)||stack.is(Stews.STEW)||stack.is(Stews.WATER_BOWL))return null;
        if(PotBrews.pot(stack)&&(!PotBrews.content(stack).stage().equals("vinegar")||PotBrews.content(stack).vinegarUses()==0))return null;
        var known=PROFILES.get(key(stack));if(known!=null)return known.stew?known:null;
        var food=stack.get(DataComponents.FOOD);if(food==null)return null;
        return new Profile(key(stack),key(stack),true,false,false,food.nutrition(),food.saturation(),"",key(stack),0);
    }
    public static String rawKey(ItemStack stack){var p=PROFILES.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());return p==null?BuiltInRegistries.ITEM.getKey(stack.getItem()).toString():p.raw;}
    public static FoodProperties food(Profile p){return new FoodProperties(p.nutrition,p.saturation,false);}
    public static Consumable consumable(Profile p){
        if(p.raw.equals("minecraft:pufferfish"))return Consumables.PUFFERFISH;
        var b=Consumables.defaultFood();if(p.poison>0)b.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.POISON,200,0),p.poison));return b.build();
    }
    public static void initialize(){
        for(var p:profiles())if(p.addRawFood)BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM,Identifier.parse(p.item)),(components,context,key)->{
            components.set(DataComponents.FOOD,food(p));components.set(DataComponents.CONSUMABLE,consumable(p));
        });
    }
    public static StewContents contents(net.minecraft.world.Container grid){
        return contents(grid,FoodRules::profile);
    }
    public static StewContents contents(net.minecraft.world.Container grid,java.util.function.Function<ItemStack,Profile> ingredient){
        var quantities=new TreeMap<String,Integer>();var herbKeys=new TreeSet<String>();var risks=new ArrayList<StewContents.Risk>();int nutrition=0;double saturation=0;
        for(int slot=0;slot<9;slot++)if(slot!=4&&!grid.getItem(slot).isEmpty()){
            var stack=grid.getItem(slot);var profile=ingredient.apply(stack);if(profile==null)throw new IllegalArgumentException("Not a culinary ingredient");
            quantities.merge(profile.key,1,Integer::sum);if(!profile.herb.isEmpty())herbKeys.add(profile.herb);
            var food=stack.get(DataComponents.FOOD);nutrition+=food==null?profile.nutrition:food.nutrition();saturation+=food==null?profile.saturation:food.saturation();
            var consumable=stack.get(DataComponents.CONSUMABLE);
            if(consumable!=null)for(var action:consumable.onConsumeEffects())if(action instanceof ApplyStatusEffectsConsumeEffect apply){
                var harmful=apply.effects().stream().filter(e->e.getEffect().value().getCategory()==MobEffectCategory.HARMFUL).map(e->new HerbalDose.Effect(BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value()).toString(),e.getDuration(),e.getAmplifier())).toList();
                if(!harmful.isEmpty())risks.add(new StewContents.Risk(apply.probability(),harmful));
            }
            var suspicious=stack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
            if(suspicious!=null)for(var e:suspicious.effects())if(e.effect().value().getCategory()==MobEffectCategory.HARMFUL)
                risks.add(new StewContents.Risk(1,List.of(new HerbalDose.Effect(BuiltInRegistries.MOB_EFFECT.getKey(e.effect().value()).toString(),e.duration(),0))));
        }
        // Derive risks in canonical ingredient order too, so permutation never changes stacking.
        risks.sort(Comparator.comparing(Object::toString));var full=BrewingData.dose(List.copyOf(herbKeys));
        var weak=new HerbalDose(full.herbs(),full.effects().stream().map(e->new HerbalDose.Effect(e.id(),Math.max(1,e.ticks()/5),Math.max(0,e.amplifier()-1))).toList());
        return new StewContents(quantities.entrySet().stream().map(e->new StewContents.Part(e.getKey(),e.getValue())).toList(),Math.min(20,nutrition),(float)Math.min(20,saturation),weak,risks,false);
    }
    public static Consumable stewConsumable(StewContents contents){
        var b=Consumables.defaultFood();for(var risk:contents.risks())b.onConsume(new ApplyStatusEffectsConsumeEffect(risk.effects().stream().map(FoodRules::effect).toList(),risk.probability()));
        if(!contents.herbs().effects().isEmpty())b.onConsume(new ApplyStatusEffectsConsumeEffect(contents.herbs().effects().stream().map(FoodRules::effect).toList()));return b.build();
    }
    private static MobEffectInstance effect(HerbalDose.Effect e){return new MobEffectInstance(BrewingEffects.effect(e.id()),e.ticks(),e.amplifier());}
    private FoodRules(){}
}
