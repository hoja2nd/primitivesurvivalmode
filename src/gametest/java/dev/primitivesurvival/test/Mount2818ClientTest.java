package dev.primitivesurvival.test;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
public final class Mount2818ClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){try(var world=c.worldBuilder().create()){
        world.getConnection().waitForChunksRender();Mount2818ClientCases.run(c,f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer())));
    }}
}
