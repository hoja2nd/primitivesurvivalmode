package dev.primitivesurvival.equipment;
import dev.primitivesurvival.ModItems;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
public final class ArmShield {
    public static final AttachmentType<ItemStack> TYPE=AttachmentRegistry.create(Identifier.parse("primitive_survival:arm_shield"),b->b.initializer(()->ItemStack.EMPTY).persistent(ItemStack.OPTIONAL_CODEC).copyOnDeath().syncWith(ItemStack.OPTIONAL_STREAM_CODEC,AttachmentSyncPredicate.all()));
    public static boolean shield(ItemStack stack){return !stack.isEmpty()&&stack.has(DataComponents.BLOCKS_ATTACKS);}
    /** The attachment remains readable only to migrate old saves; equipment now uses the native offhand. */
    public static ItemStack get(Player player){var stack=player.getOffhandItem();return shield(stack)?stack:ItemStack.EMPTY;}
    public static void set(Player player,ItemStack stack){player.setItemInHand(InteractionHand.OFF_HAND,stack.copy());}
    public static boolean equipped(Player player){return shield(get(player));}
    public static boolean start(Player player){
        if(!equipped(player)||!player.isAlive()||player.isSpectator())return false;
        if(!player.getCooldowns().isOnCooldown(get(player)))player.startUsingItem(InteractionHand.OFF_HAND);
        return true;
    }
    public static Container container(Player player){return new Container(){
        public int getContainerSize(){return 1;}public boolean isEmpty(){return get(player).isEmpty();}public ItemStack getItem(int i){return get(player);}
        public ItemStack removeItem(int i,int count){var stack=get(player);var result=stack.split(count);setChanged();return result;}
        public ItemStack removeItemNoUpdate(int i){var item=get(player);set(player,ItemStack.EMPTY);return item;}
        public void setItem(int i,ItemStack item){set(player,item);}public void setChanged(){set(player,get(player));}
        public boolean stillValid(Player p){return p==player&&p.isAlive();}public boolean canPlaceItem(int i,ItemStack s){return shield(s);}
        public void clearContent(){set(player,ItemStack.EMPTY);}
    };}
    public static void drop(ServerPlayer player,net.minecraft.server.level.ServerLevel world){
        if(world.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY))return;
        var item=player.getAttachedOrCreate(TYPE);if(!item.isEmpty())player.drop(item.copy(),true,net.minecraft.util.Prediction.SERVER_ONLY);player.setAttached(TYPE,ItemStack.EMPTY);
    }
    public static void migrate(ServerPlayer player){
        var legacy=player.getAttachedOrCreate(TYPE);if(legacy.isEmpty())return;var moving=legacy.copy();player.setAttached(TYPE,ItemStack.EMPTY);
        if(player.getOffhandItem().isEmpty())player.setItemInHand(InteractionHand.OFF_HAND,moving);
        else{player.getInventory().add(moving);if(!moving.isEmpty())player.drop(moving,true,net.minecraft.util.Prediction.SERVER_ONLY);}
        player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();
    }
    public static void initialize(){
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->migrate(handler.player));
    }
}
