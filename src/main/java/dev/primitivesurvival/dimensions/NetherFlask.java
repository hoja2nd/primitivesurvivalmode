package dev.primitivesurvival.dimensions;

import dev.primitivesurvival.Embers;
import dev.primitivesurvival.fire.Campfires;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.primitivesurvival.storage.MaterialPouch;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.*;

public final class NetherFlask extends ThrowableItemProjectile {
    public static Item BOTTLE, LIT;
    public static EntityType<NetherFlask> TYPE;
    public static Block FLAME;
    public static final int FLAME_TICKS = 10;

    public static void initialize() {
        var id = Identifier.parse("primitive_survival:nether_flask");
        BOTTLE = register(id);
        LIT = register(Identifier.parse("primitive_survival:lit_nether_flask"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.<NetherFlask>of(
            NetherFlask::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(6).updateInterval(2)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
        var flame = Identifier.parse("primitive_survival:portal_flame");
        FLAME = Registry.register(BuiltInRegistries.BLOCK,flame,new Block(BlockBehaviour.Properties.of()
            .setId(ResourceKey.create(Registries.BLOCK,flame)).noCollision().noOcclusion().noLootTable()
            .lightLevel(s -> 10).replaceable()) {
            @Override protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
                world.removeBlock(pos,false);
                // Revalidate after the flash. A dismantled frame must never open.
                if (attached(world,pos)) PortalShape.findEmptyPortalShape(world,pos,Direction.Axis.X)
                    .ifPresent(shape -> shape.createPortalBlocks(world));
            }
        });
    }

    private static Item register(Identifier id) {
        return Registry.register(BuiltInRegistries.ITEM,id,new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1)
            .rarity(Rarity.EPIC)
            .component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true)) {
            @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
                var stack = player.getItemInHand(hand);
                if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
                var source = stack.is(BOTTLE) ? Campfires.ignitionSource(player,hand) : ItemStack.EMPTY;
                if (!source.isEmpty()) {
                    light(server,player,hand);
                    if (Embers.is(source)) {
                        source.consume(1,player);
                        player.getInventory().setChanged();
                        if (player instanceof ServerPlayer owner) MaterialPouch.get(owner).setChanged();
                    }
                    player.inventoryMenu.broadcastChanges();
                } else {
                    Projectile.spawnProjectileFromRotation(NetherFlask::new,server,stack,player,-10,.85F,1F);
                    server.playSound(null,player.blockPosition(),SoundEvents.SPLASH_POTION_THROW,SoundSource.PLAYERS,.55F,1F);
                    stack.consume(1,player);
                }
                return InteractionResult.SUCCESS;
            }
        });
    }

    public static void light(ServerLevel world,Player player,InteractionHand hand) {
        player.setItemInHand(hand,player.getItemInHand(hand).transmuteCopy(LIT));
        world.playSound(null,player.blockPosition(),SoundEvents.FIRECHARGE_USE,SoundSource.PLAYERS,1,1);
    }

    public NetherFlask(EntityType<? extends NetherFlask> type,Level level) {super(type,level);}
    public NetherFlask(ServerLevel level,LivingEntity owner,ItemStack stack) {super(TYPE,owner,level,stack);}
    @Override protected Item getDefaultItem(){return BOTTLE;}

    @Override protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel world) || isRemoved()) return;
        world.playSound(null,blockPosition(),SoundEvents.SPLASH_POTION_BREAK,SoundSource.BLOCKS,1,1);
        var at = hit.getLocation();
        world.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM,getItem().getItem()),
            at.x,at.y,at.z,12,.1,.1,.1,.08);
        if (hit instanceof BlockHitResult block && getItem().is(LIT) && getOwner() instanceof Player player
            && player.mayBuild() && world.mayInteract(player,block.getBlockPos())) ignite(world,block,player);
        discard();
    }

    private static boolean attached(ServerLevel world,BlockPos pos) {
        for (var face : Direction.values())
            if (PortalShape.FRAME.test(world.getBlockState(pos.relative(face)))) return true;
        return false;
    }

    private static void ignite(ServerLevel world,BlockHitResult hit,Player player) {
        if (world.dimension()!=Level.OVERWORLD && world.dimension()!=Level.NETHER) return;
        var frame = hit.getBlockPos();
        if (!PortalShape.FRAME.test(world.getBlockState(frame))) return;
        var pos = frame.relative(hit.getDirection());
        // A front-on hit on the rim should catch on the inside edge.
        for (var face : Direction.values()) {
            var inside = frame.relative(face);
            if (world.isEmptyBlock(inside) && PortalShape.findEmptyPortalShape(world,inside,Direction.Axis.X).isPresent()) {
                pos = inside;
                break;
            }
        }
        if (!world.isEmptyBlock(pos) || !world.mayInteract(player,pos)) return;
        if (world.setBlock(pos,FLAME.defaultBlockState(),3)) {
            world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,pos.getX()+.5,pos.getY()+.4,pos.getZ()+.5,14,.2,.2,.2,.02);
            world.scheduleTick(pos,FLAME,FLAME_TICKS);
        }
    }
}
