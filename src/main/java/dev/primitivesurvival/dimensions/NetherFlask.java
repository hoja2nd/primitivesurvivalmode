package dev.primitivesurvival.dimensions;

import dev.primitivesurvival.fire.ThrownBottle;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.*;

public final class NetherFlask extends ThrownBottle {
    public static Item BOTTLE, LIT;
    public static EntityType<NetherFlask> TYPE;
    public static Block FLAME;
    public static final int FLAME_TICKS = 10;

    public static void initialize() {
        var id = Identifier.parse("primitive_survival:nether_flask");
        BOTTLE = register(id,finish(),false,()->LIT,NetherFlask::new);
        LIT = register(Identifier.parse("primitive_survival:lit_nether_flask"),finish(),true,()->BOTTLE,NetherFlask::new);
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.<NetherFlask>of(
            NetherFlask::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(6).updateInterval(2)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
        var flame = Identifier.parse("primitive_survival:portal_flame");
        FLAME = Registry.register(BuiltInRegistries.BLOCK,flame,new PortalFlame(BlockBehaviour.Properties.of()
            .setId(ResourceKey.create(Registries.BLOCK,flame)).noCollision().noOcclusion().noLootTable()
            .lightLevel(s -> 10).replaceable()));
    }

    private static Item.Properties finish() {
        return new Item.Properties().rarity(Rarity.EPIC)
            .component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true);
    }

    public NetherFlask(EntityType<? extends NetherFlask> type,Level level) {super(type,level);}
    public NetherFlask(ServerLevel level,LivingEntity owner,ItemStack stack) {super(TYPE,owner,level,stack);}
    @Override protected Item getDefaultItem(){return BOTTLE;}
    @Override protected Item litItem(){return LIT;}

    @Override protected boolean onLitHit(ServerLevel world,HitResult hit,Player player) {
        if (dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(world)) return false;
        if (!(hit instanceof BlockHitResult block) || (world.dimension()!=Level.OVERWORLD && world.dimension()!=Level.NETHER)) return false;
        var frame=block.getBlockPos();
        if (!world.mayInteract(player,frame) || !PortalShape.FRAME.test(world.getBlockState(frame))) return false;
        var pos=frame.relative(block.getDirection());
        if (!world.isEmptyBlock(pos) || !world.mayInteract(player,pos)) return false;
        var inside=interior(world,frame);
        if (inside!=null && !world.mayInteract(player,inside)) return false;
        // The attachment points back at the struck block, never at a different side of the frame.
        var face=block.getDirection().getOpposite();
        var state=FLAME.defaultBlockState().setValue(BlockStateProperties.FACING,face);
        if (world.setBlock(pos,state,3)) {
            var at=Vec3.atCenterOf(pos).relative(face,.4);
            world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,at.x,at.y,at.z,14,
                face.getStepX()==0?.2:.025,face.getStepY()==0?.2:.025,face.getStepZ()==0?.2:.025,.02);
            world.scheduleTick(pos,FLAME,FLAME_TICKS);
            return true;
        }
        return false;
    }

    private static BlockPos interior(ServerLevel world,BlockPos frame) {
        for (var face:Direction.values()) {
            var inside=frame.relative(face);
            if (world.isEmptyBlock(inside) && PortalShape.findEmptyPortalShape(world,inside,Direction.Axis.X).isPresent())
                return inside;
        }
        return null;
    }

    private static final class PortalFlame extends Block {
        private PortalFlame(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.FACING,Direction.DOWN));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(BlockStateProperties.FACING);
        }

        @Override protected void tick(BlockState state,ServerLevel world,BlockPos pos,RandomSource random) {
            var frame=pos.relative(state.getValue(BlockStateProperties.FACING));
            world.removeBlock(pos,false);
            if (!PortalShape.FRAME.test(world.getBlockState(frame))) return;
            // A hit on the outside still opens the valid interior, after the visible flash.
            var inside=interior(world,frame);
            if (inside!=null) PortalShape.findEmptyPortalShape(world,inside,Direction.Axis.X)
                .ifPresent(portal->portal.createPortalBlocks(world));
        }
    }
}
