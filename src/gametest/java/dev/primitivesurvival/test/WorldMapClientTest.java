package dev.primitivesurvival.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.primitivesurvival.client.map.*;
import dev.primitivesurvival.map.MapTiles;
import dev.primitivesurvival.PrimitiveSurvival;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.GameType;

public final class WorldMapClientTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context){
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave saved;
        var explored=new AtomicInteger();
        var remoteTile=new AtomicInteger();
        var finishWrite=new CompletableFuture<Void>();
        int remoteX=740,remoteZ=386;
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Map surface integration");ui.setSeed("42");ui.setWorldType(ui.getNormalPresetList().getFirst());}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();context.waitFor(c->WorldMaps.ready()&&WorldMaps.exploredChunks()>40);context.waitTicks(10);
            context.runOnClient(c->{check(WorldMaps.projection()==null,"Random worlds keep an explored map");check(c.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER)==0,"Only game sound is muted");});
            context.takeScreenshot("map-random-minimap");context.getInput().pressKey(InputConstants.KEY_M);
            context.waitFor(c->c.gui.screen() instanceof WorldMapScreen);context.waitTicks(3);
            context.runOnClient(c->{var screen=(WorldMapScreen)c.gui.screen();check(Math.abs(screen.centerX()-c.player.getX())<2&&Math.abs(screen.centerZ()-c.player.getZ())<2,"Opening map centers both axes on current player");double before=screen.scale();screen.mouseScrolled(screen.width/2.0,screen.height/2.0,0,1);check(screen.scale()<before,"Map wheel actually zooms");
                double center=screen.centerX();var mouse=new net.minecraft.client.input.MouseButtonEvent(screen.width/2.0,screen.height/2.0,new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
                check(screen.mouseClicked(mouse,false)&&screen.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(mouse.x()+20,mouse.y(),new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0)),20,0)&&screen.centerX()<center,"Native SDL left button pans the map");});
            context.waitTicks(3);context.takeScreenshot("map-random-fullscreen");context.getInput().pressKey(InputConstants.KEY_M);
            context.waitFor(c->c.gui.screen()==null);
            context.runOnClient(c->{
                WorldMaps.save();
                try {
                    var writer=WorldMaps.class.getDeclaredField("writing");
                    writer.setAccessible(true);
                    var original=(CompletableFuture<?>)writer.get(null);
                    writer.set(null,original.thenCompose(ignored->finishWrite));
                }catch(ReflectiveOperationException e){throw new AssertionError(e);}
            });
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.setNoGravity(true);p.teleportTo(remoteX+.5,240,remoteZ+.5);});
            context.waitFor(c->WorldMaps.color(remoteX,remoteZ,false)!=MapTiles.UNKNOWN,400);
            context.runOnClient(c->remoteTile.set(WorldMaps.color(remoteX,remoteZ,false)));
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.kill(p.level());});
            context.waitFor(c->c.player.isDeadOrDying());
            context.runOnClient(c->c.player.respawn());
            context.waitFor(c->!c.player.isDeadOrDying()&&Math.abs(c.player.getX()-remoteX)>100);
            context.waitTicks(12);
            context.runOnClient(c->{
                check(WorldMaps.color(remoteX,remoteZ,false)==remoteTile.get(),"An unsaved distant tile survives actual death and respawn at spawn");
                explored.set(WorldMaps.exploredChunks());
                WorldMaps.save();
            });
        }
        try(var world=saved.open()){
            world.getConnection().waitForChunksRender();context.waitFor(c->WorldMaps.ready()&&WorldMaps.exploredChunks()>=explored.get());
            context.runOnClient(c->check(WorldMaps.color(remoteX,remoteZ,false)==remoteTile.get(),"Reopening while the write is queued uses its latest snapshot"));
            finishWrite.complete(null);
            context.takeScreenshot("map-random-reopened");
        }finally{finishWrite.complete(null);}
        PrimitiveSurvival.LOGGER.info("MAP2866_RESPAWN_OK distantTileRetained=true pendingWriteReopen=true");
    }
}
