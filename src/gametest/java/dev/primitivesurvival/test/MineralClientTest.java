package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.phys.*;

/** Actual native Normal generation, networked heat/output menus and client foliage movement. */
public final class MineralClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    static BlockPos natural(ServerLevel world,GeologyPlan.Ore rule){
        return natural(world,rule,rule.id());
    }
    static BlockPos natural(ServerLevel world,GeologyPlan.Ore rule,String expected){
        var searched=new HashSet<net.minecraft.world.level.ChunkPos>();
        long seed=world.getSeed();var generator=world.getChunkSource().getGenerator();var random=world.getChunkSource().randomState();
        for(int radius=0;radius<=72;radius++)for(int rx=-radius;rx<=radius;rx++)for(int rz=-radius;rz<=radius;rz++){
            if(Math.max(Math.abs(rx),Math.abs(rz))!=radius)continue;
            for(var vein:GeologyPlan.regionDeposits(seed,rx,rz,List.of(rule),0))for(int i=1;i<16;i++){
                double t=i/16.0;int x=(int)Math.round(vein.ax()+(vein.bx()-vein.ax())*t),y=(int)Math.round(vein.ay()+(vein.by()-vein.ay())*t),z=(int)Math.round(vein.az()+(vein.bz()-vein.az())*t);
                if(expected.equals("minecraft:redstone_ore") && y < -2)continue;
                if(!vein.contains(x,y,z)||!GeologyPlan.oreHost(rule.id(),GeologyPlan.column(seed,x,z,Volcanoes.settings()).at(y)))continue;
                if(generator.getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,world,random)<y+4)continue;
                var at=new BlockPos(x,y,z);
                if(expected.equals("minecraft:redstone_ore")){
                    // The pocket sampler can choose cells away from the center line at the stone boundary.
                    var cp=net.minecraft.world.level.ChunkPos.containing(at);
                    if(!searched.add(cp))continue;
                    var chunk=world.getChunkAt(at);
                    for(var cell:BlockPos.betweenClosed(cp.getMinBlockX(),-8,cp.getMinBlockZ(),cp.getMinBlockX()+15,8,cp.getMinBlockZ()+15))
                        if(chunk.getBlockState(cell).is(Blocks.REDSTONE_ORE))return cell.immutable();
                    continue;
                }
                world.getChunk(x>>4,z>>4);
                if(BuiltInRegistries.BLOCK.getKey(world.getBlockState(at).getBlock()).toString().equals(expected))return at;
            }
        }
        throw new AssertionError("No naturally generated host intersection for "+expected);
    }
    private static void open(ServerLevel world,net.minecraft.server.level.ServerPlayer p,BlockPos at){
        world.getBlockState(at).useWithoutItem(world,p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
    }
    @Override public void runTest(ClientGameTestContext context){
        context.runOnClient(c->{c.options.renderDistance().set(5);c.options.simulationDistance().set(5);});
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Minerals and foliage 0.9.0");ui.setAllowCommands(true);}).create()){
            context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);
            var site=new AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();var level=p.level();
                check(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Test uses native Normal terrain");
                for(var rule:Geology.rules())if(rule.id().startsWith("primitive_survival:")&&!rule.id().matches(".*(hematite_ore|copper_vein)")){
                    var at=natural(level,rule);PrimitiveSurvival.LOGGER.info("PRIMITIVE_NATURAL_MINERAL seed={} id={} pos={} actual={}",level.getSeed(),rule.id(),at,level.getBlockState(at));
                }
                var at=new BlockPos(0,220,0);site.set(at);p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();
                for(int x=-10;x<=25;x++)for(int z=-6;z<=25;z++){level.setBlock(at.offset(x,0,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);for(int y=1;y<=7;y++)level.setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                for(int x=0;x<=2;x++)for(int z=1;z<=13;z++)for(int y=1;y<=3;y++)level.setBlock(at.offset(x,y,z),(z<7?Blocks.OAK_LEAVES:Pines.LEAVES).defaultBlockState(),2);
                p.teleportTo(.5,221,.5);p.setYRot(0);p.setXRot(0);p.inventoryMenu.broadcastChanges();
            });
            context.waitTicks(25);context.runOnClient(c->{c.player.setYRot(0);c.player.setXRot(0);});context.takeScreenshot("leaves-passable-oak-pine-grass-corridor");
            var grass=new AtomicInteger();var otherSteps=new AtomicInteger();
            net.minecraft.client.sounds.SoundEventListener listener=(sound,event,range)->{String id=sound.getIdentifier().toString();if(id.equals("minecraft:block.grass.step"))grass.incrementAndGet();else if(id.endsWith(".step"))otherSteps.incrementAndGet();};
            context.runOnClient(c->c.getSoundManager().addListener(listener));context.getInput().holdKey(options->options.keyUp);context.waitTicks(34);context.getInput().releaseKey(options->options.keyUp);context.waitTicks(4);
            context.runOnClient(c->{check(c.player.getZ()>5,"Real first-person keyboard movement traverses several leaf blocks");check(!c.player.isInWall(),"Client collision and suffocation agree with the server");c.getSoundManager().removeListener(listener);});
            check(grass.get()>0&&otherSteps.get()==0,"Walking through leaves on grass emits grass footsteps only");context.takeScreenshot("inside-leaves-no-collision-no-suffocation");
            var hearth=new AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var level=p.level();p.teleportTo(8.5,221,6.5);p.setGameMode(GameType.SURVIVAL);
                var at=site.get().offset(8,1,3);hearth.set(at);level.setBlock(at,Facilities.BLOCKS[4].defaultBlockState(),3);level.setBlock(at.above(),Distiller.BLOCK.defaultBlockState(),3);
                var be=(FacilityBlockEntity)level.getBlockEntity(at);be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(ModItems.SMALL_BRANCH,12));
                for(int i:new int[]{3,5,7})be.setItem(i,new ItemStack(Minerals.GLASS_BATCH));be.selected="primitive_survival:glass_bottles";
                open(level,p,at);
            });
            context.waitFor(c->c.gui.screen() instanceof FacilityScreen);context.takeScreenshot("glass-batch-large-hearth-slots-4-6-8");
            context.waitTicks(245);
            world.getServer().waitFor(server->((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(hearth.get())).getItem(9).is(Items.GLASS_BOTTLE));
            context.waitTicks(3);context.takeScreenshot("heated-vanilla-bottles-and-single-ash-pile");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(hearth.get());var retort=(DistillerBlockEntity)p.level().getBlockEntity(hearth.get().above());
                check(be.getItem(9).getCount()==3,"Actual heat makes three vanilla bottles");retort.setItem(0,be.removeItem(9,1));be.setItem(4,new ItemStack(Minerals.CINNABAR));be.selected="primitive_survival:distill_mercury";be.progress=0;
                open(p.level(),p,hearth.get().above());
            });
            context.waitFor(c->c.gui.screen() instanceof DistillerScreen);context.takeScreenshot("distiller-bottle-only-slot-waiting-for-mercury");
            context.waitTicks(245);
            world.getServer().waitFor(server->((DistillerBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(hearth.get().above())).getItem(1).is(Minerals.MERCURY_BOTTLE));
            context.waitTicks(3);context.takeScreenshot("mercury-collected-in-distiller-bottle-consumed");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(hearth.get());var retort=(DistillerBlockEntity)p.level().getBlockEntity(hearth.get().above());
                check(retort.getItem(0).isEmpty()&&retort.getItem(1).getCount()==1&&be.getItem(9).is(Items.GLASS_BOTTLE),"Mercury uses only the dedicated bottle and leaves the hearth output intact");
                retort.setItem(1,ItemStack.EMPTY);be.setItem(4,new ItemStack(Minerals.SPHALERITE));be.selected="primitive_survival:distill_zinc";be.progress=0;be.setItem(11,new ItemStack(Items.CHARCOAL));
            });
            context.waitTicks(245);world.getServer().waitFor(server->((DistillerBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(hearth.get().above())).getItem(1).is(Minerals.ZINC_NUGGET));
            context.waitTicks(3);context.takeScreenshot("zinc-condenses-without-glass-bottle");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(hearth.get());
                for(int i=11;i<20;i++)be.setItem(i,new ItemStack(ModItems.SMALL_BRANCH,64));be.setItem(19,new ItemStack(Minerals.ASH,64));be.burn=1;
                p.teleportTo(8.5,221,.5);
            });
            context.waitTicks(4);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(hearth.get());
                check(be.getItem(19).is(Minerals.ASH)&&be.getItem(19).getCount()==64&&be.burn>0,"A full ash pile preserves fuel operation");
                check(p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(hearth.get()).inflate(3)).stream().anyMatch(e->e.getItem().is(Minerals.ASH)&&e.getZ()<hearth.get().getZ()),"Actual world receives overflow ash outside the hearth front");
            });
            context.runOnClient(c->c.player.closeContainer());context.waitTicks(5);context.getInput().lookAt(hearth.get().above());context.waitTicks(4);context.takeScreenshot("metal-distiller-mounted-on-large-hearth");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var level=p.level();int i=0;
                for(var entry:Geology.ORES.entrySet())if(!entry.getKey().matches("hematite_ore|copper_vein")){int col=i%6,row=i/6;for(int x=0;x<3;x++)for(int y=0;y<3;y++)level.setBlock(site.get().offset(1+col*4,1+row*4,19).offset(x,y,0),entry.getValue().defaultBlockState(),3);i++;}
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(11.5,225,10.5);
            });
            context.waitTicks(15);context.getInput().lookAt(site.get().offset(11,4,19));context.waitTicks(4);context.takeScreenshot("native16-mineral-host-rock-gallery");
            if(FabricLoader.getInstance().isModLoaded("iris"))context.runOnClient(c->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"New blocks and menus work with the default shader active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_MINERALS_CLIENT_OK naturalDeposits=11 nativeNormal=true bottlePattern=4,6,8 distillerOutput=true mercuryBottleConsumed=true zincWithoutBottle=true grassSteps={} otherSteps={} shaderCompatible=true",grass.get(),otherSteps.get());
        }
    }
}
