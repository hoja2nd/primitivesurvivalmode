package dev.primitivesurvival.test;

import java.nio.file.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;

public final class Tutorial2832BuildClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext c){
        var path=new java.util.concurrent.atomic.AtomicReference<Path>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("원시 생존 자연 튜토리얼 (선택)");ui.setAllowCommands(true);ui.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.SURVIVAL);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(server->{
                var w=server.overworld();dev.primitivesurvival.tutorial.TutorialLayout.build(w);server.setRespawnData(LevelData.RespawnData.of(w.dimension(),new BlockPos(3,-60,0),-90,0));
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"difficulty primitive");server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set 1000");
                w.getGameRules().set(GameRules.KEEP_INVENTORY,true,server);w.getGameRules().set(GameRules.RESPAWN_RADIUS,0,server);w.getGameRules().set(GameRules.ADVANCE_TIME,false,server);w.getGameRules().set(GameRules.ADVANCE_WEATHER,false,server);w.getGameRules().set(GameRules.SPAWN_MOBS,false,server);
                var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.teleportTo(3.5,-60,.5);p.setYRot(-90);p.setXRot(0);path.set(server.getWorldPath(LevelResource.ROOT));
            });c.getInput().lookAt(-90,0);c.waitTicks(30);c.takeScreenshot("2832-eight-enclosed-rooms-first-interior");
        }
        try{
            var level=path.get().resolve("level.dat");var nbt=net.minecraft.nbt.NbtIo.readCompressed(level,net.minecraft.nbt.NbtAccounter.unlimitedHeap());var data=nbt.getCompoundOrEmpty("Data");data.remove("Player");data.remove("singleplayer_uuid");var packs=data.getCompoundOrEmpty("DataPacks");var codec=com.mojang.serialization.Codec.STRING.listOf();packs.store("Enabled",codec,packs.read("Enabled",codec).orElseThrow().stream().filter(id->!id.equals("primitive-survival-tests")&&!id.equals("fabric-gametest-api-v1")).toList());net.minecraft.nbt.NbtIo.writeCompressed(nbt,level);
            Files.writeString(Path.of("C:/Projects/PrimitiveSurvival/reports/tutorial2832-source.txt"),path.get().toAbsolutePath().toString());
        }catch(Exception e){throw new RuntimeException(e);}
    }
}
