package dev.primitivesurvival.storage;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Predicate;
import dev.primitivesurvival.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.network.chat.Component;

public final class MaterialPouch extends SimpleContainer {
    public static final int SIZE = 54;
    public static final Codec<MaterialPouch> CODEC = ItemStack.OPTIONAL_CODEC.listOf().xmap(MaterialPouch::from, p -> p.items.stream().map(ItemStack::copy).toList());
    public static final AttachmentType<MaterialPouch> TYPE = AttachmentRegistry.create(Identifier.parse("primitive_survival:materials"),
        b -> b.initializer(() -> new MaterialPouch()).persistent(CODEC).copyOnDeath());
    private static final AttachmentType<List<ItemStack>> ARROWS = AttachmentRegistry.create(Identifier.parse("primitive_survival:pouch_arrows"),
        b -> b.initializer(List::of).syncWith(ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(SIZE)),AttachmentSyncPredicate.targetOnly()));
    public MaterialPouch() { super(SIZE); }
    private static MaterialPouch from(List<ItemStack> stacks) {
        if (stacks.size() > SIZE) throw new IllegalArgumentException("Pouch size");
        var pouch = new MaterialPouch();
        for(int i = 0; i < stacks.size(); i++) pouch.setItem(i, stacks.get(i));
        return pouch;
    }
    public static MaterialPouch get(ServerPlayer player) { return player.getAttachedOrCreate(TYPE); }
    public static void dropOnDeath(ServerPlayer player, net.minecraft.server.level.ServerLevel level) {
        if(level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY)) return;
        var pouch = get(player);
        for(int i = 0; i < SIZE; i++) {
            var stack = pouch.getItem(i);
            if(!stack.isEmpty() && !net.minecraft.world.item.enchantment.EnchantmentHelper.has(stack,
                net.minecraft.world.item.enchantment.EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP))
                player.drop(stack.copy(), true, net.minecraft.util.Prediction.SERVER_ONLY);
            pouch.setItem(i, ItemStack.EMPTY);
        }
    }
    /** Only the server's actual cursor stack can be deposited; clients never supply items/counts. */
    public static void depositCarried(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !player.containerMenu.stillValid(player)) return;
        insert(get(player), player.containerMenu.getCarried());
        player.containerMenu.broadcastChanges();
    }
    /** An acquired stack only tops up compatible slots already holding items. */
    public static void topUp(ServerPlayer player, ItemStack moving) {
        if (moving.isEmpty() || !moving.isStackable()) return;
        var pouch = player.getAttached(TYPE);
        if (pouch != null && mergeExisting(pouch, moving)) pouch.setChanged();
    }
    private static boolean mergeExisting(Container container, ItemStack moving) {
        boolean changed = false;
        for(int i = 0; i < container.getContainerSize(); i++) {
            var target = container.getItem(i);
            if (target == moving || target.isEmpty() || !ItemStack.isSameItemSameComponents(target, moving)) continue;
            int put = Math.min(target.getMaxStackSize() - target.getCount(), moving.getCount());
            if (put <= 0) continue;
            target.grow(put); moving.shrink(put);
            changed = true;
            if (moving.isEmpty()) break;
        }
        return changed;
    }
    public static boolean insert(Container container, ItemStack moving) {
        if (moving.isEmpty()) return true;
        mergeExisting(container, moving);
        if (moving.isEmpty()) { container.setChanged(); return true; }
        for(int i = 0; i < container.getContainerSize(); i++) if (container.getItem(i).isEmpty()) {
            int put = Math.min(moving.getMaxStackSize(), moving.getCount());
            container.setItem(i, moving.copyWithCount(put)); moving.shrink(put);
            if (moving.isEmpty()) { container.setChanged(); return true; }
        }
        container.setChanged(); return false;
    }
    public static void open(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new MaterialPouchMenu(id, inventory, get(player)), Component.translatable("primitive.pouch")));
    }
    public static ItemStack arrow(Player player,Predicate<ItemStack> supported){
        if(player instanceof ServerPlayer owner){
            var pouch=owner.getAttached(TYPE);
            if(pouch==null)return ItemStack.EMPTY;
            for(var stack:pouch.items)if(stack.is(ItemTags.ARROWS)&&supported.test(stack))return stack;
        }else{
            for(var stack:player.getAttachedOrElse(ARROWS,List.of()))if(supported.test(stack))return stack;
        }
        return ItemStack.EMPTY;
    }
    private static void syncArrows(ServerPlayer player){
        var pouch=player.getAttached(TYPE);
        var previous=player.getAttachedOrElse(ARROWS,List.of());
        var current=new ArrayList<ItemStack>();
        if(pouch!=null)for(var stack:pouch.items)if(stack.is(ItemTags.ARROWS))current.add(stack);
        if(current.size()==previous.size()){
            int i=0;
            while(i<current.size()&&ItemStack.isSameItemSameComponents(current.get(i),previous.get(i)))i++;
            if(i==current.size())return;
        }
        player.setAttached(ARROWS,current.stream().map(stack->stack.copyWithCount(1)).toList());
    }
    public static void initialize(){
        ServerTickEvents.END_SERVER_TICK.register(server->server.getPlayerList().getPlayers().forEach(MaterialPouch::syncArrows));
    }
}
