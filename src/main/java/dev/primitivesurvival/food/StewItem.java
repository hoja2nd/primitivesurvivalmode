package dev.primitivesurvival.food;

import dev.primitivesurvival.ModComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class StewItem extends Item {
    StewItem(Properties properties){super(properties);}
    @Override public Component getName(ItemStack stack){var data=stack.get(ModComponents.STEW);return data!=null&&!data.cooked()?Component.translatable("item.primitive_survival.uncooked_stew"):super.getName(stack);}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){var data=player.getItemInHand(hand).get(ModComponents.STEW);return data==null||!data.cooked()?InteractionResult.FAIL:super.use(level,player,hand);}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> out,TooltipFlag flag){
        var data=stack.get(ModComponents.STEW);if(data==null)return;
        out.accept(Component.translatable("primitive.stew.ingredients",data.portions()).withStyle(ChatFormatting.GRAY));
        for(var part:data.ingredients()){
            var name=part.item().equals("primitive_survival:vinegar")?Component.translatable("primitive.pot.vinegar"):Component.translatable(BuiltInRegistries.ITEM.getValue(Identifier.parse(part.item())).getDescriptionId());
            out.accept(Component.literal(" • ").append(name).append(" ×"+part.count()).withStyle(ChatFormatting.GRAY));
        }
        if(!data.cooked())out.accept(Component.translatable("primitive.stew.needs_heat").withStyle(ChatFormatting.GOLD));
        out.accept(Component.translatable("primitive.stew.nutrition",data.nutrition(),java.math.BigDecimal.valueOf(data.saturation()).setScale(1,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()).withStyle(ChatFormatting.GRAY));
        for(var e:data.herbs().effects())out.accept(Component.translatable(dev.primitivesurvival.brewing.BrewingEffects.effect(e.id()).value().getDescriptionId()).copy().append(" "+(e.amplifier()+1)+" ("+e.ticks()/20+"s)").withStyle(ChatFormatting.BLUE));
        if(!data.risks().isEmpty())out.accept(Component.translatable("primitive.stew.toxic").withStyle(ChatFormatting.RED));
    }
}
