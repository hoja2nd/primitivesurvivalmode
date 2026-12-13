package dev.primitivesurvival.test.mixin;

import dev.primitivesurvival.PrimitiveSurvival;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Test harness only: a phased server cannot drain cleanup while its client is blocked. */
@Mixin(IntegratedServer.class)
public abstract class GraphicsTestShutdownMixin {
    @Redirect(method="halt",at=@At(value="INVOKE",target="Lnet/minecraft/client/server/IntegratedServer;executeBlocking(Ljava/lang/Runnable;)V"))
    private void primitive$queueHarnessCleanup(IntegratedServer server,Runnable action){
        if(!server.isSameThread()){
            // The normal game server keeps ticking; Fabric's gated test server cannot
            // advance while the client is blocked here. Its close loop will drain this task.
            server.execute(action);
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRAPHICS_TEST_SHUTDOWN: queued cleanup without blocking the phased test server");
        }else server.executeBlocking(action);
    }
}
