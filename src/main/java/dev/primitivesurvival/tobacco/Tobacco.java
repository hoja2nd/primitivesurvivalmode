package dev.primitivesurvival.tobacco;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import dev.primitivesurvival.fire.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.*;

/** Server-owned reusable pipe; the saved play clock also covers containers and dropped stacks. */
public final class Tobacco {
    public static Identifier id(String s){return Identifier.parse("primitive_survival:"+s);}
    public static final DataComponentType<PipeFuel> FUEL=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,id("pipe_fuel"),DataComponentType.<PipeFuel>builder().ignoreSwapAnimation().persistent(PipeFuel.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(PipeFuel.CODEC)).build());
    public static final AttachmentType<Integer> INHALED=AttachmentRegistry.create(id("pipe_inhaled"),b->b.initializer(()->0).persistent(Codec.intRange(0,200)));
    public static final AttachmentType<Boolean> LOCK=AttachmentRegistry.create(id("pipe_release_required"),b->b.initializer(()->false).syncWith(ByteBufCodecs.BOOL,AttachmentSyncPredicate.targetOnly()));
    public static final AttachmentType<Long> HIVE_SMOKE=AttachmentRegistry.create(id("tobacco_smoked_hive"),b->b.initializer(()->0L).persistent(Codec.LONG));
    private static final class Calm extends MobEffect {Calm(){super(MobEffectCategory.BENEFICIAL,0xB59B70);}}
    public static final Holder<MobEffect> EFFECT=Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,id("tobacco_focus"),new Calm().addAttributeModifier(Attributes.MOVEMENT_SPEED,id("tobacco_focus"),.05,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final Item LEAF=add("tobacco_leaf",false),DRIED=add("dried_tobacco_leaf",false),POWDER=add("tobacco_powder",false),UNFIRED=add("unfired_clay_pipe",false),PIPE=add("clay_pipe",true),CIGAR=add("cigar",true);
    private static Item add(String name,boolean pipe){var p=new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id(name)));return Registry.register(BuiltInRegistries.ITEM,id(name),pipe?new Pipe(p.stacksTo(name.equals("cigar")?64:1).component(FUEL,PipeFuel.EMPTY).component(DataComponents.USE_EFFECTS,new net.minecraft.world.item.component.UseEffects(false,true,1F))):new Item(p));}
    private record Session(ItemStack stack){}
    private static final Map<ServerPlayer,Session> ACTIVE=new IdentityHashMap<>();
    private static final Map<ServerPlayer,Integer> EXHALE=new IdentityHashMap<>();
    public static long now(){return LightingClock.now()/50;}
    public static boolean is(ItemStack s){return s.is(PIPE)||s.is(CIGAR);}
    public static int capacity(ItemStack s){return Cigars.is(s)?Cigars.FULL:PipeFuel.FULL;}
    public static PipeFuel fuel(ItemStack s){return s.getOrDefault(FUEL,PipeFuel.EMPTY);}
    public static boolean lit(ItemStack s){return is(s)&&fuel(s).lit()&&fuel(s).remaining(now())>0;}
    public static boolean inhaling(LivingEntity e){return e.isUsingItem()&&is(e.getUseItem());}
    public static int light(ItemStack s){return lit(s)||Cigars.is(s)&&s.has(Cigars.DISCARD)?3:0;}
    public static int light(LivingEntity e,ItemStack s){return light(s)>0?inhaling(e)&&e.getItemInHand(e.getUsedItemHand())==s?6:3:0;}
    public static void update(ItemStack s,int extra){if(!is(s)||Cigars.update(s,extra))return;var f=fuel(s).advance(now(),extra);if(!f.equals(fuel(s)))s.set(FUEL,f);s.set(DataComponents.ITEM_MODEL,id(f.lit()?"clay_pipe_lit":f.units()>0?"clay_pipe_filled":"clay_pipe"));}
    public static boolean extinguish(ItemStack stack){
        if(!is(stack)||!lit(stack)&&!stack.has(Cigars.DISCARD))return false;
        int left=fuel(stack).remaining(now());if(Cigars.is(stack)&&left==0&&stack.has(Cigars.DISCARD)){stack.shrink(1);if(!stack.isEmpty())Cigars.fresh(stack);return true;}
        stack.set(FUEL,new PipeFuel(left,false,now()));stack.remove(Cigars.DISCARD);update(stack,0);return true;
    }
    public static boolean submerged(LivingEntity actor,ItemStack stack){
        if(!actor.isUnderWater()||!extinguish(stack))return false;
        if(actor instanceof ServerPlayer p){ACTIVE.remove(p);EXHALE.remove(p);p.setAttached(INHALED,0);if(inhaling(p))p.stopUsingItem();p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();}
        return true;
    }
    public static ItemStack fill(ItemStack original){var s=original.copyWithCount(1);s.set(FUEL,new PipeFuel(PipeFuel.FULL,false,now()));update(s,0);return s;}
    public static ItemStack ignite(ItemStack original){var s=Cigars.is(original)?original.copy():original.copyWithCount(1);int n=fuel(s).remaining(now());if(Cigars.is(s)){if(n==0)n=Cigars.FULL;if(!s.has(Cigars.TOKEN))s.set(Cigars.TOKEN,java.util.concurrent.ThreadLocalRandom.current().nextLong());}s.set(FUEL,new PipeFuel(n,n>0,now()));update(s,0);return s;}
    public static boolean validMaterial(JsonObject row,ItemStack s){
        if(!s.is(PIPE)||!row.has("operation"))return true;
        return switch(row.get("operation").getAsString()){case "pipe_fill"->fuel(s).remaining(now())==0;case "pipe_ignite"->fuel(s).remaining(now())>0&&!lit(s);default->true;};
    }
    public static ItemStack output(JsonObject row,Container grid){if(!row.has("operation")||!row.get("operation").getAsString().startsWith("pipe_"))return ItemStack.EMPTY;for(int i=0;i<grid.getContainerSize();i++)if(grid.getItem(i).is(PIPE))return row.get("operation").getAsString().equals("pipe_fill")?fill(grid.getItem(i)):ignite(grid.getItem(i));return ItemStack.EMPTY;}
    public record Release() implements CustomPacketPayload {
        public static final Type<Release> TYPE=new Type<>(id("pipe_release"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Release> CODEC=StreamCodec.of((b,p)->{},b->new Release());
        @Override public Type<Release> type(){return TYPE;}
    }
    public static void initialize(){
        Cigars.initialize();
        TobaccoPlants.initialize();
        PayloadTypeRegistry.serverboundPlay().register(Release.TYPE,Release.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Release.TYPE,(packet,context)->{var p=context.player();if(!inhaling(p))p.setAttached(LOCK,false);});
        ServerPlayConnectionEvents.JOIN.register((h,sender,s)->{finish(h.player,false);h.player.setAttached(LOCK,false);});
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->{finish(h.player,false);EXHALE.remove(h.player);});
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{ACTIVE.clear();EXHALE.clear();});
        ServerTickEvents.END_SERVER_TICK.register(s->{
            for(var p:List.copyOf(ACTIVE.keySet()))if(!p.isAlive()||!inhaling(p)||p.getUseItem()!=ACTIVE.get(p).stack())finish(p,false);
            for(var p:s.getPlayerList().getPlayers())if(s.getTickCount()%10==0){for(int i=0;i<p.getInventory().getContainerSize();i++)update(p.getInventory().getItem(i),0);for(var stack:dev.primitivesurvival.storage.MaterialPouch.get(p).items){submerged(p,stack);update(stack,0);}for(var slot:p.containerMenu.slots)update(slot.getItem(),0);}
            for(var p:List.copyOf(EXHALE.keySet())){int n=EXHALE.get(p);if(p.isAlive()&&!p.isUnderWater())smoke(p,n);if(n<=1||!p.isAlive())EXHALE.remove(p);else EXHALE.put(p,n-1);}
        });
    }
    public static void finish(ServerPlayer p,boolean cap){
        ACTIVE.remove(p);int ticks=p.getAttachedOrElse(INHALED,0);p.setAttached(INHALED,0);if(cap)p.setAttached(LOCK,true);
        if(ticks>0&&p.isAlive()){p.addEffect(new MobEffectInstance(EFFECT,PipeFuel.effectTicks(ticks),0,false,true,true));EXHALE.put(p,PipeFuel.exhaleTicks(ticks));calmHive(p);}
    }
    private static void smoke(ServerPlayer p,int age){var look=p.getLookAngle();var at=p.getEyePosition().add(look.scale(.42)).add(0,-.12,0);p.level().sendParticles(ParticleTypes.WHITE_SMOKE,at.x,at.y,at.z,age>10?6:3,.07,.035,.07,.022);if(age%4==0)p.level().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,at.x,at.y,at.z,1,.025,.02,.025,.006);}
    private static boolean ignition(ItemStack source,Player p){return !source.isEmpty()&&Campfires.ignition(source)&&(!dev.primitivesurvival.Embers.is(source)||source.getOrDefault(dev.primitivesurvival.ModComponents.EMBER_DEADLINE,p.level().getGameTime()+1)>p.level().getGameTime());}
    public static ItemStack ignitionSource(Player p,InteractionHand hand){
        var other=p.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);if(ignition(other,p))return other;
        for(int i=0;i<p.getInventory().getContainerSize();i++){var s=p.getInventory().getItem(i);if(ignition(s,p))return s;}
        if(p instanceof ServerPlayer server)for(var s:dev.primitivesurvival.storage.MaterialPouch.get(server).items)if(ignition(s,p))return s;
        return ItemStack.EMPTY;
    }
    public static ItemStack powderSource(Player p,InteractionHand hand){
        var other=p.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);if(other.is(POWDER))return other;
        for(int i=0;i<p.getInventory().getContainerSize();i++){var s=p.getInventory().getItem(i);if(s.is(POWDER))return s;}
        if(p instanceof ServerPlayer server)for(var s:dev.primitivesurvival.storage.MaterialPouch.get(server).items)if(s.is(POWDER))return s;
        return ItemStack.EMPTY;
    }
    private static ItemStack owned(Player p,InteractionHand hand,java.util.function.Predicate<ItemStack> accepts){
        var other=p.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);if(accepts.test(other))return other;
        for(int i=0;i<p.getInventory().getContainerSize();i++){var s=p.getInventory().getItem(i);if(accepts.test(s))return s;}
        if(p instanceof ServerPlayer server)for(var s:dev.primitivesurvival.storage.MaterialPouch.get(server).items)if(accepts.test(s))return s;return ItemStack.EMPTY;
    }
    public static ItemStack drillSource(Player p,InteractionHand hand){return owned(p,hand,s->!s.isEmpty()&&dev.primitivesurvival.crafting.ToolFunctions.of(s).contains("bow_drill")&&dev.primitivesurvival.ToolWear.damage(s)<dev.primitivesurvival.ToolWear.maximum(s));}
    public static ItemStack fiberSource(Player p,InteractionHand hand){return owned(p,hand,s->s.is(dev.primitivesurvival.ModItems.PLANT_FIBER));}
    private static InteractionResult lightHeld(Level level,Player p,InteractionHand hand,ItemStack held){
        if(p.isUnderWater())return InteractionResult.FAIL;
        var source=ignitionSource(p,hand);var drill=source.isEmpty()?drillSource(p,hand):ItemStack.EMPTY;var fiber=drill.isEmpty()?ItemStack.EMPTY:fiberSource(p,hand);
        if(source.isEmpty()&&(drill.isEmpty()||fiber.isEmpty()))return InteractionResult.FAIL;
        if(p instanceof ServerPlayer server){
            if(source.isEmpty()){fiber.consume(1,p);drill.hurtAndBreak(1,server.level(),server,broken->{});source=new ItemStack(dev.primitivesurvival.ModItems.EMBER);dev.primitivesurvival.Embers.resume(source,server.level());}
            p.setItemInHand(hand,ignite(held));if(dev.primitivesurvival.Embers.is(source))source.consume(1,p);p.getInventory().setChanged();dev.primitivesurvival.storage.MaterialPouch.get(server).setChanged();p.inventoryMenu.broadcastChanges();level.playSound(null,p.blockPosition(),SoundEvents.FIRECHARGE_USE,SoundSource.PLAYERS,.7F,1);
        }return InteractionResult.SUCCESS;
    }
    public static boolean calmHive(ServerPlayer p){
        var eye=p.getEyePosition();var hit=p.level().clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(3.5)),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        if(hit.getType()==HitResult.Type.BLOCK&&p.level().getBlockEntity(hit.getBlockPos()) instanceof BeehiveBlockEntity be){be.setAttached(HIVE_SMOKE,now()+600);be.setChanged();return true;}return false;
    }
    public static boolean smoked(Level level,BlockPos at){return level.getBlockEntity(at) instanceof BeehiveBlockEntity be&&be.getAttachedOrElse(HIVE_SMOKE,0L)>now();}
    public static final class Pipe extends Item {
        Pipe(Properties p){super(p);}
        @Override public int getUseDuration(ItemStack s,LivingEntity e){return PipeFuel.MAX_INHALE;}
        @Override public ItemUseAnimation getUseAnimation(ItemStack s){return ItemUseAnimation.NONE;}
        @Override public InteractionResult use(Level level,Player p,InteractionHand hand){
            var held=p.getItemInHand(hand);var other=p.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
            if(p.getAttachedOrElse(LOCK,false)||held.has(Cigars.DISCARD))return InteractionResult.FAIL;
            if(held.is(PIPE)&&fuel(held).remaining(now())==0){var source=powderSource(p,hand);if(source.isEmpty())return InteractionResult.FAIL;if(!level.isClientSide()){p.setItemInHand(hand,fill(held));source.consume(1,p);if(p instanceof ServerPlayer server){p.getInventory().setChanged();dev.primitivesurvival.storage.MaterialPouch.get(server).setChanged();p.inventoryMenu.broadcastChanges();}}return InteractionResult.SUCCESS;}
            if(!lit(held)&&(Cigars.is(held)||fuel(held).remaining(now())>0))return lightHeld(level,p,hand,held);
            if(!lit(held)||p.getAttachedOrElse(LOCK,false))return InteractionResult.FAIL;
            if(!p.isPassenger())p.setSprinting(false);p.startUsingItem(hand);if(p instanceof ServerPlayer server){server.setAttached(INHALED,0);EXHALE.remove(server);ACTIVE.put(server,new Session(held));}return InteractionResult.CONSUME;
        }
        @Override public void onUseTick(Level level,LivingEntity e,ItemStack s,int remaining){
            if(!e.isPassenger())e.setSprinting(false);if(!(e instanceof ServerPlayer p))return;
            if(submerged(p,s))return;
            if(!lit(s)||!p.isAlive()){finish(p,true);p.stopUsingItem();return;}
            update(s,10);int n=Math.min(200,p.getAttachedOrElse(INHALED,0)+1);p.setAttached(INHALED,n);
            if(n>=200||!lit(s)){finish(p,n>=200||!lit(s));p.stopUsingItem();}
        }
        @Override public boolean releaseUsing(ItemStack s,Level level,LivingEntity e,int remaining){if(e instanceof ServerPlayer p)finish(p,false);return false;}
        @Override public ItemStack finishUsingItem(ItemStack s,Level level,LivingEntity e){if(e instanceof ServerPlayer p)finish(p,true);else if(e instanceof Player p)p.setAttached(LOCK,true);return s;}
        @Override public void inventoryTick(ItemStack s,ServerLevel level,Entity owner,EquipmentSlot slot){if(owner instanceof LivingEntity living)submerged(living,s);update(s,0);}
        @Override public boolean isBarVisible(ItemStack s){return Cigars.is(s)?Cigars.active(s):fuel(s).remaining(now())>0;}
        @Override public int getBarWidth(ItemStack s){return (int)Math.ceil(13.0*fuel(s).remaining(now())/capacity(s));}
        @Override public int getBarColor(ItemStack s){return lit(s)?0xC58C43:0x8E9A66;}
        @Override public void appendHoverText(ItemStack s,TooltipContext c,TooltipDisplay d,Consumer<Component> tips,TooltipFlag f){tips.accept(Component.translatable("primitive.pipe.fuel",Cigars.is(s)&&!Cigars.active(s)?100:fuel(s).remaining(now())*100/capacity(s)));}
    }
}
