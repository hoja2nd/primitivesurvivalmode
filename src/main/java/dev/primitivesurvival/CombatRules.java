package dev.primitivesurvival;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import java.util.*;
/** Defaults follow the same range for client picking and authoritative server attack validation. */
public final class CombatRules {
    public static final float TOOL_REACH=3.5F,SPEAR_REACH=4.5F;
    public static final double KNOCKBACK_SCALE=.5;
    public static final float STONE_KNIFE_DAMAGE=4,OBSIDIAN_KNIFE_DAMAGE=6,IRON_KNIFE_BASE_DAMAGE=2;
    public static final float IRON_KNIFE_DAMAGE=1+IRON_KNIFE_BASE_DAMAGE+ToolMaterial.IRON.attackDamageBonus();
    public static float damage(ItemStack stack){
        return (float)stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND);
    }
    private static ItemAttributeModifiers withDamage(ItemAttributeModifiers original,float totalDamage){
        return original.withModifierAdded(Attributes.ATTACK_DAMAGE,new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,totalDamage-1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
    }
    /** Rebase only known old equipment bases, retaining independent modifiers and component data. */
    public static void updateLegacyWeapon(ItemStack stack){
        updateLegacyComponents(stack);
        var attrs=stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if(attrs==null)return;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(id==null)return;
        if(dev.primitivesurvival.equipment.UpperArmorBalance.migrate(stack,attrs))return;
        if(id.toString().equals("primitive_survival:bronze_longsword")){
            if(attrs.modifiers().stream().anyMatch(e->e.attribute().equals(Attributes.ATTACK_DAMAGE)&&e.modifier().id().equals(Item.BASE_ATTACK_DAMAGE_ID)&&e.modifier().operation()==AttributeModifier.Operation.ADD_VALUE&&e.modifier().amount()==4))stack.set(DataComponents.ATTRIBUTE_MODIFIERS,withDamage(attrs,7));
            return;
        }
        if(id.toString().equals("primitive_survival:stone_axe")||id.toString().equals("primitive_survival:bronze_axe")){
            boolean stone=id.getPath().equals("stone_axe");double old=stone?7:5;
            if(attrs.modifiers().stream().anyMatch(e->e.attribute().equals(Attributes.ATTACK_DAMAGE)&&e.modifier().id().equals(Item.BASE_ATTACK_DAMAGE_ID)&&e.modifier().operation()==AttributeModifier.Operation.ADD_VALUE&&e.modifier().amount()==old))stack.set(DataComponents.ATTRIBUTE_MODIFIERS,withDamage(attrs,stone?7:8));
            return;
        }
        if(id.getNamespace().equals("primitive_survival")&&Set.of("meteoric_iron_knife","meteoric_iron_longsword","meteoric_iron_helmet","meteoric_iron_chestplate").contains(id.getPath())){
            boolean knife=id.getPath().endsWith("_knife"),sword=id.getPath().endsWith("_longsword");
            var armorDefaults=stack.getItem().components().get(DataComponents.ATTRIBUTE_MODIFIERS);
            if((knife||sword)&&stack.getOrDefault(DataComponents.MAX_DAMAGE,0)==400&&stack.getItem().components().getOrDefault(DataComponents.MAX_DAMAGE,0)==375)stack.set(DataComponents.MAX_DAMAGE,375);
            for(var entry:attrs.modifiers()){
                var modifier=entry.modifier();if(modifier.operation()!=AttributeModifier.Operation.ADD_VALUE)continue;
                if((knife||sword)&&entry.attribute().equals(Attributes.ATTACK_DAMAGE)&&modifier.id().equals(Item.BASE_ATTACK_DAMAGE_ID)&&(modifier.amount()==4||sword&&modifier.amount()==7))
                    attrs=withDamage(attrs,knife?6:9);
                else if(!knife&&!sword&&entry.attribute().equals(Attributes.ARMOR)&&modifier.amount()==(id.getPath().endsWith("_helmet")?4:12)&&armorDefaults!=null&&armorDefaults.modifiers().stream().anyMatch(base->base.attribute().equals(Attributes.ARMOR)&&base.modifier().id().equals(modifier.id())&&base.slot().equals(entry.slot())&&base.modifier().amount()==modifier.amount()+1))
                    attrs=attrs.withModifierAdded(Attributes.ARMOR,new AttributeModifier(modifier.id(),modifier.amount()+1,modifier.operation()),entry.slot());
            }
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS,attrs);return;
        }
        boolean sword=id.toString().equals("primitive_survival:iron_longsword")||id.toString().equals("primitive_survival:meteoric_iron_longsword");
        boolean spear=id.getPath().endsWith("_spear")&&(id.getNamespace().equals("minecraft")||id.getNamespace().equals("primitive_survival"));
        if(!sword&&!spear)return;
        var defaults=stack.getItem().components().get(DataComponents.ATTRIBUTE_MODIFIERS);
        if(defaults==null)return;
        var base=defaults.modifiers().stream().filter(e->e.attribute().equals(Attributes.ATTACK_DAMAGE)&&e.modifier().id().equals(Item.BASE_ATTACK_DAMAGE_ID)).findFirst();
        if(base.isEmpty())return;
        double current=base.get().modifier().amount();
        boolean rebalance=id.getPath().equals("iron_spear")||id.getPath().equals("obsidian_spear");boolean fire=id.getPath().equals("fire_hardened_spear");
        if(attrs.modifiers().stream().anyMatch(e->e.attribute().equals(Attributes.ATTACK_DAMAGE)&&e.modifier().id().equals(Item.BASE_ATTACK_DAMAGE_ID)&&e.modifier().operation()==AttributeModifier.Operation.ADD_VALUE&&(e.modifier().amount()==current-(sword?3:1)||rebalance&&e.modifier().amount()==current-2||fire&&e.modifier().amount()==current+1)))
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS,withDamage(attrs,(float)current+1));
    }
    private static void updateLegacyComponents(ItemStack stack){
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());if(id==null)return;
        var kinetic=stack.get(DataComponents.KINETIC_WEAPON);
        float target=id.toString().equals("primitive_survival:fire_hardened_spear")?.75F:id.toString().equals("primitive_survival:bronze_spear")?.9F:0;
        if(kinetic!=null&&target>0&&kinetic.damageMultiplier()==(target==.75F?.9F:.95F))stack.set(DataComponents.KINETIC_WEAPON,new KineticWeapon(kinetic.contactCooldownTicks(),kinetic.delayTicks(),kinetic.dismountConditions(),kinetic.knockbackConditions(),kinetic.damageConditions(),kinetic.forwardMovement(),target,kinetic.sound(),kinetic.hitSound()));
        var block=stack.get(DataComponents.BLOCKS_ATTACKS);
        if(id.toString().equals("primitive_survival:primitive_shield")&&block!=null&&block.blockDelaySeconds()==.25F)stack.set(DataComponents.BLOCKS_ATTACKS,new BlocksAttacks(dev.primitivesurvival.combat.CombatBalance.BLOCK_DELAY,block.disableCooldownScale(),block.damageReductions(),block.itemDamage(),block.bypassedBy(),block.blockSound(),block.disableSound()));
    }
    public static Item.Properties weapon(float totalDamage,float attacksPerSecond,boolean tool){
        var properties=new Item.Properties().attributes(attributes(totalDamage,attacksPerSecond));
        if(tool)properties.component(DataComponents.ATTACK_RANGE,new AttackRange(0,TOOL_REACH,0,TOOL_REACH+2,0,1)).component(DataComponents.WEAPON,new Weapon(1));
        return properties;
    }
    public static ItemAttributeModifiers attributes(float totalDamage,float attacksPerSecond){
        return ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,totalDamage-1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,attacksPerSecond-4,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND).build();
    }
    public static void initialize(){
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM,Identifier.withDefaultNamespace("wooden_spear")),
            (components,context,key)->{
                components.set(DataComponents.MAX_DAMAGE,Math.max(1,Math.round(ToolMaterial.WOOD.durability()/4f)));
                var original=components.build().get(DataComponents.ATTRIBUTE_MODIFIERS);
                components.set(DataComponents.ATTRIBUTE_MODIFIERS,withDamage(original,2));
            });
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM,Identifier.withDefaultNamespace("iron_spear")),
            (components,context,key)->components.set(DataComponents.ATTRIBUTE_MODIFIERS,withDamage(components.build().get(DataComponents.ATTRIBUTE_MODIFIERS),IRON_KNIFE_DAMAGE+1)));
        // Extend ordinary tools by half a block; preserve native damage, speed, mining and enchantment data.
        for(var item:BuiltInRegistries.ITEM){String path=BuiltInRegistries.ITEM.getKey(item).getPath();
            if(!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft"))continue;
            boolean spear=path.endsWith("_spear");
            if(!spear&&!path.endsWith("_axe")&&!path.endsWith("_sword")&&!path.endsWith("_pickaxe")&&!path.endsWith("_shovel")&&!path.endsWith("_hoe"))continue;
            float reach=spear?SPEAR_REACH:TOOL_REACH;
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM,BuiltInRegistries.ITEM.getKey(item)),(components,context,key)->{
                components.set(DataComponents.ATTACK_RANGE,new AttackRange(0,reach,0,reach+2,0,1));
                if(spear){var attrs=components.build().get(DataComponents.ATTRIBUTE_MODIFIERS);components.set(DataComponents.ATTRIBUTE_MODIFIERS,withDamage(attrs,(float)attrs.compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND)+1));}
            });
        }
    }
}
