package dev.primitivesurvival.crafting;

import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** Server-only source positions. Actual grid stacks, never saved copies, are returned. */
public final class CraftingGridReturns {
    private static final Map<ServerPlayer,List<ItemStack>> ORIGINS=new WeakHashMap<>();
    private static List<ItemStack> supplies(ServerPlayer player){
        var result=new ArrayList<ItemStack>();
        for(int i=0;i<36;i++)result.add(player.getInventory().getItem(i).copy());
        for(int i=0;i<54;i++)result.add(MaterialPouch.get(player).getItem(i).copy());
        result.add(player.getOffhandItem().copy());return result;
    }
    public static void forget(ServerPlayer player){ORIGINS.remove(player);}
    public static void remember(ServerPlayer player){
        if(player.inventoryMenu.getCraftSlots().isEmpty()||!ORIGINS.containsKey(player))ORIGINS.put(player,supplies(player));
    }
    public static void beforeClick(AbstractContainerMenu menu,Player player){
        if(player instanceof ServerPlayer server&&menu==server.inventoryMenu&&server.containerMenu==menu&&menu.getCarried().isEmpty())remember(server);
    }
    public static boolean returnGrid(ServerPlayer player){
        var grid=player.inventoryMenu.getCraftSlots();if(grid.isEmpty()){forget(player);return true;}
        var copies=supplies(player);var original=ORIGINS.get(player);var moving=new ArrayList<ItemStack>();
        for(int i=0;i<9;i++)moving.add(grid.getItem(i).copy());
        // Reserve every original position before fallback insertion can occupy another item's home.
        if(original!=null)for(int i=0;i<copies.size();i++){
            var prior=original.get(i);var target=copies.get(i);
            if(prior.isEmpty()||!target.isEmpty()&&!ItemStack.isSameItemSameComponents(prior,target))continue;
            int room=Math.min(prior.getCount(),prior.getMaxStackSize())-target.getCount();
            for(var stack:moving)if(room>0&&!stack.isEmpty()&&ItemStack.isSameItemSameComponents(stack,prior)){
                int put=Math.min(room,stack.getCount());
                if(target.isEmpty()){target=stack.copyWithCount(put);copies.set(i,target);}else target.grow(put);
                stack.shrink(put);room-=put;
            }
        }
        for(var stack:moving){
            HandCrafting.insert(copies.subList(0,36),stack);
            if(!HandCrafting.insert(copies.subList(36,90),stack))return false;
        }
        // Full return must fit before committing anything; occupied origins never get overwritten.
        for(int i=0;i<36;i++)player.getInventory().setItem(i,copies.get(i));
        for(int i=0;i<54;i++)MaterialPouch.get(player).setItem(i,copies.get(i+36));
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,copies.get(90));
        for(int i=0;i<9;i++)grid.setItem(i,ItemStack.EMPTY);
        forget(player);player.getInventory().setChanged();return true;
    }
}
