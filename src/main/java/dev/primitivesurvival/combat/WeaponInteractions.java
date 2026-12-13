package dev.primitivesurvival.combat;
import dev.primitivesurvival.mounts.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

/** Keep native hand use available when an interactive NPC is under the crosshair. */
public final class WeaponInteractions {
    public static boolean weapon(ItemStack s){return s.getItem() instanceof ProjectileWeaponItem||s.getItem() instanceof TridentItem||s.getItem() instanceof JavelinItem||s.is(Mounts.BOLA)||s.has(DataComponents.KINETIC_WEAPON);}
    public static boolean held(Player p){return weapon(p.getItemInHand(InteractionHand.MAIN_HAND))||weapon(p.getItemInHand(InteractionHand.OFF_HAND));}
    public static boolean untiedWildHorse(Entity entity){
        if(!Mounts.requiresBola(entity)||!(entity instanceof AbstractHorse h)||h.isTamed())return false;
        return h.level().isClientSide()?((MountAccess)h).primitive$mountPhase()!=1:!Mounts.state(h).captured();
    }
}
