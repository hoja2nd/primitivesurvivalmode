package dev.primitivesurvival.combat;

import dev.primitivesurvival.CombatRules;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;

/** Server-authoritative weapon/upper-armor matchups; no locality is inferred from names. */
public final class CombatBalance {
    private static TagKey<net.minecraft.world.item.Item> tag(String name){return TagKey.create(Registries.ITEM,Identifier.parse("primitive_survival:"+name));}
    public static final TagKey<net.minecraft.world.item.Item> HARD_ARMOR=tag("combat_hard_upper_armor"),OBSIDIAN_BLADES=tag("combat_obsidian_blades"),OBSIDIAN_AXES=tag("combat_obsidian_axes"),STONE_BLADES=tag("combat_stone_blades"),LONGSWORDS=tag("combat_longswords");
    public static final int MIN_THROW_TICKS=8;
    public static final float BLOCK_DELAY=.15F;
    private record Contact(UUID victim,long tick,float coverage){}
    private static final Map<ItemStack,Contact> CONTACTS=new WeakHashMap<>();
    public static float coverage(LivingEntity target){return (target.getItemBySlot(EquipmentSlot.HEAD).is(HARD_ARMOR)?.25F:0)+(target.getItemBySlot(EquipmentSlot.CHEST).is(HARD_ARMOR)?.75F:0);}
    public static boolean obsidian(ItemStack weapon){return weapon.is(OBSIDIAN_BLADES)||weapon.is(OBSIDIAN_AXES);}
    public static float matchup(ItemStack weapon,LivingEntity target){
        return matchup(weapon,coverage(target));
    }
    public static float matchup(ItemStack weapon,float coverage){float factor=weapon.is(OBSIDIAN_BLADES)?.6F:weapon.is(OBSIDIAN_AXES)?.8F:weapon.is(STONE_BLADES)?.9F:1;return 1-coverage*(1-factor);}
    public static float contact(LivingEntity victim,DamageSource source){
        float covered=source.is(DamageTypeTags.BYPASSES_ARMOR)?0:coverage(victim);var weapon=source.getWeaponItem();
        if(!victim.level().isClientSide()&&weapon!=null&&!weapon.isEmpty())CONTACTS.put(weapon,new Contact(victim.getUUID(),victim.level().getGameTime(),covered));
        return weapon==null?1:matchup(weapon,covered);
    }
    public static float wearCoverage(ItemStack weapon,LivingEntity target){var c=CONTACTS.get(weapon);return c!=null&&c.victim().equals(target.getUUID())&&c.tick()==target.level().getGameTime()?c.coverage():coverage(target);}
    public static float afterArmor(LivingEntity target,DamageSource source,float damage){
        if(source.is(DamageTypeTags.BYPASSES_ARMOR))return damage;
        var weapon=source.getWeaponItem();return weapon==null||weapon.isEmpty()?damage:damage*matchup(weapon,target);
    }
    public static int meleeWear(ItemStack weapon,LivingEntity target,int wear){return obsidian(weapon)&&wearCoverage(weapon,target)>0?wear*2:wear;}
    public static float sweepDamage(ItemStack weapon){return Math.min(3,CombatRules.damage(weapon)*.3F);}
    public static boolean inFront(LivingEntity attacker,LivingEntity target){
        var toward=target.position().subtract(attacker.position()).multiply(1,0,1);var look=attacker.getLookAngle().multiply(1,0,1);
        return toward.lengthSqr()<1e-10||look.lengthSqr()>1e-10&&look.normalize().dot(toward.normalize())>=.5-1e-7;
    }
    private CombatBalance(){}
}
