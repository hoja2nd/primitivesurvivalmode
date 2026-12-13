package dev.primitivesurvival.fire;

import com.google.gson.JsonObject;
import dev.primitivesurvival.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Reusable resin dish and rope wick beneath a protective glass bottle. No fluid simulation. */
public final class Lanterns {
    public static Block BLOCK;
    public static Item ITEM;
    public static Block STONE_BLOCK;
    public static Item STONE_ITEM;
    public static final float STONE_SCALE=.8F,STONE_WICK_X=.5F,STONE_WICK_Y=.24F,STONE_WICK_Z=.355F;
    public static BlockEntityType<LanternEntity> TYPE;
    public static final BooleanProperty LIT=BlockStateProperties.LIT;
    public static final BooleanProperty FUELED=BooleanProperty.create("fueled");
    private static Identifier id(String name){return Identifier.parse("primitive_survival:"+name);}
    public static boolean is(ItemStack stack){return ITEM!=null&&(stack.is(ITEM)||STONE_ITEM!=null&&stack.is(STONE_ITEM));}
    public static long remaining(ItemStack stack,long now){
        return is(stack)?Math.clamp(stack.has(ModComponents.LANTERN_DEADLINE)?stack.get(ModComponents.LANTERN_DEADLINE)-now:stack.getOrDefault(ModComponents.LANTERN_FUEL,0L),0,LightingRules.lanternLifetime()):0;
    }
    public static boolean burning(ItemStack stack,long now){return is(stack)&&stack.has(ModComponents.LANTERN_DEADLINE)&&remaining(stack,now)>0;}
    public static int percent(ItemStack stack,long now){return (int)(remaining(stack,now)*100/LightingRules.lanternLifetime());}
    public static void tick(ItemStack stack,long now){
        if(!is(stack))return;
        long left=remaining(stack,now);
        if(left==0){stack.set(ModComponents.LANTERN_FUEL,0L);stack.remove(ModComponents.LANTERN_DEADLINE);}
        stack.set(DataComponents.ITEM_MODEL,id((stack.is(STONE_ITEM)?"stone_lamp":"bronze_lantern")+(burning(stack,now)?"_lit":stack.is(STONE_ITEM)&&left>0?"_filled":"")));
    }
    public static ItemStack refill(ItemStack source,long now){
        var stack=source.copyWithCount(1);boolean lit=burning(stack,now);
        stack.set(ModComponents.LANTERN_FUEL,LightingRules.lanternLifetime());
        if(lit)stack.set(ModComponents.LANTERN_DEADLINE,now+LightingRules.lanternLifetime());else stack.remove(ModComponents.LANTERN_DEADLINE);
        tick(stack,now);return stack;
    }
    public static ItemStack ignite(ItemStack source,long now){
        var stack=source.copyWithCount(1);long left=remaining(stack,now);
        if(left>0&&!burning(stack,now))stack.set(ModComponents.LANTERN_DEADLINE,now+left);
        tick(stack,now);return stack;
    }
    public static ItemStack extinguish(ItemStack source,long now){
        var stack=source.copy();extinguishInPlace(stack,now);return stack;
    }
    static void extinguishInPlace(ItemStack stack, long now) {
        stack.set(ModComponents.LANTERN_FUEL,remaining(stack,now));
        stack.remove(ModComponents.LANTERN_DEADLINE);
        tick(stack,now);
    }
    public static boolean validMaterial(JsonObject row,ItemStack stack){
        if(!is(stack)||!row.has("operation"))return true;
        long now=dev.primitivesurvival.fire.LightingClock.now();
        return switch(row.get("operation").getAsString()){
            case "lantern_refuel" -> remaining(stack,now)<LightingRules.lanternLifetime();
            case "lantern_ignite" -> remaining(stack,now)>0&&!burning(stack,now);
            default -> true;
        };
    }
    public static ItemStack output(JsonObject row,Container grid){
        if(!row.has("operation"))return ItemStack.EMPTY;
        String operation=row.get("operation").getAsString();if(!operation.startsWith("lantern_"))return ItemStack.EMPTY;
        String target=row.getAsJsonObject("result").get("item").getAsString();for(int i=0;i<grid.getContainerSize();i++)if(is(grid.getItem(i))&&BuiltInRegistries.ITEM.getKey(grid.getItem(i).getItem()).toString().equals(target))return operation.equals("lantern_refuel")?refill(grid.getItem(i),dev.primitivesurvival.fire.LightingClock.now()):ignite(grid.getItem(i),dev.primitivesurvival.fire.LightingClock.now());
        return ItemStack.EMPTY;
    }
    private static boolean ignition(ItemStack source){return Campfires.ignition(source);}
    public static void initialize(){
        var key=id("bronze_lantern");
        BLOCK=Registry.register(BuiltInRegistries.BLOCK,key,new Lantern(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).strength(.05F,3.5F).setId(ResourceKey.create(Registries.BLOCK,key)).lightLevel(state->state.getValue(LIT)?LightingRules.lanternLight():0)));
        ITEM=Registry.register(BuiltInRegistries.ITEM,key,new LanternItem(BLOCK,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,key)).stacksTo(1).component(ModComponents.LANTERN_FUEL,0L).useBlockDescriptionPrefix()));
        var stone=id("stone_lamp");
        STONE_BLOCK=Registry.register(BuiltInRegistries.BLOCK,stone,new StoneLantern(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).strength(.05F,3.5F).setId(ResourceKey.create(Registries.BLOCK,stone)).sound(SoundType.STONE).lightLevel(state->state.getValue(LIT)?LightingRules.lanternLight():0)));
        STONE_ITEM=Registry.register(BuiltInRegistries.ITEM,stone,new LanternItem(STONE_BLOCK,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,stone)).stacksTo(1).component(ModComponents.LANTERN_FUEL,0L).useBlockDescriptionPrefix()));
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,key,FabricBlockEntityTypeBuilder.create(LanternEntity::new,BLOCK,STONE_BLOCK).build());
    }
    public static final class LanternItem extends BlockItem {
        LanternItem(Block block,Item.Properties properties){super(block,properties);}
        @Override public InteractionResult useOn(UseOnContext context){
            return super.useOn(context);
        }
        @Override public boolean isBarVisible(ItemStack stack){return true;}
        @Override public int getBarWidth(ItemStack stack){return (int)Math.round(13.0*remaining(stack,dev.primitivesurvival.fire.LightingClock.now())/LightingRules.lanternLifetime());}
        @Override public int getBarColor(ItemStack stack){return Mth.hsvToRgb((float)remaining(stack,dev.primitivesurvival.fire.LightingClock.now())/LightingRules.lanternLifetime()/3,1,1);}
        @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> tips,TooltipFlag flag){
            long now=dev.primitivesurvival.fire.LightingClock.now(),seconds=remaining(stack,now)/1000;
            tips.accept(Component.translatable("primitive.lantern.fuel",percent(stack,now),seconds/60,seconds%60));
        }
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            var stack=player.getItemInHand(hand);var source=player.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
            if(remaining(stack,dev.primitivesurvival.fire.LightingClock.now())==0||burning(stack,dev.primitivesurvival.fire.LightingClock.now())||!ignition(source))return InteractionResult.PASS;
            if(!level.isClientSide()){player.setItemInHand(hand,ignite(stack,dev.primitivesurvival.fire.LightingClock.now()));if(Embers.is(source))source.consume(1,player);}
            return InteractionResult.SUCCESS;
        }
    }
    public static class Lantern extends LanternBlock implements EntityBlock {
        Lantern(BlockBehaviour.Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(LIT,false));}
        @Override protected float getDestroyProgress(BlockState state,net.minecraft.world.entity.player.Player player,BlockGetter level,BlockPos pos){return dev.primitivesurvival.world.SurfaceResources.STONE.defaultBlockState().getDestroyProgress(player,level,pos);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(LIT);}
        @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return state.is(STONE_BLOCK)?Block.box(3.2,0,3.2,12.8,4,12.8):Block.box(3,state.getValue(HANGING)?1:0,3,13,state.getValue(HANGING)?16:15,13);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext context){var state=super.getStateForPlacement(context);if(state==null||state.is(STONE_BLOCK)&&state.getValue(HANGING))return null;state=state.setValue(LIT,!state.getValue(WATERLOGGED)&&burning(context.getItemInHand(),dev.primitivesurvival.fire.LightingClock.now()));return state.hasProperty(FUELED)?state.setValue(FUELED,remaining(context.getItemInHand(),dev.primitivesurvival.fire.LightingClock.now())>0):state;}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new LanternEntity(pos,state);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide()||type!=TYPE?null:(world,pos,current,be)->((LanternEntity)be).updateLight();}
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){if(level.getBlockEntity(pos) instanceof LanternEntity be){be.fuel=remaining(stack,dev.primitivesurvival.fire.LightingClock.now());be.deadline=stack.getOrDefault(ModComponents.LANTERN_DEADLINE,0L);be.setChanged();be.updateLight();}}
        @Override protected InteractionResult useItemOn(ItemStack source,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
            if(!(level.getBlockEntity(pos) instanceof LanternEntity be))return InteractionResult.PASS;
            var before=be.stack();long now=dev.primitivesurvival.fire.LightingClock.now();ItemStack after;
            if(lightingFuel(source)&&remaining(before,now)<LightingRules.lanternLifetime())after=refill(before,now);
            else if(!state.getValue(WATERLOGGED)&&ignition(source)&&remaining(before,now)>0&&!burning(before,now))after=ignite(before,now);
            else return InteractionResult.PASS;
            if(!level.isClientSide()){be.set(after);if(!burning(before,now)&&burning(after,now))level.playSound(null,pos,net.minecraft.sounds.SoundEvents.FIRECHARGE_USE,net.minecraft.sounds.SoundSource.BLOCKS,1,1);if(lightingFuel(source)||Embers.is(source))source.consume(1,player);}
            return InteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
            if(!level.isClientSide()&&level.getBlockEntity(pos) instanceof LanternEntity be){var stack=be.stack();long now=dev.primitivesurvival.fire.LightingClock.now(),seconds=remaining(stack,now)/1000;player.sendOverlayMessage(Component.translatable("primitive.lantern.fuel",percent(stack,now),seconds/60,seconds%60));}
            return InteractionResult.SUCCESS;
        }
        @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
            if(!state.getValue(LIT)||state.getValue(WATERLOGGED))return;
            if(state.is(STONE_BLOCK))return;
            // The shared wick renderer supplies the flame; a second drifting FLAME would detach from it.
            double y=pos.getY()+(state.getValue(HANGING)?5.2:4.2)/16+.3;
            if(random.nextInt(3)==0)level.addParticle(ParticleTypes.SMOKE,pos.getX()+.5,y+.1,pos.getZ()+.5,0,.01,0);
        }
    }
    private static final class StoneLantern extends Lantern {
        StoneLantern(BlockBehaviour.Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(FUELED,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(FUELED);}
    }
    public static final class LanternEntity extends BlockEntity {
        public long fuel,deadline;
        public LanternEntity(BlockPos pos,BlockState state){super(TYPE,pos,state);}
        public ItemStack stack(){var stack=new ItemStack(getBlockState().is(STONE_BLOCK)?STONE_ITEM:ITEM);stack.set(ModComponents.LANTERN_FUEL,fuel);if(deadline>0)stack.set(ModComponents.LANTERN_DEADLINE,deadline);tick(stack,dev.primitivesurvival.fire.LightingClock.now());return stack;}
        public void set(ItemStack stack){fuel=remaining(stack,dev.primitivesurvival.fire.LightingClock.now());deadline=stack.getOrDefault(ModComponents.LANTERN_DEADLINE,0L);setChanged();updateLight();}
        public void updateLight(){
            if(!(level instanceof ServerLevel))return;
            if(deadline>0&&getBlockState().getValue(BlockStateProperties.WATERLOGGED)){fuel=remaining(stack(),dev.primitivesurvival.fire.LightingClock.now());deadline=0;setChanged();}
            if(deadline>0&&deadline<=dev.primitivesurvival.fire.LightingClock.now()){fuel=0;deadline=0;setChanged();}
            boolean lit=deadline>dev.primitivesurvival.fire.LightingClock.now();
            var state=getBlockState().setValue(LIT,lit);if(state.hasProperty(FUELED))state=state.setValue(FUELED,lit||fuel>0);if(!state.equals(getBlockState()))level.setBlock(worldPosition,state,3);
        }
        @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);out.putLong("FuelMillis",fuel);out.putLong("DeadlineMillis",deadline);}
        @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);fuel=Math.clamp(in.getLongOr("FuelMillis",0),0,LightingRules.lanternLifetime());deadline=Math.max(0,in.getLongOr("DeadlineMillis",0));}
        @Override protected void applyImplicitComponents(DataComponentGetter components){super.applyImplicitComponents(components);fuel=Math.clamp(components.getOrDefault(ModComponents.LANTERN_FUEL,0L),0,LightingRules.lanternLifetime());deadline=components.getOrDefault(ModComponents.LANTERN_DEADLINE,0L);}
        @Override protected void collectImplicitComponents(DataComponentMap.Builder components){super.collectImplicitComponents(components);var stack=stack();components.set(ModComponents.LANTERN_FUEL,stack.getOrDefault(ModComponents.LANTERN_FUEL,0L));if(stack.has(ModComponents.LANTERN_DEADLINE))components.set(ModComponents.LANTERN_DEADLINE,stack.get(ModComponents.LANTERN_DEADLINE));components.set(DataComponents.ITEM_MODEL,stack.get(DataComponents.ITEM_MODEL));}
    }
    public static boolean lightingFuel(ItemStack stack){return stack.is(net.minecraft.tags.TagKey.create(Registries.ITEM,Identifier.parse("primitive_survival:lighting_fuels")));}
}
