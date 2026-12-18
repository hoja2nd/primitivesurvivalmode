package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.fire.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class LampRimClientTest implements FabricClientGameTest {
    // The right-hand rear bevel reflected the blue sky at FOV 100. The magenta
    // backdrop distinguishes leaks in the model from a shader-only reflection.
    private static void checkRim(java.nio.file.Path shot){
        try{
            var image=javax.imageio.ImageIO.read(shot.toFile());
            if(image.getWidth()!=1516 || image.getHeight()!=800)throw new AssertionError("Unexpected capture size");
            for(boolean left:new boolean[]{false,true}){
                int blue=0,red=0,green=0;
                for(int x=1037;x<1048;x++)for(int y=529;y<539;y++){
                    int rgb=image.getRGB(left?1515-x:x,y);
                    red+=(rgb>>16)&255;
                    green+=(rgb>>8)&255;
                    blue+=rgb&255;
                }
                if(blue-red>110*10 || Math.min(red,blue)-green>110*32)
                    throw new AssertionError("Background or sky visible in lamp rim "+shot+" left="+left);
            }
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }

    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{
            ui.setName("Stone lamp rim");
            ui.setAllowCommands(true);
        }).create()){
            world.getConnection().waitForChunksRender();
            c.setScreen(()->null);
            c.runOnClient(mc->{
                mc.getWindow().setWindowed(1516,800);
                mc.options.fov().set(100);
            });
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.CREATIVE);
                p.getInventory().clearContent();
                var wall=BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:magenta_concrete"));
                if(wall==Blocks.AIR)throw new AssertionError("Missing contrast wall");
                for(int x=-14;x<=14;x++)for(int y=294;y<=308;y++)
                    p.level().setBlock(new BlockPos(x,y,5),wall.defaultBlockState(),2);
                p.level().setBlockAndUpdate(new BlockPos(0,300,0),Blocks.STONE.defaultBlockState());
                p.teleportTo(.5,301,.5);
            });
            c.getInput().lookAt(0,0);
            c.waitTicks(30);
            for(int state=0;state<3;state++){
                int fuel=state;
                world.getServer().runOnServer(s->{
                    var p=world.getConnection().getServerPlayer();
                    var lamp=new ItemStack(Lanterns.STONE_ITEM);
                    if(fuel>0)lamp=Lanterns.refill(lamp,LightingClock.now());
                    if(fuel==2)lamp=Lanterns.ignite(lamp,LightingClock.now());
                    for(var hand:InteractionHand.values())p.setItemInHand(hand,lamp.copy());
                    p.inventoryMenu.broadcastChanges();
                });
                for(int fov:new int[]{100,70}){
                    c.runOnClient(mc->mc.options.fov().set(fov));
                    c.waitTicks(16);
                    c.runOnClient(mc->{
                        for(var hand:InteractionHand.values()){
                            var held=mc.player.getItemInHand(hand);
                            if(!held.is(Lanterns.STONE_ITEM) || Lanterns.burning(held,LightingClock.now())!=(fuel==2)
                                    || (Lanterns.remaining(held,LightingClock.now())>0)!=(fuel>0))
                                throw new AssertionError("Unexpected lamp in "+hand);
                        }
                    });
                    checkRim(c.takeScreenshot("stone-rim-"+state+"-"+fov));
                }
            }
        }
        PrimitiveSurvival.LOGGER.info("STONE_RIM_CLIENT_OK hands=2 states=3 fov=100,70");
    }
}
