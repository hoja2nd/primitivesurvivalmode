package dev.primitivesurvival.metallurgy;

import net.minecraft.core.particles.ParticleTypes;
import dev.primitivesurvival.furnace.NetherHeat;
import dev.primitivesurvival.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public final class Facilities {
    // The first three registry IDs remain readable for old saves only.
    public static final String[] STATIONS = {"charcoal_kiln", "bloomery", "forge", "small_hearth", "large_hearth"};
    public static final int SMALL = 3, LARGE = 4;
    public static final FacilityBlock[] BLOCKS = new FacilityBlock[5];
    public static BlockEntityType<FacilityBlockEntity> TYPE;
    public static void initialize() {
        for(int i = 0; i < BLOCKS.length; i++) {
            var id = Identifier.parse("primitive_survival:" + STATIONS[i]);
            BLOCKS[i] = Registry.register(BuiltInRegistries.BLOCK, id, new FacilityBlock(i,BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE)
                .setId(ResourceKey.create(Registries.BLOCK,id)).strength(3).lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 12 : 0)));
            Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(BLOCKS[i],new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));
        }
        TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,Identifier.parse("primitive_survival:facility"),
            FabricBlockEntityTypeBuilder.create(FacilityBlockEntity::new,BLOCKS).build());
    }
    public static final class FacilityBlock extends BaseEntityBlock {
        public final int station;
        public FacilityBlock(int station,BlockBehaviour.Properties properties) {
            super(properties); this.station = station; registerDefaultState(stateDefinition.any().setValue(NetherHeat.SOUL,false).setValue(BlockStateProperties.LIT,false).setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(BlockStateProperties.LIT,BlockStateProperties.HORIZONTAL_FACING,NetherHeat.SOUL); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,context.getHorizontalDirection().getOpposite());
        }
        @Override protected BlockState rotate(BlockState state,Rotation rotation) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        @Override protected BlockState mirror(BlockState state,Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new FacilityBlockEntity(pos,state); }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level world,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
            // Let BlockItem perform real placement instead of opening the hearth's empty-hand menu.
            for(var held:new ItemStack[]{player.getMainHandItem(),player.getOffhandItem()})
                if(held.getItem() instanceof BlockItem item&&(item.getBlock()==Distiller.BLOCK||item.getBlock()==dev.primitivesurvival.brewing.Brewing.STILL||item.getBlock()==dev.primitivesurvival.brewing.Brewing.VAT))return InteractionResult.PASS;
            return super.useItemOn(stack,state,world,pos,player,hand,hit);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
            // Vanilla would swing the hand that opened the block, even when the other hand lit it.
            if ((station == SMALL || station == LARGE) && !state.getValue(BlockStateProperties.LIT)
                    && dev.primitivesurvival.fire.Torches.ignition(player.getOffhandItem(), dev.primitivesurvival.fire.LightingClock.now())) {
                if (world.isClientSide()) return InteractionResult.CONSUME;
                if (dev.primitivesurvival.fire.FireTransfer.use(player, world, InteractionHand.OFF_HAND, hit).consumesAction()) {
                    player.swing(InteractionHand.OFF_HAND, player.getOffhandItem().getInteractAnimation(), true);
                    return InteractionResult.CONSUME;
                }
            }
            if (!world.isClientSide() && world.getBlockEntity(pos) instanceof FacilityBlockEntity facility)
                player.openMenu(facility);
            return InteractionResult.SUCCESS;
        }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world,BlockState state,BlockEntityType<T> type) {
            return world.isClientSide() ? null : createTickerHelper(type,TYPE,FacilityBlockEntity::tick);
        }
        @Override public void animateTick(BlockState state,Level world,BlockPos pos,net.minecraft.util.RandomSource random){
            if(!state.getValue(BlockStateProperties.LIT))return;
            if(station!=SMALL && station!=LARGE){
                var above=world.getBlockState(pos.above());
                if(!above.is(Distiller.BLOCK) && !above.is(dev.primitivesurvival.brewing.Brewing.STILL))
                    world.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,pos.getX()+.5,pos.getY()+1.02,pos.getZ()+.5,0,.035,0);
                return;
            }
            boolean small=station==SMALL;
            if(random.nextInt(small?2:3)==0)return;
            var facing=state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            // Keep particle centers inside the lit opening, just in front of the block face.
            // Texture coordinates: small x=4..11, y=9..13; large x=5..10, y=8..12.
            double across=(random.nextDouble()-.5)*(small?4:3)/16.0;
            double x=pos.getX()+.5+facing.getStepX()*.52+facing.getStepZ()*across;
            double z=pos.getZ()+.5+facing.getStepZ()*.52-facing.getStepX()*across;
            double y=pos.getY()+((small?4.0:4.75)+random.nextDouble())/16.0;
            world.addParticle(ParticleTypes.SMOKE,x,y,z,0,0,0);
            world.addParticle(state.getValue(NetherHeat.SOUL)?ParticleTypes.SOUL_FIRE_FLAME:ParticleTypes.FLAME,x,y,z,0,0,0);
        }
    }
}
