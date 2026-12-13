package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.BlackSand;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.*;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Real C2S use, server sound packets and native SoundManager requests, with test-only mute. */
public final class Panning2713ClientTest implements FabricClientGameTest {
    private record Beat(String id,int elapsed,int tick){}
    private static final List<Beat> BEATS=new CopyOnWriteArrayList<>();
    private static volatile boolean tracking;
    public static void capture(SoundInstance sound){
        if(!tracking||sound.getSource()!=SoundSource.PLAYERS)return;
        var id=sound.getIdentifier().toString();if(!id.equals("minecraft:ambient.underwater.enter")&&!id.equals("minecraft:ambient.underwater.exit"))return;
        // SoundManager HEAD precedes weighted-sound resolution; inspect the request
        // identity/timing without asking AbstractSoundInstance for unresolved volume.
        var p=Minecraft.getInstance().player;BEATS.add(new Beat(id,p==null?-1:p.getTicksUsingItem(),p==null?-1:p.tickCount));
    }
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void reset(ClientGameTestContext c){c.runOnClient(mc->{BEATS.clear();tracking=true;});}
    private static void fourBeats(String label){
        check(BEATS.size()==4,"Exactly four server-driven shake sounds, without client duplication: "+BEATS);
        int[] peaks={6,15,25,34};for(int i=0;i<4;i++){
            var b=BEATS.get(i);check(b.id().endsWith(i%2==0?"enter":"exit"),"Submerge/emerge alternate in shake order");
            check(Math.abs(b.elapsed()-peaks[i])<=3,"Actual audio request follows the existing rendered shake extremum: "+BEATS);
        }
        PrimitiveSurvival.LOGGER.info("PANNING2713_BEATS case={} actualSoundManager={}",label,BEATS);
    }
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Panning shake sound timing2713");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);
                for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().setBlock(new BlockPos(x,301,z),Math.abs(x)==5||Math.abs(z)==5?Blocks.STONE.defaultBlockState():Blocks.WATER.defaultBlockState(),2);for(int y=302;y<307;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                p.teleportTo(.5,301.1,.5);s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitFor(mc->mc.player.getY()>300);c.getInput().lookAt(0,10);
            c.runOnClient(mc->{for(String id:List.of("ambient.underwater.enter","ambient.underwater.exit"))check(mc.getSoundManager().getSoundEvent(Identifier.parse("minecraft:"+id))!=null,"Native underwater sound resource is resolved");});
            int actions=0;for(var hand:InteractionHand.values())for(var material:List.of(Items.SAND,Items.RED_SAND,BlackSand.ITEM)){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(ModItems.SAND_SEPARATOR));MaterialPouch.get(p).setItem(0,new ItemStack(material,2));p.inventoryMenu.broadcastChanges();});c.waitTicks(12);reset(c);
                c.getInput().holdMouse(3);c.waitFor(mc->BEATS.size()>=1);if(actions==0)c.takeScreenshot("2713-first-submerge-shake-beat");c.waitFor(mc->BEATS.size()>=2);if(actions==0)c.takeScreenshot("2713-first-emerge-shake-beat");
                world.getServer().waitFor(s->world.getConnection().getServerPlayer().getItemInHand(hand).getDamageValue()==1);c.getInput().releaseMouse(3);c.waitTicks(5);fourBeats(hand+"/"+material);
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(MaterialPouch.get(p).getItem(0).getCount()==1&&p.getItemInHand(hand).getDamageValue()==1,"The unchanged action consumes exactly one sand and one separator wear");});actions++;
            }
            // Cancel after the first shake: no timer may continue emitting later beats.
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.SAND_SEPARATOR));MaterialPouch.get(p).setItem(0,new ItemStack(Items.SAND,2));p.inventoryMenu.broadcastChanges();});c.waitTicks(12);reset(c);c.getInput().holdMouse(3);c.waitFor(mc->BEATS.size()==1);c.getInput().releaseMouse(3);c.waitTicks(25);check(BEATS.size()==1,"Cancellation stops all future shake beats");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getMainHandItem().getDamageValue()==0&&MaterialPouch.get(p).getItem(0).getCount()==2,"Cancellation retains sand and durability");});
            // Removing the last material mid-action must stop both work and later audio.
            reset(c);c.getInput().holdMouse(3);c.waitFor(mc->BEATS.size()==1);world.getServer().runOnServer(s->MaterialPouch.get(world.getConnection().getServerPlayer()).clearContent());c.waitTicks(25);c.getInput().releaseMouse(3);check(BEATS.size()==1,"A newly invalid active action cannot play later beats");
            // Empty, unfired, dry and fully submerged starts produce no shake audio.
            for(int invalid=0;invalid<4;invalid++){
                int fixture=invalid;world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.stopUsingItem();p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(fixture==1?ModItems.UNFIRED_SAND_SEPARATOR:ModItems.SAND_SEPARATOR));if(fixture!=0)MaterialPouch.get(p).setItem(0,new ItemStack(Items.SAND,2));p.teleportTo(fixture==2?5.5:.5,fixture==2?302:301.1,.5);for(int y=302;y<=306;y++)p.level().setBlock(new BlockPos(0,y,0),fixture==3?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState(),2);p.inventoryMenu.broadcastChanges();});c.waitTicks(12);reset(c);c.getInput().holdMouse(3);c.waitTicks(22);c.getInput().releaseMouse(3);c.waitTicks(3);check(BEATS.isEmpty(),"Invalid action has no panning sound: "+invalid);
            }
            c.takeScreenshot("2713-invalid-use-no-shake-sounds");
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually uses its shader pack");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            PrimitiveSurvival.LOGGER.info("PANNING2713_CLIENT_OK realC2S=true serverSoundPackets=true nativeSoundResources=true shakeExtrema=6,15,25,34 actualActions={} bothHandsThreeSands=true cancellation=true invalidActive=true invalidStarts4=true noDuplicate=true costsPreserved=true",actions);
        }finally{tracking=false;}
    }
}
