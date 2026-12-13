package dev.primitivesurvival;

import dev.primitivesurvival.entities.ScentMasking;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class ScentMaskingItem extends Item {
    public ScentMaskingItem(Properties properties){super(properties);}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!level.isClientSide()){
            ScentMasking.apply(player);
            player.getItemInHand(hand).consume(1,player);
            player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
            level.playSound(null,player.getX(),player.getY(),player.getZ(),net.minecraft.sounds.SoundEvents.HONEY_BLOCK_PLACE,net.minecraft.sounds.SoundSource.PLAYERS,1.0F,1.0F);
        }
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> tips,TooltipFlag flag){
        tips.accept(Component.translatable("primitive.scent_masking.description"));
        tips.accept(Component.translatable("primitive.scent_masking.prey"));
    }
}
