package dev.primitivesurvival;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class StoneItem extends Item {
    public final int stoneDurability;
    public StoneItem(Properties properties) {this(properties,32);}
    public StoneItem(Properties properties,int durability) { super(properties);stoneDurability=durability; }
    @Override public boolean isBarVisible(ItemStack stack) { return ToolWear.damage(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * (1f - (float)ToolWear.damage(stack) / ToolWear.maximum(stack))); }
    @Override public int getBarColor(ItemStack stack) { return 0x55AA55; }
    @Override public void postHurtEnemy(ItemStack stack,net.minecraft.world.entity.LivingEntity target,net.minecraft.world.entity.LivingEntity attacker){
        if(!stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,net.minecraft.resources.Identifier.parse("primitive_survival:flakes")))||!(attacker.level() instanceof net.minecraft.server.level.ServerLevel))return;
        if(attacker instanceof net.minecraft.server.level.ServerPlayer player&&player.hasInfiniteMaterials())return;
        int damage=ToolWear.damage(stack)+dev.primitivesurvival.combat.CombatBalance.meleeWear(stack,target,1);
        if(damage<stoneDurability){ToolWear.set(stack,damage);return;}
        stack.shrink(1);ToolWear.set(stack,0);
    }
}
