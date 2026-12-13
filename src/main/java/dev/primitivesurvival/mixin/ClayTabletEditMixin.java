package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.primitivesurvival.records.ClayTablets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import org.spongepowered.asm.mixin.*;

/** Use native filtering and page limits, while refusing dried/fired or stale asynchronous edits. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ClayTabletEditMixin {
    @Shadow public ServerPlayer player;
    @Shadow protected abstract CompletableFuture<List<FilteredText>> filterTextPacket(List<String> texts);
    @Shadow protected abstract Filterable<String> filterableFromOutgoing(FilteredText text);
    @Unique private final Map<ItemStack,Long> primitive$tabletWrites=new WeakHashMap<>();
    @Unique private long primitive$tabletSequence;
    @WrapMethod(method="handleEditBook")
    private void primitive$clayPages(ServerboundEditBookPacket packet,Operation<Void> original){
        var server=player.level().getServer();if(!server.isSameThread()){server.execute(()->primitive$processTablet(packet,original));return;}primitive$processTablet(packet,original);
    }
    @Unique private void primitive$processTablet(ServerboundEditBookPacket packet,Operation<Void> original){
        int slot=packet.slot();if(!Inventory.isHotbarSlot(slot)&&slot!=40){original.call(packet);return;}var stack=player.getInventory().getItem(slot);if(!ClayTablets.is(stack)){original.call(packet);return;}
        if(!player.isAlive()||player.isSpectator()||ClayTablets.locked(stack,player.level())||packet.pages().size()>ClayTablets.MAX_PAGES||packet.pages().stream().anyMatch(p->p.length()>WritableBookContent.PAGE_EDIT_LENGTH)){primitive$rejectTablet();return;}
        long sequence=++primitive$tabletSequence;primitive$tabletWrites.put(stack,sequence);
        filterTextPacket(packet.pages()).thenAcceptAsync(filtered->{
            if(player.getInventory().getItem(slot)!=stack||!Objects.equals(primitive$tabletWrites.get(stack),sequence)||!player.isAlive()||ClayTablets.locked(stack,player.level())){primitive$rejectTablet();return;}
            // Titles/signatures never transmute a clay tablet into a written book.
            stack.set(DataComponents.WRITABLE_BOOK_CONTENT,new WritableBookContent(filtered.stream().map(this::filterableFromOutgoing).toList()));ClayTablets.refresh(stack,player.level());player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();
        },player.level().getServer());
    }
    @Unique private void primitive$rejectTablet(){player.sendSystemMessage(Component.translatable("primitive.tablet.locked"));player.inventoryMenu.broadcastFullState();}
}
