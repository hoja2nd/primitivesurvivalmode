package dev.primitivesurvival.test;
import dev.primitivesurvival.fire.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
public final class Lighting2810GameTests {
    @GameTest(maxTicks=40) public void savedClockDoesNotCatchUpToWallTimeOrRunWithoutPlayers(GameTestHelper h){
        var saved=new LightingClock.State(1700000000123L);var encoded=LightingClock.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,saved).getOrThrow();var decoded=LightingClock.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,encoded).getOrThrow();h.assertTrue(decoded.millis()==saved.millis(),Component.literal("Persisted play clock decodes the exact saved time, with no UTC catch-up"));long before=LightingClock.now();h.assertTrue(h.getLevel().getServer().getPlayerCount()==0,Component.literal("No connected player in isolated server fixture"));h.runAfterDelay(22,()->{h.assertTrue(LightingClock.now()==before,Component.literal("Real server ticks without players do not consume lighting time"));h.succeed();});
    }
}
