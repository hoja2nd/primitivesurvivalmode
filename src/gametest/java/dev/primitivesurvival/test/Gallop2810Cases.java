package dev.primitivesurvival.test;
import dev.primitivesurvival.mounts.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class Gallop2810Cases {
    public static AbstractHorse horse(ServerPlayer p,EntityType<? extends AbstractHorse> type,Vec3 at){
        p.teleportTo(at.x,at.y,at.z);var h=type.create(p.level(),EntitySpawnReason.COMMAND);h.setPos(at);h.setYRot(0);h.setOnGround(true);h.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.225);h.getRandom().setSeed(2810);p.level().addFreshEntity(h);Mounts.state(h).capture();if(!p.startRiding(h))throw new AssertionError("Captured mount boards");Mounts.state(h).begin(p);return h;
    }
    public static void terrain(ServerLevel w,BlockPos base,int kind){
        // One shared dry corridor, with deliberately impossible navigation targets in the wall case.
        for(int x=-8;x<=8;x++)for(int z=-4;z<=420;z++){
            int rise=kind==1?Math.max(0,Math.min(4,z/6)):0;
            for(int y=0;y<=9;y++){
                var b=y<=rise?Blocks.STONE:kind==2&&y<=5?Blocks.OAK_LEAVES:Blocks.AIR;
                var state=b.defaultBlockState();if(b instanceof LeavesBlock)state=state.setValue(BlockStateProperties.PERSISTENT,true);w.setBlock(base.offset(x,y,z),state,2);
            }
        }
        if(kind==3)for(int x=-3;x<=3;x++)for(int y=1;y<=6;y++)w.setBlock(base.offset(x,y,12),Blocks.STONE.defaultBlockState(),2);
    }
}
