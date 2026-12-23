package dev.primitivesurvival.equipment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.primitivesurvival.CombatRules;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Final defaults, installed after native tools, reach and mod materials. */
public final class MetalBalance {
    private record Previous(int maximum, ItemAttributeModifiers attributes) {}
    private static final Map<Item,Previous> previous=new IdentityHashMap<>();
    private static final String MOD="primitive_survival:", MC="minecraft:";

    public static void initialize(){
        tool(MOD+"iron_longsword",500);
        tool(MC+"iron_sword",500);
        tool(MC+"iron_axe",750);
        tool(MC+"iron_shovel",500);
        tool(MOD+"bronze_longsword",400);
        tool(MOD+"bronze_axe",600);
        tool(MOD+"bronze_shovel",400);
        tool(MOD+"gold_longsword",64);
        tool(MOD+"gold_axe",96);
        tool(MC+"golden_sword",64);
        tool(MC+"golden_axe",96);
        tool(MOD+"meteoric_iron_knife",375);
        tool(MOD+"meteoric_iron_longsword",750);
        change(MOD+"netherite_knife",750,7,2.5f,0);
        change(MOD+"netherite_longsword",1500,10,1.4f,0);
        change(MC+"netherite_sword",1500,10,1.4f,0);
        change(MC+"netherite_spear",750,8,.87f,0);
        change(MC+"netherite_axe",2250,10,.8f,0);
        change(MC+"netherite_shovel",1500,6.5f,.9f,0);
        change(MC+"netherite_pickaxe",3750,6,1.05f,0);
        change(MOD+"netherite_hammer",7500,8,1.2f,0);
        change(MC+"netherite_helmet",495,0,0,5);
        change(MC+"netherite_chestplate",720,0,0,15);
        change(MC+"netherite_leggings",675,0,0,4);
    }

    private static void tool(String id,int maximum){change(id,maximum,0,0,0);}

    private static void change(String name,int maximum,float attack,float speed,int defense){
        var id=Identifier.parse(name);
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM,id),(builder,context,key)->{
            var before=builder.build();
            var attrs=before.get(DataComponents.ATTRIBUTE_MODIFIERS);
            previous.put(BuiltInRegistries.ITEM.getValue(id),new Previous(before.get(DataComponents.MAX_DAMAGE),attrs));
            builder.set(DataComponents.MAX_DAMAGE,maximum);
            if(attack>0){
                var result=attrs;
                for(var e:CombatRules.attributes(attack,speed).modifiers())
                    result=result.withModifierAdded(e.attribute(),e.modifier(),e.slot());
                builder.set(DataComponents.ATTRIBUTE_MODIFIERS,result);
            }
            if(defense>0){
                var result=new ItemAttributeModifiers(attrs.modifiers().stream().map(e->{
                    double value=e.attribute().equals(Attributes.ARMOR)?defense:
                        e.attribute().equals(Attributes.ARMOR_TOUGHNESS)?4:
                        e.attribute().equals(Attributes.KNOCKBACK_RESISTANCE)?.1:e.modifier().amount();
                    return new ItemAttributeModifiers.Entry(e.attribute(),
                        new AttributeModifier(e.modifier().id(),value,e.modifier().operation()),e.slot(),e.display());
                }).toList());
                builder.set(DataComponents.ATTRIBUTE_MODIFIERS,result);
            }
        });
    }

    // Saved stacks normally omit the old maximum. Mark only affected IDs on disk,
    // never on a live item, its packet, or a copy. Read raw DAMAGE before clamping.
    private static ItemStack migrate(ItemStack stack,boolean current){
        var old=previous.get(stack.getItem());
        if(current||old==null)return stack;
        int maximum=stack.getItem().components().get(DataComponents.MAX_DAMAGE);
        int savedMax=stack.getOrDefault(DataComponents.MAX_DAMAGE,0);
        int damage=stack.getOrDefault(DataComponents.DAMAGE,0);
        boolean meteor400=savedMax==400 && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().startsWith("meteoric_iron_");
        int denominator=meteor400?400:old.maximum();
        if(savedMax==denominator||savedMax==maximum){
            if(savedMax!=maximum)stack.set(DataComponents.MAX_DAMAGE,maximum);
            if(damage>0)stack.set(DataComponents.DAMAGE,Math.clamp(
                Math.round((double)damage*maximum/denominator),1,maximum-1));
        }
        var attrs=stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        var defaults=stack.getItem().components().get(DataComponents.ATTRIBUTE_MODIFIERS);
        if(attrs!=null && !attrs.equals(defaults)){
            var result=attrs;
            for(var entry:old.attributes().modifiers()){
                if(!attrs.modifiers().contains(entry))continue;
                for(var next:defaults.modifiers()){
                    if(entry.attribute().equals(next.attribute()) && entry.slot().equals(next.slot())
                        && entry.modifier().id().equals(next.modifier().id()) && !entry.equals(next))
                        result=result.withModifierAdded(next.attribute(),next.modifier(),next.slot());
                }
            }
            if(!attrs.equals(result))stack.set(DataComponents.ATTRIBUTE_MODIFIERS,result);
        }
        return stack;
    }

    public static MapCodec<ItemStack> stacks(MapCodec<ItemStack> base){
        return RecordCodecBuilder.mapCodec(i->i.group(base.forGetter((ItemStack s)->s),
            Codec.BOOL.optionalFieldOf("primitive_wear_v2",false).forGetter(s->previous.containsKey(s.getItem()))
        ).apply(i,MetalBalance::migrate));
    }

    public static MapCodec<ItemStackTemplate> templates(MapCodec<ItemStackTemplate> base){
        return RecordCodecBuilder.mapCodec(i->i.group(base.forGetter((ItemStackTemplate t)->t),
            Codec.BOOL.optionalFieldOf("primitive_wear_v2",false).forGetter(t->previous.containsKey(t.item().value()))
        ).apply(i,(t,current)->{
            if(current||t.components().isEmpty()||!previous.containsKey(t.item().value()))return t;
            var stack=new ItemStack(t.item(),t.count(),t.components());
            return ItemStackTemplate.fromStack(migrate(stack,false));
        }));
    }
    private MetalBalance(){}
}
