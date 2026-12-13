package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import java.nio.file.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;

/** Builds a real flat save offline, then exports its path after native save/close. */
public final class Tutorial2828BuildClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){
        var path=new java.util.concurrent.atomic.AtomicReference<Path>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("원시 생존 튜토리얼 (선택)");ui.setAllowCommands(true);ui.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.SURVIVAL);}).create()){
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{
                var w=s.overworld();Tutorial2828Layout.build(w);
                s.setRespawnData(net.minecraft.world.level.storage.LevelData.RespawnData.of(w.dimension(),new net.minecraft.core.BlockPos(0,-60,0),180,0));
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),"difficulty primitive");
                w.getGameRules().set(GameRules.KEEP_INVENTORY,true,s);w.getGameRules().set(GameRules.RESPAWN_RADIUS,0,s);
                w.getGameRules().set(GameRules.ADVANCE_TIME,false,s);w.getGameRules().set(GameRules.ADVANCE_WEATHER,false,s);w.getGameRules().set(GameRules.SPAWN_MOBS,false,s);
                var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.teleportTo(.5,Tutorial2828Layout.Y,.5);p.setYRot(180);p.setXRot(0);p.resetFallDistance();
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),"time set 1000");path.set(s.getWorldPath(LevelResource.ROOT));
            });
            c.getInput().lookAt(180,0);c.waitTicks(30);c.takeScreenshot("2828-tutorial-spawn-and-native-signs");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(32.5,-57,23.5);});c.getInput().lookAt(180,14);c.waitTicks(20);c.takeScreenshot("2828-tutorial-second-row-facilities");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.teleportTo(.5,Tutorial2828Layout.Y,.5);p.setYRot(180);p.setXRot(0);p.resetFallDistance();});
        }
        try{
            var level=path.get().resolve("level.dat");var nbt=net.minecraft.nbt.NbtIo.readCompressed(level,net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            var data=nbt.getCompoundOrEmpty("Data");data.remove("Player");data.remove("singleplayer_uuid");
            var packs=data.getCompoundOrEmpty("DataPacks");var strings=com.mojang.serialization.Codec.STRING.listOf();
            packs.store("Enabled",strings,packs.read("Enabled",strings).orElseThrow().stream().filter(id->!id.equals("primitive-survival-tests")&&!id.equals("fabric-gametest-api-v1")).toList());
            net.minecraft.nbt.NbtIo.writeCompressed(nbt,level);
            Files.writeString(Path.of("C:/Projects/PrimitiveSurvival/reports/tutorial2828-source.txt"),path.get().toAbsolutePath().toString());
        }
        catch(java.io.IOException e){throw new RuntimeException(e);}
        PrimitiveSurvival.LOGGER.info("TUTORIAL2828_NATIVE_SAVE_BUILT {}",path.get());
    }
}
