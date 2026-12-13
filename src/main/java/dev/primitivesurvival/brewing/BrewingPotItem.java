package dev.primitivesurvival.brewing;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import dev.primitivesurvival.ModItems;

public final class BrewingPotItem extends Item {
    public BrewingPotItem(Properties p){super(p);}
    @Override public Component getName(ItemStack s){return Component.translatable("primitive.pot."+PotBrews.content(s).stage());}
    @Override public InteractionResult use(Level w,Player p,InteractionHand hand){PotBrews.tick(p.getItemInHand(hand),w);if(!PotBrews.drinkable(p.getItemInHand(hand)))return InteractionResult.PASS;p.startUsingItem(hand);return InteractionResult.CONSUME;}
    @Override public int getUseDuration(ItemStack s,LivingEntity e){return 32;}
    @Override public ItemUseAnimation getUseAnimation(ItemStack s){return ItemUseAnimation.DRINK;}
    @Override public ItemStack finishUsingItem(ItemStack s,Level w,LivingEntity e){
        PotBrews.tick(s,w);if(!w.isClientSide()&&PotBrews.drinkable(s)){
            net.minecraft.world.item.component.Consumables.DEFAULT_DRINK.emitParticlesAndSounds(e.getRandom(),e,s,16);e.gameEvent(net.minecraft.world.level.gameevent.GameEvent.DRINK);
            if(e instanceof Player p){p.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));if(p.getAbilities().instabuild)return s;}
            s.shrink(1);return new ItemStack(ModItems.FIRED_POT);
        }return s;
    }
    @Override public void inventoryTick(ItemStack s,ServerLevel w,Entity owner,EquipmentSlot slot){PotBrews.tick(s,w);}
    @Override public boolean isBarVisible(ItemStack s){return PotBrews.content(s).stage().equals("mash")||PotBrews.fermenting(PotBrews.content(s))||PotBrews.alcohol(s);}
    @Override public int getBarWidth(ItemStack s){var b=PotBrews.content(s);return PotBrews.alcohol(s)?Math.round(13F*b.vinegar()/PotBrews.vinegarTicks(b)):b.stage().equals("mash")?Math.round(13F*b.mash()/b.mashTotal()):Math.round(13F*b.ferment()/b.fermentTotal());}
    @Override public int getBarColor(ItemStack s){return PotBrews.alcohol(s)?0xD9B26C:PotBrews.content(s).stage().equals("mash")?0xD39B45:0x87A952;}
    @Override public void appendHoverText(ItemStack s,TooltipContext c,TooltipDisplay d,Consumer<Component> out,TooltipFlag f){
        var b=PotBrews.content(s);if(b.stage().equals("mash"))out.accept(Component.translatable("primitive.pot.mash_progress",b.mash(),b.mashTotal()).withStyle(ChatFormatting.GOLD));
        if(PotBrews.fermenting(b))out.accept(Component.translatable("primitive.pot.ferment_progress",b.ferment(),b.fermentTotal()).withStyle(ChatFormatting.GREEN));
        if(PotBrews.alcohol(s))out.accept(Component.translatable("primitive.pot.vinegar_progress",b.vinegar(),PotBrews.vinegarTicks(b)).withStyle(ChatFormatting.GOLD));
        if(b.stage().equals("vinegar"))out.accept(Component.translatable("primitive.pot.vinegar_uses",b.vinegarUses()).withStyle(ChatFormatting.GRAY));
        if(b.stage().equals("mash"))out.accept(Component.translatable("primitive.pot.small_hearth").withStyle(ChatFormatting.GRAY));
    }
}
