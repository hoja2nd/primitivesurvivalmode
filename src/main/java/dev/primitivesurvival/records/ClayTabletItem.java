package dev.primitivesurvival.records;
import dev.primitivesurvival.crafting.RecipeLessons;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class ClayTabletItem extends WritableBookItem {
    public ClayTabletItem(Properties properties){super(properties);}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if (player instanceof ServerPlayer reader) RecipeLessons.read(reader, player.getItemInHand(hand));
        return super.use(level,player,hand);
    }
    @Override public void inventoryTick(ItemStack stack,ServerLevel level,Entity owner,EquipmentSlot slot){ClayTablets.refresh(stack,level);}
    @Override public boolean isBarVisible(ItemStack stack){var s=ClayTablets.state(stack);return !s.fired()&&s.started()>=0;}
    @Override public int getBarWidth(ItemStack stack){return Math.round(13F*ClayTablets.elapsed(stack,ClayTablets.clientTime)/ClayTablets.state(stack).dryingTicks());}
    @Override public int getBarColor(ItemStack stack){return 0xB0A48D;}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> out,TooltipFlag flag){
        var s=ClayTablets.state(stack);long now=ClayTablets.clientTime;
        if(stack.is(ClayTablets.GOLD))out.accept(Component.translatable("primitive.tablet.gold"));else if(s.fired())out.accept(Component.translatable("primitive.tablet.fired"));else if(ClayTablets.locked(stack,now))out.accept(Component.translatable("primitive.tablet.dry"));else if(s.started()<0)out.accept(Component.translatable("primitive.tablet.wet"));else out.accept(Component.translatable("primitive.tablet.drying",Math.round(100F*ClayTablets.elapsed(stack,now)/s.dryingTicks()),Math.max(0,(s.dryingTicks()-ClayTablets.elapsed(stack,now)+19)/20)));
        if(ClayTablets.written(stack))out.accept(Component.translatable("primitive.tablet.read"));
    }
}
