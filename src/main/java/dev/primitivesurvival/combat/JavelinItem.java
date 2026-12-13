package dev.primitivesurvival.combat;

import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.CombatRules;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.stats.Stats;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class JavelinItem extends Item {
    public static final int FULL_CHARGE_TICKS=20;
    private final Item spear;
    public JavelinItem(Properties properties,Item spear){super(properties.component(DataComponents.TOOLTIP_DISPLAY,TooltipDisplay.DEFAULT.withHidden(DataComponents.CHARGED_PROJECTILES,true)));this.spear=spear;}
    public Item spear(){return spear;}
    public static float chargeMultiplier(int ticks){return .6F+.4F*Math.clamp((ticks-CombatBalance.MIN_THROW_TICKS)/(float)(FULL_CHARGE_TICKS-CombatBalance.MIN_THROW_TICKS),0,1);}
    public static float payloadImpactDamage(ItemStack payload,int ticks){return payload.isEmpty()?0:CombatRules.damage(payload)*4*chargeMultiplier(ticks);}
    public static float impactDamage(ItemStack launcher){return payloadImpactDamage(Javelins.payload(launcher),FULL_CHARGE_TICKS);}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> tooltip,TooltipFlag flag){
        var payload=Javelins.payload(stack);
        if(!payload.isEmpty()){
            tooltip.accept(Component.translatable("primitive.javelin.impact_damage",ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(impactDamage(stack))).withStyle(ChatFormatting.DARK_GREEN));
        }
    }
    @Override public boolean isBarVisible(ItemStack stack){return Javelins.payload(stack).isDamaged();}
    @Override public int getBarWidth(ItemStack stack){var payload=Javelins.payload(stack);return payload.isEmpty()?0:payload.getBarWidth();}
    @Override public int getBarColor(ItemStack stack){var payload=Javelins.payload(stack);return payload.isEmpty()?0:payload.getBarColor();}
    @Override public int getUseDuration(ItemStack stack,LivingEntity entity){return 72000;}
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack){return ItemUseAnimation.BOW;}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        var payload=Javelins.payload(player.getItemInHand(hand));
        if(payload.isEmpty()||payload.nextDamageWillBreak())return InteractionResult.FAIL;
        player.startUsingItem(hand);return InteractionResult.CONSUME;
    }
    @Override public boolean releaseUsing(ItemStack launcher,Level level,LivingEntity entity,int remaining){
        int chargeTicks=getUseDuration(launcher,entity)-remaining;
        float power=BowItem.getPowerForTime(chargeTicks);
        var spear=Javelins.payload(launcher);
        if(chargeTicks<CombatBalance.MIN_THROW_TICKS||power<.1F||!spear.is(this.spear)||spear.nextDamageWillBreak()||!(entity instanceof Player player))return false;
        if(level instanceof ServerLevel world){
            if(!player.hasInfiniteMaterials()&&spear.isDamageableItem()){
                int jab=spear.getOrDefault(DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(1)).itemDamagePerAttack();
                int halfUnits=jab*3+spear.getOrDefault(ModComponents.JAVELIN_HALF_WEAR,0);
                spear.hurtWithoutBreaking(halfUnits/2,player);
                spear.set(ModComponents.JAVELIN_HALF_WEAR,halfUnits%2);
            }
            String token=UUID.randomUUID().toString();spear.set(ModComponents.JAVELIN_TOKEN,token);
            var projectile=new JavelinEntity(world,player,spear,chargeTicks);
            projectile.shootFromRotation(player,player.getXRot(),player.getYRot(),0,power*3F,.5F);
            if(!world.addFreshEntity(projectile))return false;
            launcher.remove(DataComponents.CHARGED_PROJECTILES);launcher.set(ModComponents.JAVELIN_TOKEN,token);
            player.getInventory().setChanged();player.containerMenu.broadcastChanges();
            if(player instanceof net.minecraft.server.level.ServerPlayer shooter){
                var hand=player.getOffhandItem()==launcher?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
                dev.primitivesurvival.network.JavelinShot.send(shooter,hand,projectile.chargeTicks());
            }
            world.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.TRIDENT_THROW,SoundSource.PLAYERS,1,.8F+power*.3F);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return true;
    }
}
