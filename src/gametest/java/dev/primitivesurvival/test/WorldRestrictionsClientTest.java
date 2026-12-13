package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.brewing.HerbTrees;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Real Normal chunks, actual mounted keyboard movement and a full save/reopen, in isolated test worlds. */
public final class WorldRestrictionsClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static List<BlockPos> sites(ServerLevel w){
        var before=WorldRestrictionsGameTests.originalBiomes();var sampler=w.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
        BlockPos pale=null,mushrooms=null,sulfur=null;
        search:for(int r=0;r<=16384;r+=128)for(int x=-r;x<=r;x+=128)for(int z=-r;z<=r;z+=128){
            if(Math.abs(x)!=r&&Math.abs(z)!=r)continue;
            var surface=before.findValue(sampler.sample(x>>2,24,z>>2));
            if(pale==null&&surface.equals(WorldRestrictionsGameTests.OLD_PALE))pale=new BlockPos(x,96,z);
            if(mushrooms==null&&surface.equals(Biomes.MUSHROOM_FIELDS))mushrooms=new BlockPos(x,96,z);
            if(sulfur==null)for(int y:new int[]{-40,-8,24})if(before.findValue(sampler.sample(x>>2,y>>2,z>>2)).equals(Biomes.SULFUR_CAVES)){sulfur=new BlockPos(x,y,z);break;}
            if(pale!=null&&mushrooms!=null&&sulfur!=null)break search;
        }
        check(pale!=null&&mushrooms!=null&&sulfur!=null,"All native target biomes located from original climate rules, seed "+w.getSeed());
        return List.of(pale,mushrooms,sulfur);
    }
    private static void scan(ServerLevel w,List<BlockPos> sites){
        long ordinaryTrees=0,sulfur=0,blocks=0;var pos=new BlockPos.MutableBlockPos();
        check(w.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream().noneMatch(b->b.is(Biomes.PALE_GARDEN)),"Pale garden absent from advertised biome palette");
        for(int site=0;site<sites.size();site++){
            var at=sites.get(site);var cp=new net.minecraft.world.level.ChunkPos(at.getX()>>4,at.getZ()>>4);
            for(int x=cp.x()-1;x<=cp.x()+1;x++)for(int z=cp.z()-1;z<=cp.z()+1;z++){
                var chunk=w.getChunk(x,z);
                for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++)for(int y=w.getMinY();y<=w.getMaxY();y++){
                    pos.set(x*16+dx,y,z*16+dz);var state=chunk.getBlockState(pos);blocks++;
                    check(!state.is(Blocks.CINNABAR),"No native cinnabar in actual new chunks: "+pos);
                    check(!state.is(Blocks.RED_MUSHROOM_BLOCK)&&!state.is(Blocks.BROWN_MUSHROOM_BLOCK)&&!state.is(Blocks.MUSHROOM_STEM),"No giant mushroom in mixed forests or mushroom fields: "+pos);
                    check(!state.is(Blocks.PALE_OAK_LOG)&&!state.is(Blocks.PALE_OAK_LEAVES)&&!state.is(Blocks.CREAKING_HEART),"No natural pale oak remains");
                    if(state.is(Blocks.DARK_OAK_LOG)||state.is(Blocks.OAK_LOG))ordinaryTrees++;
                    if(state.is(Blocks.SULFUR))sulfur++;
                    if((dx&3)==0&&(dz&3)==0&&(y&3)==0)check(!chunk.getNoiseBiome(pos.getX()>>2,y>>2,pos.getZ()>>2).is(Biomes.PALE_GARDEN),"Saved chunk biome arrays exclude pale garden");
                }
            }
            var actual=w.getChunkAt(at).getNoiseBiome(at.getX()>>2,at.getY()>>2,at.getZ()>>2);
            check(actual.is(site==0?Biomes.DARK_FOREST:site==1?Biomes.MUSHROOM_FIELDS:Biomes.SULFUR_CAVES),"Exact original climate quart retains its biome except pale replacement: site="+site+" at="+at+" actual="+actual);
        }
        check(ordinaryTrees>0&&sulfur>0,"Ordinary forest trees and native sulfur still generate");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_RESTRICTIONS_SCAN seed={} sites={} blocks={} ordinaryTrees={} sulfur={} forbidden=0",w.getSeed(),sites,blocks,ordinaryTrees,sulfur);
    }
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        for(long seed:new long[]{42,2632026,-314159}){
            TestWorldSave save;var found=new ArrayList<BlockPos>();
            try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(Long.toString(seed));ui.setName("Restrictions 0.10.8 "+seed);ui.setAllowCommands(true);}).create()){
                save=world.getWorldSave();
                world.getServer().runOnServer(server->{var w=world.getConnection().getServerPlayer().level();found.addAll(sites(w));scan(w,found);});
                if(seed==42){
                    var horseId=new AtomicInteger();
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();p.setGameMode(GameType.SURVIVAL);
                        for(int x=-5;x<=5;x++)for(int z=-4;z<=12;z++){w.setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),3);for(int y=221;y<=227;y++)w.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
                        for(int x=-2;x<=2;x++)w.setBlock(new BlockPos(x,223,4),HerbTrees.TEA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X),3);
                        var horse=EntityTypes.HORSE.create(w,EntitySpawnReason.COMMAND);horse.setTamed(true);horse.setOwner(p);horse.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));horse.setPos(.5,221,.5);horse.setYRot(0);w.addFreshEntity(horse);horseId.set(horse.getId());p.teleportTo(.5,221,.5);p.startRiding(horse,true,true);
                    });c.waitFor(mc->mc.player.getVehicle() instanceof Horse);c.waitTicks(10);c.runOnClient(mc->{mc.player.setYRot(0);mc.player.setXRot(0);});
                    c.getInput().holdKey(o->o.keyUp);c.waitTicks(70);c.getInput().releaseKey(o->o.keyUp);c.waitTicks(6);
                    c.runOnClient(mc->{check(mc.player.getVehicle() instanceof Horse,"Native player remains mounted");check(mc.player.getZ()>1&&mc.player.getZ()<3.71,"Actual keyboard horse movement blocked before rider enters horizontal tea log: "+mc.player.position());check(!mc.player.isInWall(),"Predicted client rider head stays outside solid wood");});
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.getZ()<3.71&&!p.isInWall()&&p.getHealth()==20,"Authoritative rider position and health agree");});
                    c.takeScreenshot("mounted-tea-branch-blocked");
                    c.runOnClient(mc->{mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);mc.player.setYRot(-55);mc.player.setXRot(18);});c.waitTicks(3);c.takeScreenshot("mounted-tea-branch-clearance-third-person");
                    c.runOnClient(mc->{mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);mc.player.setYRot(0);mc.player.setXRot(0);});c.waitTicks(3);
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();for(int x=-2;x<=2;x++)p.level().setBlock(new BlockPos(x,223,4),HerbTrees.TEA_LEAVES.defaultBlockState(),3);});c.waitTicks(6);
                    c.getInput().holdKey(o->o.keyUp);c.waitTicks(55);c.getInput().releaseKey(o->o.keyUp);c.waitTicks(5);c.runOnClient(mc->check(mc.player.getZ()>5&&!mc.player.isInWall(),"Ordinary leaves still permit mounted keyboard movement"));c.takeScreenshot("mounted-tea-leaves-passable");
                    world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.stopRiding();p.teleportTo(.5,221,-1);var horse=(Horse)p.level().getEntity(horseId.get());horse.setNoAi(true);
                        // These deliberately placed legacy blocks must survive reopening unchanged.
                        p.level().setBlock(new BlockPos(4,221,0),Blocks.CINNABAR.defaultBlockState(),3);p.level().setBlock(new BlockPos(4,221,1),Blocks.PALE_OAK_LOG.defaultBlockState(),3);p.level().setBlock(new BlockPos(4,221,2),Blocks.RED_MUSHROOM_BLOCK.defaultBlockState(),3);
                    });
                }
            }
            try(var world=save.open()){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();scan(p.level(),found);if(seed==42){check(p.level().getBlockState(new BlockPos(4,221,0)).is(Blocks.CINNABAR)&&p.level().getBlockState(new BlockPos(4,221,1)).is(Blocks.PALE_OAK_LOG)&&p.level().getBlockState(new BlockPos(4,221,2)).is(Blocks.RED_MUSHROOM_BLOCK),"Already placed native blocks are preserved on actual reopen");}});
            }
        }
        check(NaturalFeatureAudit.HUGE_ATTEMPTS.get()>0,"Actual worldgen selected giant mushroom subfeatures and the production guard suppressed them");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_WORLD_RESTRICTIONS_OK seeds=3 originalPaleGardenToDarkForest=true nativeCinnabar=0 hugeMushrooms=0 hugeAttempts={} nativeTreesSulfurPreserved=true realMountedInput=true nativeLeavesPassable=true actualReopen=true graphics={}",NaturalFeatureAudit.HUGE_ATTEMPTS.get(),FabricLoader.getInstance().isModLoaded("iris"));
    }
}
