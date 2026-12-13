package dev.primitivesurvival.client;

import dev.primitivesurvival.brewing.BrewingBlockEntity;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.client.mixin.DistillationParticleAccess;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Native dripstone hang/fall providers, timed from the same server progress as bottle steps. */
public final class DistillationParticles {
    private static final float SIZE=.05F;
    private static final int FLIGHT_TICKS=8;
    private static final WeakHashMap<BlockEntity,Drop> tracked=new WeakHashMap<>();
    private static final Map<BlockState,Nozzle> nozzles=new HashMap<>();
    private record Nozzle(Object model,Vec3 point){}
    private static final class Drop {int index=-1;boolean falling;Particle particle;void clear(){if(particle!=null)particle.remove();particle=null;}}
    public static void track(BlockEntity be){var drop=tracked.computeIfAbsent(be,key->new Drop());if(!drop.falling&&drop.particle!=null&&drop.particle.isAlive()){var at=position(Minecraft.getInstance(),be,false);drop.particle.setPos(at.x,at.y,at.z);}}
    private static Vec3 nozzle(Minecraft mc,BlockEntity be){
        var state=be.getBlockState();var model=mc.getModelManager().getBlockStateModelSet().get(state);var cached=nozzles.get(state);
        if(cached==null||cached.model()!=model){
            var parts=new ArrayList<BlockStateModelPart>();model.collectParts(net.minecraft.util.RandomSource.create(0),parts);
            var directions=new ArrayList<Direction>();directions.add(null);directions.addAll(List.of(Direction.values()));Vec3 center=null;
            for(var part:parts)for(var direction:directions)for(var quad:part.getQuads(direction)){
                var sum=Vec3.ZERO;boolean outlet=true;
                for(int i=0;i<4;i++){var v=quad.position(i);outlet&=Math.abs(v.y()-9.45/16)<.00001;sum=sum.add(v.x(),v.y(),v.z());}
                if(outlet)center=sum.scale(.25);
            }
            if(center==null)center=DistillationView.point(net.minecraft.core.BlockPos.ZERO,state.getValue(BlockStateProperties.HORIZONTAL_FACING),13.5/16,9.45/16,8D/16);
            cached=new Nozzle(model,center);nozzles.put(state,cached);
        }
        return cached.point().add(be.getBlockPos().getX(),be.getBlockPos().getY(),be.getBlockPos().getZ());
    }
    private static Vec3 position(Minecraft mc,BlockEntity be,boolean falling){
        // The native 8px sprites have their opaque pixels in rows0..2 /1..3, above quad center.
        var up=mc.gameRenderer.mainCamera().upVector();double offset=SIZE*(falling?.75:1);
        return nozzle(mc,be).subtract(up.x()*offset,up.y()*offset,up.z()*offset);
    }
    private static Particle create(Minecraft mc,BlockEntity be,boolean falling,int color){
        var at=position(mc,be,falling);var p=mc.particleEngine.createParticle(falling?ParticleTypes.FALLING_DRIPSTONE_WATER:ParticleTypes.DRIPPING_DRIPSTONE_WATER,at.x,at.y,at.z,0,0,0);
        if(p==null)return null;
        if(p instanceof SingleQuadParticle quad){quad.scale(SIZE/quad.getQuadSize(0));quad.setColor((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F);}
        var access=(DistillationParticleAccess)p;access.primitive$dripSize(.01F,.01F);p.setParticleSpeed(0,0,0);
        double speed=0,travel=0;for(int i=0;i<FLIGHT_TICKS;i++){speed=speed*.98+1;travel+=speed;}
        access.primitive$dripGravity(falling?(float)((at.y-be.getBlockPos().getY()-7.5/16+.0001)/travel):0);
        p.setLifetime(falling?FLIGHT_TICKS:3);return p;
    }
    public static void tick(Minecraft mc){
        if(mc.isPaused())return;
        var entries=tracked.entrySet().iterator();
        while(entries.hasNext()){
            var e=entries.next();var be=e.getKey();var drop=e.getValue();
            if(mc.level==null||mc.player==null||be.isRemoved()||be.getLevel()!=mc.level||mc.level.getBlockEntity(be.getBlockPos())!=be||mc.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+.5,be.getBlockPos().getZ()+.5)>4096){drop.clear();entries.remove();continue;}
            var view=be instanceof BrewingBlockEntity a?a.view:((DistillerBlockEntity)be).view;
            if(!view.bottle()||!view.running()){drop.clear();drop.index=-1;continue;}
            long received=be instanceof BrewingBlockEntity a?a.receivedAt:((DistillerBlockEntity)be).receivedAt;
            float work=Math.min(view.duration(),view.progress()+Math.clamp(mc.level.getGameTime()-received,0,5)*view.rate());
            int index=view.collected(work);if(index>=view.drops()){drop.clear();continue;}
            float release=view.nextImpact(work)-FLIGHT_TICKS*view.rate();boolean falling=work>=release;
            if(index==drop.index&&falling==drop.falling&&(falling||drop.particle!=null&&drop.particle.isAlive())){if(!falling){drop.particle.setLifetime(3);var at=position(mc,be,false);drop.particle.setPos(at.x,at.y,at.z);}continue;}
            drop.clear();drop.index=index;drop.falling=falling;
            drop.particle=create(mc,be,falling,view.color());
            // Native ParticleEngine queues newly-created particles for one tick before advancing them.
            if(falling&&drop.particle!=null)for(int age=0;age<=(int)((work-release)/view.rate());age++)drop.particle.tick();
        }
    }
}
