package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

public final class Flake2824ClientCases {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    public static void run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        var target=new AtomicReference<Vec3>();var body=new AtomicReference<CarcassEntity>();
        server.accept(p->{p.getInventory().clearContent();p.teleportTo(32.5,301,5.5);p.resetFallDistance();p.setDeltaMovement(Vec3.ZERO);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.CHERT_FLAKE));var cow=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);cow.setPos(32.5,301,2.5);body.set(Carcasses.create(p.level(),cow));target.set(body.get().getBoundingBox().getCenter());p.inventoryMenu.broadcastChanges();});c.waitTicks(10);float[] look={0,0};c.runOnClient(mc->{var d=target.get().subtract(mc.player.getEyePosition());look[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));look[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(look[0],look[1]);c.waitTicks(3);c.runOnClient(mc->check(mc.hitResult instanceof EntityHitResult hit&&hit.getEntity() instanceof CarcassEntity,"Native aim targets the real carcass"));c.getInput().holdMouse(3);c.waitTicks(4);c.getInput().releaseMouse(3);c.waitFor(mc->mc.player.containerMenu instanceof CarcassMenu);c.takeScreenshot("2824-flake-opens-actual-carcass-menu");
        c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,0,0,ContainerInput.QUICK_MOVE,mc.player));c.waitTicks(5);server.accept(p->{check(p.getMainHandItem().is(ModItems.CHERT_FLAKE)&&ToolWear.damage(p.getMainHandItem())==1&&body.get().getItem(0).isEmpty(),"Actual C2S harvest with a flake retains native wear and consumes the corpse stock");p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.gui.screen()==null);server.accept(p->body.get().discard());c.takeScreenshot("2824-removed-flake-closes-carcass");
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("FLAKE2824_CLIENT_OK nativeRightClick=true realMenu=true serverExtraction=true wear=1 removedToolClosesMenu=true");
    }
}
