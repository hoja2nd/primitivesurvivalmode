package dev.primitivesurvival.test;

import dev.primitivesurvival.mounts.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.level.storage.*;

public final class Mount2710GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void dryWideHorseFootprintMayPassWetUnusedSideColumnsButNeverWaterUnderItsFeet(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,150,2));var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(at.getX()+1,at.getY()+1,at.getZ()+1);var nodes=new ArrayList<Node>();
        for(int z=0;z<=8;z++){for(int x=-1;x<=2;x++)h.getLevel().setBlock(at.offset(x,0,z),(x==-1||x==2?Blocks.WATER:Blocks.STONE).defaultBlockState(),2);if(z<7)nodes.add(new Node(at.getX(),at.getY()+1,at.getZ()+z));}
        var path=new Path(nodes,new BlockPos(at.getX(),at.getY()+1,at.getZ()+6),true);var first=path.getEntityPosAtNode(horse,0);check(h,first.x==at.getX()+1&&first.z==at.getZ()+1,"Native wide-horse path nodes designate the footprint corner, not the horse center");check(h,Mounts.state(horse).safe(path),"A dry two-column native footprint is valid beside water outside its actual width");
        h.getLevel().setBlock(at.offset(1,0,3),Blocks.WATER.defaultBlockState(),2);check(h,!Mounts.state(horse).safe(path),"Water inside the actual horse footprint remains unsafe");h.getLevel().setBlock(at.offset(1,0,3),Blocks.AIR.defaultBlockState(),2);check(h,!Mounts.state(horse).safe(path),"An unsupported drop inside the actual footprint remains unsafe");horse.discard();h.succeed();
    }
    @GameTest public void oldAndCurrentMountSavesPreserveRepeatedRearingScheduleWithoutChangingTamingDurations(GameTestHelper h){
        var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.LOAD);var in=new net.minecraft.nbt.CompoundTag();in.putInt("PrimitiveTameElapsed",151);in.putInt("PrimitiveTameRequired",600);in.putString("PrimitiveTameRider",UUID.randomUUID().toString());in.putInt("PrimitiveRearTicks",12);in.putInt("PrimitiveNextRear",280);var state=Mounts.state(horse);state.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),in));var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());state.save(out);var tag=out.buildResult();check(h,tag.getInt("PrimitiveNextRear").orElseThrow()==280&&tag.getInt("PrimitiveRearTicks").orElseThrow()==12&&state.elapsed()==151&&state.required()==600,"Current native saves preserve the next rearing time and remaining current animation");
        in.remove("PrimitiveNextRear");state.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),in));out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());state.save(out);check(h,out.buildResult().getInt("PrimitiveNextRear").orElseThrow()==291&&MountRules.get().minimum()==400&&MountRules.get().maximum()==800,"Legacy saves schedule a later rear without altering original taming progress/range");horse.discard();h.succeed();
    }
}
