package dev.primitivesurvival.fire;
import dev.primitivesurvival.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.*;

/** Burn time uses the persisted lighting play clock; offline and paused worlds consume no fuel. */
public final class Torches {
    public static final long LIFETIME_MILLIS=LightingRules.torchLifetime();
    public static final int DURABILITY=24000;
    public static final long FADE_MILLIS=40000;
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty STAGE=net.minecraft.world.level.block.state.properties.IntegerProperty.create("burn_stage",0,11);
    public static Block STANDING,WALL;
    public static Item ITEM;
    public static BlockEntityType<TorchEntity> TYPE;
    private static final Map<ServerLevel,Set<Container>> CONTAINERS=new ConcurrentHashMap<>();
    private static Identifier id(String name){return Identifier.parse("primitive_survival:"+name);}
    public static boolean is(ItemStack stack){return ITEM!=null&&stack.is(ITEM);}
    public static void start(ItemStack stack){if(is(stack)&&!stack.has(ModComponents.TORCH_DEADLINE)){stack.set(ModComponents.TORCH_DEADLINE,dev.primitivesurvival.fire.LightingClock.now()+stack.getOrDefault(ModComponents.TORCH_FUEL,LIFETIME_MILLIS));stack.remove(ModComponents.TORCH_FUEL);}}
    public static boolean expired(long deadline,long now){return now-deadline>=FADE_MILLIS;}
    public static float flame(long deadline,long now){return (float)Math.clamp(1-(now-deadline)/(double)FADE_MILLIS,0,1);}
    // Retain saved stage11 for compatibility, now an expired, unlit state.
    public static int stage(long deadline,long now){long age=now-deadline;return age<=0?0:age>=FADE_MILLIS?11:1+(int)(age*10/FADE_MILLIS);}
    public static int light(long deadline,long now){if(expired(deadline,now))return 0;return Math.max(1,Math.round(LightingRules.torchLight()*flame(deadline,now)));}
    public static boolean ignition(ItemStack stack,long now){return is(stack)&&!expired(stack.getOrDefault(ModComponents.TORCH_DEADLINE,Long.MAX_VALUE),now);}
    public static boolean needsTick(ItemStack stack){
        return is(stack)||Lanterns.is(stack)||ThrownBottle.isLit(stack);
    }
    public static ItemStack tick(ItemStack stack,long now){
        if(ThrownBottle.isLit(stack))return ThrownBottle.tickFlame(stack,now);
        if(Lanterns.is(stack)){Lanterns.tick(stack,now);return stack;}
        if(!is(stack))return stack;start(stack);long left=stack.get(ModComponents.TORCH_DEADLINE)-now;
        if(expired(stack.get(ModComponents.TORCH_DEADLINE),now))return new ItemStack(ModItems.KINDLING,stack.getCount());
        stack.setDamageValue((int)Math.min(DURABILITY-2,Math.max(0,(LIFETIME_MILLIS-left)*DURABILITY/LIFETIME_MILLIS)));return stack;
    }
    private static void container(Container contents,long now){
        container(contents,now,false);
    }
    private static void container(Container contents,long now,boolean creative){
        for(int i=0;i<contents.getContainerSize();i++){
            var before=contents.getItem(i);
            if(!needsTick(before)||creative&&is(before))continue;
            var after=tick(before,now);
            if(after!=before)contents.setItem(i,after);
            else if(ThrownBottle.isLit(before))continue;
            contents.setChanged();
        }
    }
    public static void initialize(){
        STANDING=Registry.register(BuiltInRegistries.BLOCK,id("torch"),new Standing(BlockBehaviour.Properties.ofFullCopy(Blocks.TORCH).lightLevel(Torches::blockLight).setId(ResourceKey.create(Registries.BLOCK,id("torch"))).overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE,id("blocks/torch"))))));
        WALL=Registry.register(BuiltInRegistries.BLOCK,id("wall_torch"),new Wall(BlockBehaviour.Properties.ofFullCopy(Blocks.WALL_TORCH).lightLevel(Torches::blockLight).setId(ResourceKey.create(Registries.BLOCK,id("wall_torch"))).overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE,id("blocks/wall_torch"))))));
        ITEM=Registry.register(BuiltInRegistries.ITEM,id("torch"),new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id("torch"))).durability(DURABILITY).stacksTo(1)));
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player,world,hand,hit)->{
            var stack=player.getItemInHand(hand);
            var target=world.getBlockState(hit.getBlockPos()).getBlock();return stack.getItem() instanceof BlockItem block&&block.getBlock() instanceof TorchBlock&&target!=Lanterns.BLOCK&&target!=Lanterns.STONE_BLOCK&&target!=net.minecraft.world.level.block.Blocks.CAMPFIRE?InteractionResult.FAIL:InteractionResult.PASS;
        });
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id("torch"),FabricBlockEntityTypeBuilder.create(TorchEntity::new,STANDING,WALL).build());
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be,world)->{if(be instanceof Container c)CONTAINERS.computeIfAbsent(world,k->ConcurrentHashMap.newKeySet()).add(c);});
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((be,world)->{var set=CONTAINERS.get(world);if(set!=null)set.remove(be);});
        ServerLifecycleEvents.SERVER_STOPPED.register(server->CONTAINERS.clear());
        ServerTickEvents.END_SERVER_TICK.register(server->{
            long now=dev.primitivesurvival.fire.LightingClock.now();
            CONTAINERS.forEach((world,containers)->new ArrayList<>(containers).forEach(c->{if(c instanceof RandomizableContainer loot&&loot.getLootTable()!=null)return;container(c,now);}));
            for(var player:server.getPlayerList().getPlayers()){
                // Native creative clicks move stacks locally and publish changed slots without a
                // transaction acknowledgement. Server timer writes can restore the pre-click slot
                // while the cursor retains its copy. Leave creative torch components stable;
                // ordinary play starts/resumes the same finite timer on the next server tick.
                boolean creative=player.hasInfiniteMaterials();
                if(player.isUnderWater())for(var hand:net.minecraft.world.InteractionHand.values()){
                    var held=player.getItemInHand(hand);
                    if(ThrownBottle.isLit(held))player.setItemInHand(hand,ThrownBottle.extinguish(held));
                }
                container(player.getInventory(),now,creative);container(dev.primitivesurvival.storage.MaterialPouch.get(player),now,creative);container(player.inventoryMenu.getCraftSlots(),now,creative);
                for(var slot:player.containerMenu.slots){var before=slot.getItem();if(needsTick(before)&&!(creative&&is(before))){var after=tick(before,now);if(after!=before)slot.set(after);}}
                var carried=player.containerMenu.getCarried();if(!(creative&&is(carried)))player.containerMenu.setCarried(tick(carried,now));player.containerMenu.broadcastChanges();
            }
        });
    }
    private static int blockLight(BlockState state){int stage=state.getValue(STAGE);return stage==0?LightingRules.torchLight():stage==11?0:Math.max(1,Math.round(LightingRules.torchLight()*(1-(stage-1)/10F)));}
    public static final class Standing extends TorchBlock implements EntityBlock {
        Standing(BlockBehaviour.Properties p){super(ParticleTypes.FLAME,p);registerDefaultState(defaultBlockState().setValue(STAGE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(STAGE);}
        @Override public void animateTick(BlockState state,Level world,BlockPos pos,net.minecraft.util.RandomSource random){if(state.getValue(STAGE)==0)super.animateTick(state,world,pos,random);}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new TorchEntity(p,s);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world,BlockState s,BlockEntityType<T> type){return world.isClientSide()||type!=TYPE?null:(w,p,b,e)->TorchEntity.tick(w,p,b,(TorchEntity)e);}
    }
    public static final class Wall extends WallTorchBlock implements EntityBlock {
        Wall(BlockBehaviour.Properties p){super(ParticleTypes.FLAME,p);registerDefaultState(defaultBlockState().setValue(STAGE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(STAGE);}
        @Override public void animateTick(BlockState state,Level world,BlockPos pos,net.minecraft.util.RandomSource random){if(state.getValue(STAGE)==0)super.animateTick(state,world,pos,random);}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new TorchEntity(p,s);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world,BlockState s,BlockEntityType<T> type){return world.isClientSide()||type!=TYPE?null:(w,p,b,e)->TorchEntity.tick(w,p,b,(TorchEntity)e);}
    }
    public static final class TorchEntity extends BlockEntity {
        public long deadline=dev.primitivesurvival.fire.LightingClock.now()+LIFETIME_MILLIS;
        public TorchEntity(BlockPos p,BlockState s){super(TYPE,p,s);}
        @Override protected void saveAdditional(ValueOutput out){out.putLong("DeadlineMillis",deadline);}
        @Override protected void loadAdditional(ValueInput in){deadline=in.getLongOr("DeadlineMillis",dev.primitivesurvival.fire.LightingClock.now()+LIFETIME_MILLIS);}
        @Override protected void applyImplicitComponents(DataComponentGetter components){super.applyImplicitComponents(components);deadline=components.getOrDefault(ModComponents.TORCH_DEADLINE,deadline);}
        @Override protected void collectImplicitComponents(DataComponentMap.Builder components){super.collectImplicitComponents(components);components.set(ModComponents.TORCH_DEADLINE,deadline);}
        @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
        @Override public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
        public static void tick(Level world,BlockPos pos,BlockState state,TorchEntity torch){
            if(!(world instanceof ServerLevel))return;long now=dev.primitivesurvival.fire.LightingClock.now();
            if(expired(torch.deadline,now)){world.removeBlock(pos,false);Block.popResource(world,pos,new ItemStack(ModItems.KINDLING));return;}
            int stage=stage(torch.deadline,now);if(state.getValue(STAGE)!=stage){world.setBlock(pos,state.setValue(STAGE,stage),3);torch.setChanged();world.sendBlockUpdated(pos,state,state.setValue(STAGE,stage),3);}
        }
    }
    public static ItemStack extinguish(ItemStack source,long now){var stack=source.copyWithCount(1).transmuteCopy(ModItems.UNLIT_TORCH);stack.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE,1);stack.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE,DURABILITY);stack.set(ModComponents.TORCH_FUEL,Math.clamp(source.getOrDefault(ModComponents.TORCH_DEADLINE,now+LIFETIME_MILLIS)-now,-FADE_MILLIS+1,LIFETIME_MILLIS));stack.remove(ModComponents.TORCH_DEADLINE);stack.setDamageValue(source.getDamageValue());return stack;}
    public static ItemStack igniteUnlit(ItemStack source,long now){var stack=source.copyWithCount(1).transmuteCopy(ITEM);long left=Math.clamp(source.getOrDefault(ModComponents.TORCH_FUEL,LIFETIME_MILLIS),-FADE_MILLIS+1,LIFETIME_MILLIS);stack.set(ModComponents.TORCH_DEADLINE,now+left);stack.remove(ModComponents.TORCH_FUEL);return tick(stack,now);}
    public static ItemStack output(com.google.gson.JsonObject row,Container grid){if(!row.getAsJsonObject("result").get("item").getAsString().equals("primitive_survival:torch"))return ItemStack.EMPTY;for(int i=0;i<grid.getContainerSize();i++)if(grid.getItem(i).is(ModItems.UNLIT_TORCH)&&grid.getItem(i).has(ModComponents.TORCH_FUEL))return igniteUnlit(grid.getItem(i),LightingClock.now());return ItemStack.EMPTY;}
}
