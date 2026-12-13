package dev.primitivesurvival.tribes;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/** Share an open passage: an NPC never closes a door on the next resident. */
public final class CampDoors extends OpenDoorGoal {
    private static final Map<ServerLevel,Map<BlockPos,Long>> CLOSING=new IdentityHashMap<>();
    public CampDoors(TribeNpc npc){super(npc,true);}
    public static void initialize(){ServerTickEvents.END_LEVEL_TICK.register(CampDoors::closeClearDoors);ServerLifecycleEvents.SERVER_STOPPED.register(s->CLOSING.clear());}
    public static void open(TribeNpc npc,BlockPos position){
        if(!(npc.level() instanceof ServerLevel w))return;var state=w.getBlockState(position);if(!(state.getBlock() instanceof DoorBlock)||!DoorBlock.isWoodenDoor(w,position))return;
        var lower=state.getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER?position.below():position;var side=state.getValue(DoorBlock.FACING).getClockWise();
        for(var at:List.of(lower,lower.relative(side),lower.relative(side.getOpposite()))){if(w.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null)continue;var s=w.getBlockState(at);if(!(s.getBlock() instanceof DoorBlock door)||!DoorBlock.isWoodenDoor(w,at)||s.getValue(DoorBlock.FACING)!=state.getValue(DoorBlock.FACING))continue;
            var waiting=CLOSING.computeIfAbsent(w,k->new HashMap<>());if(!s.getValue(DoorBlock.OPEN)||waiting.containsKey(at)){waiting.put(at.immutable(),w.getGameTime()+30);if(!s.getValue(DoorBlock.OPEN))door.setOpen(npc,w,s,at,true);}
        }
    }
    private static void closeClearDoors(ServerLevel w){
        var pending=CLOSING.get(w);if(pending==null||w.getGameTime()%10!=0)return;
        for(var it=pending.entrySet().iterator();it.hasNext();){var entry=it.next();if(w.getGameTime()<entry.getValue())continue;var at=entry.getKey();if(w.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null){it.remove();continue;}var state=w.getBlockState(at);
            if(!(state.getBlock() instanceof DoorBlock door)||!state.getValue(DoorBlock.OPEN)){it.remove();continue;}
            if(!w.getEntitiesOfClass(LivingEntity.class,new AABB(at).expandTowards(0,1,0).inflate(1.2,.25,1.2),e->e.isAlive()&&!e.isSpectator()).isEmpty()){entry.setValue(w.getGameTime()+20);continue;}
            door.setOpen(null,w,state,at,false);it.remove();
        }
    }
    @Override public void start(){open((TribeNpc)mob,doorPos);super.start();}
    @Override public void tick(){super.tick();open((TribeNpc)mob,doorPos);}
    @Override public void stop(){/* The shared coordinator closes only a clear passage. */}
}
