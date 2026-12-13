package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class Gate2810Cases {
    public static PenNavigation.Pen pen(ServerLevel w,BlockPos centre){
        for(int x=-18;x<=18;x++)for(int z=-12;z<=15;z++)w.setBlock(centre.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);
        for(int x=-4;x<=4;x++)for(int z=-5;z<=5;z++)if(Math.abs(x)==4||Math.abs(z)==5)w.setBlock(centre.offset(x,0,z),Blocks.OAK_FENCE.defaultBlockState(),3);
        var gate=centre.south(5);w.setBlock(gate,Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING,Direction.SOUTH),3);var id=UUID.randomUUID();var ledger=CampLedger.get(w);ledger.ensure(id,w,centre.west(15),"woodland");ledger.sites(id,new CampSites(6,24,5,Map.of("pen",List.of(centre),"pen_gate",List.of(gate),"low_pen",List.of()),Map.of(),CampSites.Raid.EMPTY));return PenNavigation.pen(id,ledger.get(id));
    }
    public static TribeNpc npc(ServerLevel w,PenNavigation.Pen pen,BlockPos at){var n=Tribes.TYPES.get("tribesman").create(w,EntitySpawnReason.COMMAND);n.configure(pen.camp(),"woodland",pen.centre().west(15),false);n.job("resident");n.prepareEquipment();n.setNoAi(true);n.setPos(Vec3.atBottomCenterOf(at));w.addFreshEntity(n);return n;}
    public static boolean open(ServerLevel w,PenNavigation.Pen p){return w.getBlockState(p.gate()).getValue(FenceGateBlock.OPEN);}
}
