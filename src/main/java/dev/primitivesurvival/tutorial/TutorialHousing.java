package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.tribes.CampPlan;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/** Use the actual natural camp's home blueprint, including its furniture and two-leaf doors. */
public final class TutorialHousing {
    private static final Map<Integer,Map<BlockPos,BlockState>> PLANS=new java.util.concurrent.ConcurrentHashMap<>(),GROUND=new java.util.concurrent.ConcurrentHashMap<>(),OLD=new java.util.concurrent.ConcurrentHashMap<>();
    public static Map<BlockPos,BlockState> blueprint(int room){
        return PLANS.computeIfAbsent(room,r->{var all=plan(r);var above=new LinkedHashMap<BlockPos,BlockState>();var ground=new LinkedHashMap<BlockPos,BlockState>();all.forEach((pos,state)->{if(pos.getY()>=TutorialLessons.Y)above.put(pos,state);else ground.put(pos,state);});GROUND.put(r,Collections.unmodifiableMap(ground));return Collections.unmodifiableMap(above);});
    }
    public static Set<BlockPos> floors(int room){blueprint(room);return GROUND.get(room).keySet();}
    private static Map<BlockPos,BlockState> plan(int room){
        boolean barbarian=room==4;var plan=new CampPlan(BlockPos.ZERO,barbarian?"neanderthal":"woodland",42,false,java.util.Map.of(),true);var home=plan.buildings.getFirst();int half=barbarian?2:3;
        var undo=switch(plan.turns){case 1->Rotation.COUNTERCLOCKWISE_90;case 2->Rotation.CLOCKWISE_180;case 3->Rotation.CLOCKWISE_90;default->Rotation.NONE;};
        var result=new LinkedHashMap<BlockPos,BlockState>();
        for(int center:barbarian?new int[]{108}:new int[]{127,136})for(int x=-half;x<=half+(barbarian?0:1);x++)for(int z=-half;z<=half+2;z++)for(int y=-1;y<=6;y++){
            var state=plan.blocks().get(plan.flatAt(home.x()+x,y,home.z()+z));if(state!=null)result.put(new BlockPos(center+x,TutorialLessons.Y+y,(barbarian?-3:-2)+z),state.rotate(undo));
        }return Collections.unmodifiableMap(result);
    }
    private static Map<BlockPos,BlockState> legacy(int room){
        return OLD.computeIfAbsent(room,TutorialHousing::oldPlan);
    }
    private static Map<BlockPos,BlockState> oldPlan(int room){
        var blocks=new LinkedHashMap<BlockPos,BlockState>();for(int x:room==4?new int[]{106}:new int[]{125,134}){int z=room==4?-4:-5;
            for(int dx=0;dx<6;dx++)for(int dz=0;dz<5;dz++)for(int y=0;y<=3;y++){
                boolean door=dx==2&&dz==4&&y<2;var block=y==3?Blocks.OAK_PLANKS:!door&&(dx==0||dx==5||dz==0||dz==4)?Blocks.SPRUCE_PLANKS:Blocks.AIR;
                blocks.put(new BlockPos(x+dx,TutorialLessons.Y+y,z+dz),block.defaultBlockState());
            }
        }return Collections.unmodifiableMap(blocks);
    }
    public static void build(ServerLevel world,int room){
        for(var e:blueprint(room).entrySet()){
            world.setBlock(e.getKey(),e.getValue(),2);
            if(world.getBlockEntity(e.getKey()) instanceof Lanterns.LanternEntity lamp){lamp.fuel=LightingRules.lanternLifetime();lamp.deadline=LightingClock.now()+lamp.fuel;lamp.setChanged();}
        }
    }
    public static boolean repair(ServerLevel world,int room){
        if(!world.hasChunkAt(new BlockPos(room*24+7,TutorialLessons.Y,0))||!world.hasChunkAt(new BlockPos(room*24+20,TutorialLessons.Y,0)))return false;
        var old=legacy(room);var next=blueprint(room);var targets=new LinkedHashSet<>(old.keySet());targets.addAll(next.keySet());
        if(targets.stream().anyMatch(at->!world.hasChunkAt(at)))return false;
        // New templates and player-edited houses are preserved. Reset explicitly rebuilds the new house.
        if(old.entrySet().stream().anyMatch(e->!world.getBlockState(e.getKey()).equals(e.getValue())))return true;
        for(var at:targets)if(!old.containsKey(at)){
            var actual=world.getBlockState(at);
            if(at.getY()==TutorialLessons.Y-1){if(!actual.is(room==4?Blocks.SANDSTONE:Blocks.BRICKS)&&!(room==4&&actual.is(dev.primitivesurvival.world.Geology.ROCKS.get("sandstone"))))return true;}
            else if(at.getY()==TutorialLessons.Y+6){if(!actual.is(room==4?Blocks.CUT_SANDSTONE:Blocks.SPRUCE_PLANKS))return true;}
            else if(!actual.isAir())return true;
        }
        try{
            var folder=world.getServer().getWorldPath(LevelResource.ROOT).resolve("primitive-tutorial-backups/0.28.32");Files.createDirectories(folder);var file=folder.resolve("houses-room-"+(room+1)+".dat");
            if(!Files.exists(file)){var blocks=new ListTag();for(var at:targets){var saved=new CompoundTag();saved.putInt("X",at.getX());saved.putInt("Y",at.getY());saved.putInt("Z",at.getZ());saved.put("State",NbtUtils.writeBlockState(world.getBlockState(at)));if(world.getBlockEntity(at)!=null)saved.put("BlockEntity",world.getBlockEntity(at).saveWithFullMetadata(world.registryAccess()));blocks.add(saved);}var saved=new CompoundTag();saved.put("Blocks",blocks);NbtIo.writeCompressed(saved,file);}
        }catch(Exception e){PrimitiveSurvival.LOGGER.error("Could not back up tutorial houses; update deferred",e);return false;}
        for(var at:old.keySet())world.setBlock(at,Blocks.AIR.defaultBlockState(),2);build(world,room);
        if(room==5)for(var npc:world.getAllEntities())if((npc.entityTags().contains(TutorialFinale.RESIDENT)||npc.entityTags().contains(TutorialFinale.MERCHANT))&&Math.abs(npc.getZ()-.5)<.1&&(Math.abs(npc.getX()-127.5)<.1||Math.abs(npc.getX()-136.5)<.1))npc.teleportTo(npc.getX(),TutorialLessons.Y,3.5);
        return true;
    }
}
