package dev.primitivesurvival.fire;

import net.minecraft.core.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.*;

public final class FireBottle extends ThrownBottle {
    public static Item BOTTLE,LIT;
    public static EntityType<FireBottle> TYPE;
    private static final DustParticleOptions SPARK = new DustParticleOptions(0xff321c,1.25F);

    public static void initialize() {
        var id=Identifier.parse("primitive_survival:fire_bottle");
        BOTTLE=register(id,new Item.Properties(),()->LIT,FireBottle::new);
        LIT=register(Identifier.parse("primitive_survival:lit_fire_bottle"),new Item.Properties(),null,FireBottle::new);
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.<FireBottle>of(
            FireBottle::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(6).updateInterval(2)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
    }

    public FireBottle(EntityType<? extends FireBottle> type,Level level) {super(type,level);}
    public FireBottle(ServerLevel level,LivingEntity owner,ItemStack stack) {super(TYPE,owner,level,stack);}
    @Override protected Item getDefaultItem(){return BOTTLE;}
    @Override protected Item litItem(){return LIT;}

    @Override protected void onLitHit(ServerLevel world,HitResult hit,Player player) {
        BlockPos center;
        if (hit instanceof BlockHitResult block) {
            if (!world.mayInteract(player,block.getBlockPos())) return;
            center=block.getBlockPos().relative(block.getDirection());
        } else if (hit instanceof EntityHitResult entity) {
            var target=entity.getEntity();
            if (target instanceof Player other && !player.canHarmPlayer(other)) return;
            center=target.blockPosition();
        } else return;
        if (!world.mayInteract(player,center) || !world.getFluidState(center).isEmpty()) return;
        if (hit instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity target
                && !target.fireImmune() && !target.isInWaterOrRain()) target.igniteForSeconds(4);
        var at=hit.getLocation();
        world.sendParticles(SPARK,at.x,at.y,at.z,24,.35,.3,.35,.04);
        // Only seed visible, supported cells. Vanilla owns subsequent spread and expiry.
        int radius=world.getGameRules().get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER)==0 ? 0 : 1;
        for (int x=-radius;x<=radius;x++) for (int z=-radius;z<=radius;z++) {
            var pos=center.offset(x,0,z);
            if (!world.hasChunkAt(pos) || !world.isEmptyBlock(pos)) continue;
            if (world.isEmptyBlock(pos.below())) pos=pos.below();
            if (!world.mayInteract(player,pos) || !world.getBlockState(pos.below()).isFaceSturdy(world,pos.below(),Direction.UP)) continue;
            if (!pos.equals(center) && world.clip(new ClipContext(Vec3.atCenterOf(center),Vec3.atCenterOf(pos),
                    ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player)).getType()!=HitResult.Type.MISS) continue;
            if (world.setBlockAndUpdate(pos,Blocks.FIRE.defaultBlockState()))
                world.sendParticles(SPARK,pos.getX()+.5,pos.getY()+.4,pos.getZ()+.5,5,.2,.25,.2,.02);
        }
    }
}
