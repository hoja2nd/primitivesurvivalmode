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
    // Compare adjacent strips of the same diagonal face. A reflected horizon
    // splits the face into two colours even if neither one is bright blue.
    private static void checkRim(java.nio.file.Path shot, boolean both){
        try{
            var image=javax.imageio.ImageIO.read(shot.toFile());
            if(image.getWidth()!=2560 || image.getHeight()!=1351)throw new AssertionError("Unexpected capture size");
            for(int side=0;side<(both?2:1);side++){
                int[] sums=new int[6];
                int samples=0, redSquares=0;
                for(int x=1745;x<1757;x++)for(int y=896;y<906;y++){
                    for(int strip=0;strip<2;strip++){
                        int u=x+14*strip;
                        int rgb=image.getRGB(side==0?u:2559-u,y);
                        int r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
                        if(b-r>24 || Math.min(r,b)-g>35 || g-r>24)
                            throw new AssertionError("Sky or wall visible in lamp "+shot+" side="+side+" at "+u+","+y);
                        if(strip==0)redSquares+=r*r;
                        sums[3*strip]+=r;
                        sums[3*strip+1]+=g;
                        sums[3*strip+2]+=b;
                    }
                    samples++;
                }
                // A uniform sky reflection washes out the right bevel even without a horizon.
                if(side==0 && redSquares*samples-sums[0]*sums[0]<9*samples*samples)
                    throw new AssertionError("Missing stone texture on right bevel "+shot);
                for(int channel=0;channel<3;channel++)
                    if(Math.abs(sums[channel]-sums[channel+3])>samples*28)
                        throw new AssertionError("Split lamp bevel "+shot+" side="+side);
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
                mc.getWindow().setWindowed(2560,1351);
                mc.options.fov().set(100);
            });
            world.getServer().runOnServer(s->{
                var p=world.getConnection().getServerPlayer();
                p.setGameMode(GameType.CREATIVE);
                p.getInventory().clearContent();
                var wall=BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:magenta_concrete"));
                if(wall==Blocks.AIR)throw new AssertionError("Missing contrast wall");
                for(int x=-24;x<=24;x++)for(int y=288;y<=308;y++)
                    p.level().setBlock(new BlockPos(x,y,-8),(y%2==0?Blocks.GRASS_BLOCK:wall).defaultBlockState(),2);
                p.level().setBlockAndUpdate(new BlockPos(0,300,0),Blocks.STONE.defaultBlockState());
                p.teleportTo(.5,301,.5);
            });
            c.getInput().lookAt(180,14);
            c.waitTicks(30);
            for(boolean both:new boolean[]{false,true})for(int state=0;state<3;state++){
                int fuel=state;
                world.getServer().runOnServer(s->{
                    var p=world.getConnection().getServerPlayer();
                    var lamp=new ItemStack(Lanterns.STONE_ITEM);
                    if(fuel>0)lamp=Lanterns.refill(lamp,LightingClock.now());
                    if(fuel==2)lamp=Lanterns.ignite(lamp,LightingClock.now());
                    p.setItemInHand(InteractionHand.MAIN_HAND,lamp);
                    if(both)p.setItemInHand(InteractionHand.OFF_HAND,lamp.copy());
                    p.inventoryMenu.broadcastChanges();
                });
                for(int fov:new int[]{100,70}){
                    c.getInput().lookAt(180,fov==100?14:-15);
                    c.runOnClient(mc->mc.options.fov().set(fov));
                    c.waitTicks(16);
                    c.runOnClient(mc->{
                        for(var hand:InteractionHand.values()){
                            var held=mc.player.getItemInHand(hand);
                            if(!both && hand==InteractionHand.OFF_HAND){
                                if(!held.isEmpty())throw new AssertionError("Expected empty off hand");
                                continue;
                            }
                            if(!held.is(Lanterns.STONE_ITEM) || Lanterns.burning(held,LightingClock.now())!=(fuel==2)
                                    || (Lanterns.remaining(held,LightingClock.now())>0)!=(fuel>0))
                                throw new AssertionError("Unexpected lamp in "+hand);
                        }
                    });
                    checkRim(c.takeScreenshot("stone-rim-"+(both?"both-":"single-")+state+"-"+fov),both);
                }
            }
        }
        PrimitiveSurvival.LOGGER.info("STONE_RIM_CLIENT_OK hands=1,2 states=3 fov=100,70");
    }
}
