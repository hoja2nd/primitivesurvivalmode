package dev.primitivesurvival.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Keep existing launcher aliases while checking the user's current three-sand rules. */
public final class RedSand271ClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context){new BlackSand272ClientTest().runTest(context);}
}
