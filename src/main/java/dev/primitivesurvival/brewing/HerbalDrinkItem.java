package dev.primitivesurvival.brewing;

import java.util.function.Consumer;
import dev.primitivesurvival.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffectInstance;

public final class HerbalDrinkItem extends Item {
    HerbalDrinkItem(Properties props){super(props);}
    @Override public Component getName(ItemStack stack){
        var dose=stack.get(ModComponents.HERBAL_DOSE);var name=super.getName(stack).copy();
        if(dose!=null&&!dose.herbs().isEmpty()){
            name.append("(");for(int i=0;i<dose.herbs().size();i++){if(i>0)name.append(", ");name.append(BrewingItems.herbName(dose.herbs().get(i)));}name.append(")");
        }
        return name;
    }
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){player.startUsingItem(hand);return InteractionResult.CONSUME;}
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack){return ItemUseAnimation.DRINK;}
    @Override public int getUseDuration(ItemStack stack,LivingEntity entity){return 32;}
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity){
        if(!level.isClientSide()){
            net.minecraft.world.item.component.Consumables.DEFAULT_DRINK.emitParticlesAndSounds(entity.getRandom(),entity,stack,16);entity.gameEvent(net.minecraft.world.level.gameevent.GameEvent.DRINK);
            var dose=stack.get(ModComponents.HERBAL_DOSE);
            if(dose!=null)for(var e:dose.effects()){
                if(!BrewingEffects.exists(e.id()))continue;
                entity.addEffect(new MobEffectInstance(BrewingEffects.effect(e.id()),duration(e),e.amplifier()));
            }
            if(entity instanceof Player player){player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));if(player.getAbilities().instabuild)return stack;}
            stack.shrink(1);
            if(stack.isEmpty())return new ItemStack(Items.GLASS_BOTTLE);
            entity.handleExtraItemsCreatedOnUse(new ItemStack(Items.GLASS_BOTTLE));
        }
        return stack;
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> out,TooltipFlag flag){
        var dose=stack.get(ModComponents.HERBAL_DOSE);
        if(dose==null){if(stack.is(BrewingItems.STIMULANT)||stack.is(BrewingItems.RESTORATIVE)||stack.is(BrewingItems.ULTIMATE))out.accept(Component.translatable("primitive.brewing.no_herbs").withStyle(ChatFormatting.GRAY));return;}
        for(var e:dose.effects()){
            if(!BrewingEffects.exists(e.id()))continue;
            int ticks=duration(e);String time=String.format(java.util.Locale.ROOT,"%d:%02d",ticks/1200,ticks/20%60);
            var line=Component.translatable(BrewingEffects.effect(e.id()).value().getDescriptionId()).copy();
            if(e.id().equals("primitive_survival:herbal_attack_speed")||e.id().equals("primitive_survival:herbal_speed"))line.append(" +"+number(BrewingEffects.amount(e.id(),e.amplifier())*100)+"%");
            else if(e.id().equals("primitive_survival:herbal_strength"))line.append(" +"+number(BrewingEffects.amount(e.id(),e.amplifier())));
            else if(!e.id().equals("primitive_survival:damage_delay"))line.append(" "+(e.amplifier()+1));
            out.accept(line.append(" ("+time+")").withStyle(ChatFormatting.BLUE));
        }
        if(dose.herbs().contains("willow"))out.accept(Component.translatable("primitive.brewing.debt_warning").withStyle(ChatFormatting.GOLD));
    }
    private static String number(double value){return java.math.BigDecimal.valueOf(value).setScale(2,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
    private static int duration(HerbalDose.Effect effect){return effect.id().equals("minecraft:regeneration")&&effect.ticks()==600?1200:effect.ticks();}
}
