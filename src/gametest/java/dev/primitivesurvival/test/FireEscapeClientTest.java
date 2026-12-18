package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.tribes.FireEscapeGameTests.Scene;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;

public final class FireEscapeClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){
        var active=new AtomicReference<Scene>();
        var ticks=new AtomicInteger();
        var result=new AtomicReference<String>();
        ServerTickEvents.END_SERVER_TICK.register(server->{
            var scene=active.get();
            if(scene==null)return;
            int tick=ticks.incrementAndGet();
            scene.tick(tick);
            if(tick==110){
                active.set(null);
                result.set(scene.result());
                scene.close();
            }
        });
        try(var world=c.worldBuilder().adjustSettings(ui->{
            ui.setName("Village fire escape");
            ui.setAllowCommands(true);
        }).create()){
            world.getConnection().waitForChunksRender();
            c.setScreen(()->null);
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.CREATIVE);
                p.level().setBlockAndUpdate(new BlockPos(15,242,1),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                p.teleportTo(15.5,243,1.5);
            });
            c.waitTicks(20);
            c.getInput().lookAt(90,14);
            c.waitTicks(3);
            world.getServer().runOnServer(s->active.set(new Scene(world.getConnection().getServerPlayer(),new BlockPos(0,232,0))));
            c.waitTicks(8);
            c.takeScreenshot("fire-escape-detour");
            c.waitTicks(20);
            c.takeScreenshot("fire-escape-spread");
            c.runOnClient(mc->{
                var visible=mc.level.getEntitiesOfClass(dev.primitivesurvival.tribes.TribeNpc.class,
                    new net.minecraft.world.phys.AABB(-5,240,-4,15,244,4));
                if(visible.size()!=1 || visible.getFirst().getX()<2)throw new AssertionError("Missing client evacuation "+visible);
            });
            for(int i=0;i<160 && result.get()==null;i++)c.waitTicks(1);
            if(!"".equals(result.get()))throw new AssertionError("Evacuation ticks="+ticks.get()+" "+result.get());
            PrimitiveSurvival.LOGGER.info("FIRE_ESCAPE_CLIENT_OK actors=9 ticks={} detour spread door stairs surrounded retry sleep combat trading campfire",ticks.get());
        }finally{active.set(null);}
    }
}
