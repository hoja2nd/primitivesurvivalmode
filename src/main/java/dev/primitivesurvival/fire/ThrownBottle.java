package dev.primitivesurvival.fire;

import dev.primitivesurvival.Embers;
import dev.primitivesurvival.ModComponents;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;

/** Common hand interaction and break effects. Each bottle owns its lit impact behavior. */
public abstract class ThrownBottle extends ThrowableItemProjectile {
    public static final long BURN_MILLIS=120_000L;
    private Vec3 flightStart;

    protected ThrownBottle(EntityType<? extends ThrownBottle> type,Level level) {super(type,level);}
    protected ThrownBottle(EntityType<? extends ThrownBottle> type,LivingEntity owner,Level level,ItemStack stack) {
        super(type,owner,level,stack);
    }

    protected static Item register(Identifier id,Item.Properties properties,boolean lit,Supplier<Item> other,
                                   Projectile.ProjectileFactory<? extends ThrownBottle> factory) {
        properties.setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1);
        return Registry.register(BuiltInRegistries.ITEM,id,new BottleItem(properties,lit,other,factory));
    }

    private static final class BottleItem extends Item {
        private final boolean lit;
        private final Supplier<Item> other;
        private final Projectile.ProjectileFactory<? extends ThrownBottle> factory;

        private BottleItem(Item.Properties properties,boolean lit,Supplier<Item> other,Projectile.ProjectileFactory<? extends ThrownBottle> factory) {
            super(properties);
            this.lit=lit;
            this.other=other;
            this.factory=factory;
        }

        @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if(dev.primitivesurvival.difficulty.EraContent.denied(level,stack))return InteractionResult.FAIL;
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            boolean submerged=player.isUnderWater() || HeldFireWater.wet(server,player.getEyePosition());
            if (lit && submerged) {
                player.setItemInHand(hand,extinguish(stack));
                return InteractionResult.SUCCESS;
            }
            if (lit) {
                stack=tickFlame(stack,LightingClock.now());
                if (stack!=player.getItemInHand(hand)) player.setItemInHand(hand,stack);
                if (unlit(stack)) return InteractionResult.SUCCESS;
            }
            var source = lit ? ItemStack.EMPTY : Campfires.ignitionSource(player,hand);
            if (!source.isEmpty()) {
                if (submerged) return InteractionResult.FAIL;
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
        return stack.getItem() instanceof BottleItem item && !item.lit;
    }

    public static boolean isLit(ItemStack stack) {
        return stack.getItem() instanceof BottleItem item && item.lit;
    }

    /** The deadline travels with the bottle. Older saves and newly granted lit items start once. */
    public static ItemStack tickFlame(ItemStack stack,long now) {
        if (!(stack.getItem() instanceof BottleItem item) || !item.lit) return stack;
        var deadline=stack.get(ModComponents.BOTTLE_DEADLINE);
        if (deadline==null) {
            var started=stack.copy();
            started.set(ModComponents.BOTTLE_DEADLINE,now+BURN_MILLIS);
            return started;
        }
        if (now<deadline) return stack;
        return extinguish(stack);
    }

    public static ItemStack extinguish(ItemStack stack) {
        if (!(stack.getItem() instanceof BottleItem item) || !item.lit) return stack;
        var cold=stack.transmuteCopy(item.other.get());
        cold.remove(ModComponents.BOTTLE_DEADLINE);
        return cold;
    }

    public static void light(ServerLevel world,Player player,InteractionHand hand) {
        var held=player.getItemInHand(hand);
        if(player.isUnderWater() || HeldFireWater.wet(world,player.getEyePosition())
                || dev.primitivesurvival.difficulty.EraContent.denied(world,held))return;
        if (!(held.getItem() instanceof BottleItem item) || item.lit) return;
        var burning=held.transmuteCopy(item.other.get());
        burning.set(ModComponents.BOTTLE_DEADLINE,LightingClock.now()+BURN_MILLIS);
        player.setItemInHand(hand,burning);
        world.playSound(null,player.blockPosition(),SoundEvents.FIRECHARGE_USE,SoundSource.PLAYERS,1,1);
    }

    @Override public void tick() {
        if (!level().isClientSide()) {
            flightStart=position();
            var stack=getItem();
            var updated=tickFlame(stack,LightingClock.now());
            if (updated!=stack) setItem(updated);
        }
        super.tick();
        if (!level().isClientSide() && !isRemoved()) checkWater(position());
    }

    // Trace only the actual flight segment. A fast bottle can cross water and hit dry ground in one tick.
    private void checkWater(Vec3 end) {
        if (!isLit(getItem())) return;
        boolean wet=HeldFireWater.wet(level(),end);
        if (!wet && flightStart!=null) {
            var hit=level().clip(new ClipContext(flightStart,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.WATER,this));
            wet=HeldFireWater.wet(level(),flightStart) || hit.getType()!=HitResult.Type.MISS
                && level().getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER);
        }
        if (wet) setItem(extinguish(getItem()));
    }

    @Override protected final void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel world) || isRemoved()) return;
        checkWater(hit.getLocation());
        world.playSound(null,blockPosition(),SoundEvents.SPLASH_POTION_BREAK,SoundSource.BLOCKS,1,1);
        var at=hit.getLocation();
        world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,getItem().getItem()),
            at.x,at.y,at.z,12,.1,.1,.1,.08);
        if (getItem().is(litItem()) && getOwner() instanceof Player player && player.mayBuild()
                && onLitHit(world,hit,player)) {
            // Broadcast once at the impact, even if the same hit ignites a mob and several blocks.
            world.playSound(null,at.x,at.y,at.z,SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,1F,.8F);
        }
        discard();
    }

    protected abstract Item litItem();
    protected abstract boolean onLitHit(ServerLevel world,HitResult hit,Player player);
}
