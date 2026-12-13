package dev.primitivesurvival.test;
import dev.primitivesurvival.tobacco.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
public final class Smoking2821ClientCases {
    public static void run(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        c.runOnClient(mc->{mc.options.bobView().set(true);mc.options.setCameraType(CameraType.FIRST_PERSON);});
        for(var item:new net.minecraft.world.item.Item[]{Tobacco.PIPE,Tobacco.CIGAR})for(var hand:InteractionHand.values()){
            server.accept(p->{p.stopUsingItem();p.setAttached(Tobacco.LOCK,false);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.teleportTo(.5,301,60.5);p.setDeltaMovement(Vec3.ZERO);p.setItemInHand(hand,Tobacco.ignite(item==Tobacco.PIPE?Tobacco.fill(new ItemStack(item)):new ItemStack(item,4)));p.inventoryMenu.broadcastChanges();});c.getInput().lookAt(0,0);c.waitTicks(18);c.getInput().holdMouse(3);c.waitTicks(12);c.runOnClient(mc->{Smoking2821ScreenChecks.frames.clear();Smoking2821ScreenChecks.enabled=true;});c.getInput().holdKey(o->o.keyUp);
            for(int t=0;t<20;t++){c.waitTicks(3);if(t==4||t==16)c.takeScreenshot("2821-screen-fixed-"+item.toString().replace(':','_')+"-"+hand+"-"+t);}
            c.getInput().releaseKey(o->o.keyUp);c.runOnClient(mc->{Smoking2821ScreenChecks.enabled=false;Smoking2821ScreenChecks.verify(item+"/"+hand);});c.getInput().releaseMouse(3);c.waitTicks(7);
        }
    }
}
