package dev.primitivesurvival.tribes;

import com.mojang.serialization.Codec;
import dev.primitivesurvival.ToolWear;
import dev.primitivesurvival.crafting.ToolFunctions;
import dev.primitivesurvival.storage.MaterialPouch;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Bound trophies are owner-synced player data, never an item or transferable inventory. */
public final class MolarReputation {
    public static final int FAIR_PRICE_COUNT=128;
    public static final AttachmentType<Long> TYPE=AttachmentRegistry.create(Identifier.parse("primitive_survival:barbarian_molars"),b->b.initializer(()->0L).persistent(Codec.LONG).copyOnDeath().syncWith(ByteBufCodecs.VAR_LONG,AttachmentSyncPredicate.targetOnly()));
    public static void initialize(){}
    public static long count(Player player){return Math.max(0,player.getAttachedOrElse(TYPE,0L));}
    public static boolean award(ServerPlayer player){long count=count(player);if(count==Long.MAX_VALUE)return false;player.setAttached(TYPE,count+1);return true;}
    public static double tradeFactor(TradePartner npc,Player player,double original){
        if(player==null||!(npc instanceof TribeNpc tribal)||tribal.barbarian())return original;
        long count=count(player);
        return count>=FAIR_PRICE_COUNT?1:original+(1-original)*count/FAIR_PRICE_COUNT;
    }
    public static ItemStack hammer(Player player){
        if(usable(player.getMainHandItem()))return player.getMainHandItem();
        if(usable(player.getOffhandItem()))return player.getOffhandItem();
        for(int i=0;i<player.getInventory().getContainerSize();i++)if(usable(player.getInventory().getItem(i)))return player.getInventory().getItem(i);
        if(player instanceof ServerPlayer p)for(var item:MaterialPouch.get(p).items)if(usable(item))return item;
        return ItemStack.EMPTY;
    }
    private static boolean usable(ItemStack item){return !item.isEmpty()&&ToolFunctions.of(item).contains("hammer")&&ToolWear.maximum(item)>0&&ToolWear.damage(item)<ToolWear.maximum(item);}
    public static void wear(ServerPlayer player,ItemStack hammer){
        if(!player.hasInfiniteMaterials()){
            if(ToolWear.stone(hammer)){int next=ToolWear.damage(hammer)+1;if(next>=ToolWear.maximum(hammer)){hammer.shrink(1);ToolWear.set(hammer,0);}else ToolWear.set(hammer,next);}
            else hammer.hurtAndBreak(1,player.level(),player,ignored->{});
        }
        player.getInventory().setChanged();MaterialPouch.get(player).setChanged();player.inventoryMenu.broadcastChanges();
    }
}
