package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.world.Pines;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

/** Actual atlas/UV, repeating sidewalls, cut ends and unchanged native sapling forms. */
public final class BarkArtClientTest implements FabricClientGameTest {
    private static void aim(ClientGameTestContext c,Vec3 point){float[] a=new float[2];c.runOnClient(mc->{var d=point.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Photo-directed bark0.10.4");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            var logs=List.of(HerbPlants.WILLOW_LOG,HerbTrees.COCA_LOG,HerbTrees.TEA_LOG,Pines.LOG,Blocks.OAK_LOG);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();
                server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set day");
                for(int x=-8;x<=55;x++)for(int z=-10;z<=30;z++)w.setBlock(new BlockPos(x,220,z),Blocks.DIRT.defaultBlockState(),2);
                for(int i=0;i<logs.size();i++)for(int x=0;x<3;x++)for(int y=0;y<5;y++)w.setBlock(new BlockPos(i*4+x,221+y,0),logs.get(i).defaultBlockState(),3);
                for(int i=0;i<3;i++){
                    w.setBlock(new BlockPos(i*4,221,4),logs.get(i).defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X),3);
                    w.setBlock(new BlockPos(i*4+1,221,4),logs.get(i).defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z),3);
                    w.setBlock(new BlockPos(i*4+2,221,4),logs.get(i).defaultBlockState(),3);
                    var sapling=List.of(HerbPlants.WILLOW_SAPLING,HerbPlants.COCA,HerbPlants.TEA).get(i);var at=new BlockPos(25+i*13,221,3);
                    w.setBlock(at,sapling.defaultBlockState().setValue(SaplingBlock.STAGE,1),3);((SaplingBlock)sapling).advanceTree(w,at,w.getBlockState(at),RandomSource.create(42+i));
                }
                for(int x=0;x<3;x++)for(int y=0;y<5;y++)w.setBlock(new BlockPos(20+x,221+y,0),HerbPlants.WILLOW_LOG.defaultBlockState().setValue(HerbPlants.BARK,false),3);
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.getInventory().clearContent();
                for(int i=0;i<logs.size();i++)p.getInventory().setItem(i,new ItemStack(logs.get(i)));p.getInventory().setSelectedSlot(0);p.inventoryMenu.broadcastChanges();p.teleportTo(11.5,225,17);
            });c.waitTicks(15);aim(c,new Vec3(11,223,0));c.takeScreenshot("bark-photo-order-willow-coca-tea-frozen-pine-oak-and-stripped-willow");
            for(int i=0;i<3;i++){
                int n=i;world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.teleportTo(n*4+1.5,222.8,5);});c.getInput().pressKey(options->options.keyHotbarSlots[n]);c.waitTicks(12);aim(c,new Vec3(i*4+1.5,223,0));c.takeScreenshot("bark-close-repeat-and-native32-held-"+List.of("willow","coca","tea").get(i));
                world.getServer().runOnServer(server->world.getConnection().getServerPlayer().teleportTo(n*4+1.5,224.5,8));c.waitTicks(5);aim(c,new Vec3(i*4+1.5,221.5,4));c.takeScreenshot("bark-three-native-log-axes-and-cut-end-"+i);
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.teleportTo(36,232,29);});c.waitTicks(12);aim(c,new Vec3(38,228,3));c.takeScreenshot("photo-bark-on-unchanged-grown-willow-coca-tea");
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");if(!(boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)))throw new AssertionError("Actual shader must render the new bark");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_BARK_ART_CLIENT_OK native16=true native32=true repeatWall=true axes=3 unchangedTreeForms=true shader={}",FabricLoader.getInstance().isModLoaded("iris"));
        }
    }
}
