package dev.primitivesurvival.fire;

import dev.primitivesurvival.Embers;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Common hand interaction and break effects. Each bottle owns its lit impact behavior. */
public abstract class ThrownBottle extends ThrowableItemProjectile {
    protected ThrownBottle(EntityType<? extends ThrownBottle> type,Level level) {super(type,level);}
    protected ThrownBottle(EntityType<? extends ThrownBottle> type,LivingEntity owner,Level level,ItemStack stack) {
        super(type,owner,level,stack);
    }

    protected static Item register(Identifier id,Item.Properties properties,Supplier<Item> lit,
                                   Projectile.ProjectileFactory<? extends ThrownBottle> factory) {
        properties.setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1);
        return Registry.register(BuiltInRegistries.ITEM,id,new BottleItem(properties,lit,factory));
    }

    private static final class BottleItem extends Item {
        private final Supplier<Item> lit;
        private final Projectile.ProjectileFactory<? extends ThrownBottle> factory;

        private BottleItem(Item.Properties properties,Supplier<Item> lit,Projectile.ProjectileFactory<? extends ThrownBottle> factory) {
            super(properties);
            this.lit=lit;
            this.factory=factory;
        }

        @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            var source = lit!=null ? Campfires.ignitionSource(player,hand) : ItemStack.EMPTY;
            if (!source.isEmpty()) {
                light(server,player,hand);
                if (Embers.is(source)) {
                    source.consume(1,player);
                    player.getInventory().setChanged();
                    if (player instanceof ServerPlayer owner) MaterialPouch.get(owner).setChanged();
                }
                player.inventoryMenu.broadcastChanges();
            } else {
                Projectile.spawnProjectileFromRotation(factory,server,stack,player,-10,.85F,1F);
                server.playSound(null,player.blockPosition(),SoundEvents.SPLASH_POTION_THROW,SoundSource.PLAYERS,.55F,1F);
                stack.consume(1,player);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static boolean unlit(ItemStack stack) {
        return stack.getItem() instanceof BottleItem item && item.lit!=null;
    }

    public static void light(ServerLevel world,Player player,InteractionHand hand) {
        var held=player.getItemInHand(hand);
        if (!(held.getItem() instanceof BottleItem item) || item.lit==null) return;
        player.setItemInHand(hand,held.transmuteCopy(item.lit.get()));
        world.playSound(null,player.blockPosition(),SoundEvents.FIRECHARGE_USE,SoundSource.PLAYERS,1,1);
    }

    @Override protected final void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel world) || isRemoved()) return;
        world.playSound(null,blockPosition(),SoundEvents.SPLASH_POTION_BREAK,SoundSource.BLOCKS,1,1);
        var at=hit.getLocation();
        world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,getItem().getItem()),
            at.x,at.y,at.z,12,.1,.1,.1,.08);
        if (getItem().is(litItem()) && getOwner() instanceof Player player && player.mayBuild())
            onLitHit(world,hit,player);
        discard();
    }

    protected abstract Item litItem();
    protected abstract void onLitHit(ServerLevel world,HitResult hit,Player player);
}
