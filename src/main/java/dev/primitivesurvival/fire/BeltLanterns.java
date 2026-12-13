package dev.primitivesurvival.fire;
import dev.primitivesurvival.storage.MaterialPouch;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
/** Derived display state only: the finite burning lantern stays in its actual inventory slot. */
public final class BeltLanterns {
    public static final AttachmentType<ItemStack> DISPLAY=AttachmentRegistry.create(Identifier.parse("primitive_survival:belt_lantern"),b->b.initializer(()->ItemStack.EMPTY).syncWith(ItemStack.OPTIONAL_STREAM_CODEC,AttachmentSyncPredicate.all()));
    public static ItemStack carried(ServerPlayer p){
        if(!p.isAlive()||p.isSpectator())return ItemStack.EMPTY;long now=dev.primitivesurvival.fire.LightingClock.now();
        for(int i=0;i<36;i++)if(i!=p.getInventory().getSelectedSlot()){var s=p.getInventory().getItem(i);if(s.is(Lanterns.ITEM)&&Lanterns.burning(s,now))return s;}
        var pouch=MaterialPouch.get(p);for(int i=0;i<pouch.getContainerSize();i++){var s=pouch.getItem(i);if(s.is(Lanterns.ITEM)&&Lanterns.burning(s,now))return s;}
        return ItemStack.EMPTY;
    }
    public static ItemStack display(Player p){var s=p.getAttachedOrElse(DISPLAY,ItemStack.EMPTY);return Lanterns.burning(s,dev.primitivesurvival.fire.LightingClock.now())?s:ItemStack.EMPTY;}
    public static Vec3 hip(Player player) {
        double angle = Math.toRadians(player.yBodyRot);
        return player.position().add(-.25*Math.cos(angle)+.1*Math.sin(angle),player.isCrouching()?.55:.75,
            -.25*Math.sin(angle)-.1*Math.cos(angle));
    }

    public static void refresh(ServerPlayer player) {
        var source = carried(player);
        if (!source.isEmpty() && HeldFireWater.wet(player.level(), hip(player))) {
            long now = LightingClock.now();
            do {
                Lanterns.extinguishInPlace(source, now);
                source = carried(player);
            } while (!source.isEmpty());
            player.getInventory().setChanged();
            MaterialPouch.get(player).setChanged();
            player.containerMenu.broadcastChanges();
            player.level().playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, .5F, 1F);
        }
        var next = source.isEmpty() ? ItemStack.EMPTY : source.copyWithCount(1);
        if (!ItemStack.matches(next,player.getAttachedOrElse(DISPLAY,ItemStack.EMPTY))) player.setAttached(DISPLAY,next);
    }
    public static void initialize(){ServerTickEvents.END_SERVER_TICK.register(s->s.getPlayerList().getPlayers().forEach(BeltLanterns::refresh));}
}
