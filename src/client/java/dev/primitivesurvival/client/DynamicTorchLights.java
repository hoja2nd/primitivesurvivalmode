package dev.primitivesurvival.client;

import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.ModComponents;
import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.*;

/** Moving emitters feed vanilla's occlusion-aware light engine, without editing world blocks. */
public final class DynamicTorchLights {
    private static volatile Long2IntMap sources=Long2IntMaps.EMPTY_MAP;
    private static Object level;
    public static int emission(ItemStack stack){
        if(stack.isEmpty()||stack.is(Items.GLOW_BERRIES))return 0;
        if(dev.primitivesurvival.Embers.is(stack)){var world=Minecraft.getInstance().level;return world!=null&&stack.getOrDefault(ModComponents.EMBER_DEADLINE,Long.MAX_VALUE)>world.getGameTime()?6:0;}
        if(stack.is(Items.LAVA_BUCKET))return 15;
        if(dev.primitivesurvival.tobacco.Tobacco.is(stack))return dev.primitivesurvival.tobacco.Tobacco.light(stack);
        if(dev.primitivesurvival.fire.Lanterns.is(stack))return dev.primitivesurvival.fire.Lanterns.burning(stack,dev.primitivesurvival.fire.LightingClock.now())?dev.primitivesurvival.fire.LightingRules.lanternLight():0;
        if(Torches.is(stack))return Torches.light(stack.getOrDefault(ModComponents.TORCH_DEADLINE,Long.MAX_VALUE),dev.primitivesurvival.fire.LightingClock.now());
        return stack.getItem() instanceof BlockItem item?item.getBlock().defaultBlockState().getLightEmission():0;
    }
    public static int emissionAt(long pos){return sources.get(pos);}
    public static void tick(Minecraft client){
        if(client.level==null){sources=Long2IntMaps.EMPTY_MAP;level=null;return;}
        var next=new Long2IntOpenHashMap();
        for(var entity:client.level.entitiesForRendering()){
            if(entity instanceof ItemEntity item&&!item.isRemoved()){int brightness=emission(item.getItem());if(brightness>0)emit(client,item,item.position().add(0,.2,0),brightness,next);continue;}
            if(!(entity instanceof LivingEntity actor)||!actor.isAlive())continue;
            int brightness=Math.max(emission(actor,actor.getMainHandItem()),emission(actor,actor.getOffhandItem()));
            var eye=new Vec3(actor.getX(),actor.getEyeY()-.25,actor.getZ());
            if(brightness>0)emit(client,actor,eye,brightness,next);
            if(actor instanceof net.minecraft.world.entity.player.Player p&&!dev.primitivesurvival.fire.BeltLanterns.display(p).isEmpty()){
                var hip=dev.primitivesurvival.fire.BeltLanterns.hip(p);
                emit(client,actor,hip,dev.primitivesurvival.fire.LightingRules.lanternLight(),next);
            }
        }
        update(client,next);
    }
    private static int emission(LivingEntity actor,ItemStack stack){
        if(dev.primitivesurvival.fire.ThrownBottle.isLit(stack))
            return stack.getOrDefault(ModComponents.BOTTLE_DEADLINE,Long.MAX_VALUE)>dev.primitivesurvival.fire.LightingClock.now()
                ? dev.primitivesurvival.fire.LightingRules.torchLight() : 0;
        return dev.primitivesurvival.tobacco.Tobacco.is(stack)?dev.primitivesurvival.tobacco.Tobacco.light(actor,stack):emission(stack);
    }
    private static void emit(Minecraft client,Entity actor,Vec3 eye,int brightness,Long2IntOpenHashMap next){
            int x=Mth.floor(eye.x-.5),y=Mth.floor(eye.y-.5),z=Mth.floor(eye.z-.5);
            // Share emission between surrounding cell centers, so sub-block movement changes
            // falloff by one light level instead of snapping a full emitter across block boundaries.
            for(int dx=0;dx<2;dx++)for(int dy=0;dy<2;dy++)for(int dz=0;dz<2;dz++){
                var at=new BlockPos(x+dx,y+dy,z+dz);if(!client.level.hasChunkAt(at))continue;
                var state=client.level.getBlockState(at);if(state.isSolid()&&state.canOcclude())continue;
                var center=Vec3.atCenterOf(at);
                if(client.level.clip(new ClipContext(eye,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor)).getType()!=HitResult.Type.MISS)continue;
                int value=Math.max(0,brightness-(int)Math.round(Math.abs(eye.x-center.x)+Math.abs(eye.y-center.y)+Math.abs(eye.z-center.z)));
                if(value>0)next.mergeInt(at.asLong(),value,Math::max);
            }
    }
    private static void update(Minecraft client,Long2IntMap next){
        if(client.level==level&&next.equals(sources))return;
        var previous=client.level==level?sources:Long2IntMaps.EMPTY_MAP;
        level=client.level;sources=next;
        // Native onLightUpdate invalidates precisely the affected mesh sections. Forcing a
        // 29-block cube dirty on every move caused rebuild bursts and visible lag.
        var engine=client.level.getLightEngine().getLayerListener(LightLayer.BLOCK);
        for(var e:previous.long2IntEntrySet())if(next.get(e.getLongKey())!=e.getIntValue())engine.checkBlock(BlockPos.of(e.getLongKey()));
        for(var e:next.long2IntEntrySet())if(!previous.containsKey(e.getLongKey()))engine.checkBlock(BlockPos.of(e.getLongKey()));
    }
}
