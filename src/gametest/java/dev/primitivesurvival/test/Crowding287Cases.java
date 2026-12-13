package dev.primitivesurvival.test;

import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.entities.AnimalBrainAccess;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;

/** Only fixture goals are removed; movement, paths, pushing, blocks and the crowd controller stay native. */
final class Crowding287Cases {
    static void lane(ServerLevel world,BlockPos origin){
        for(int x=0;x<14;x++)for(int y=0;y<4;y++)for(int z=0;z<3;z++)world.setBlock(origin.offset(x,y,z),(y==0||z!=1?Blocks.STONE:Blocks.AIR).defaultBlockState(),3);
    }
    static TribeNpc npc(ServerLevel world,UUID camp,double x,double y,double z){
        var n=Tribes.TYPES.get("tribesman").create(world,EntitySpawnReason.COMMAND);n.configure(camp,"woodland",BlockPos.containing(x,y,z),false);n.job("resident");n.nextWork=Long.MAX_VALUE;n.returningFromCombat=true;
        var access=(AnimalBrainAccess)(Object)n;for(var selector:List.of(access.primitive$goals(),access.primitive$targets()))for(var goal:List.copyOf(selector.getAvailableGoals()))selector.removeGoal(goal.getGoal());
        n.setPos(x,y,z);n.setOnGround(true);world.addFreshEntity(n);return n;
    }
    static TribeNpc[] pair(ServerLevel world,BlockPos origin,double speed){
        lane(world,origin);var id=UUID.randomUUID();var a=npc(world,id,origin.getX()+4.5,origin.getY()+1,origin.getZ()+1.5);var b=npc(world,id,origin.getX()+5.1,origin.getY()+1,origin.getZ()+1.5);
        if(!a.getNavigation().moveTo(origin.getX()+11.5,origin.getY()+1,origin.getZ()+1.5,speed)||!b.getNavigation().moveTo(origin.getX()+1.5,origin.getY()+1,origin.getZ()+1.5,speed))throw new AssertionError("Fixture native paths created");return new TribeNpc[]{a,b};
    }
}
