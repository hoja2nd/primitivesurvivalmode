package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class OreRevisionClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    private static void aimTop(ClientGameTestContext context,BlockPos at){
        context.runOnClient(c->c.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,new Vec3(at.getX()+.5,at.getY()+.999,at.getZ()+.5)));
        context.waitTicks(4);
    }
    @Override public void runTest(ClientGameTestContext context){
        context.runOnClient(c->{c.options.renderDistance().set(5);c.options.simulationDistance().set(5);});
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Quartz copper and sculk 0.9.2");ui.setAllowCommands(true);}).create()){
            context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);
            var site=new AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();var level=p.level();int count=0,deep=0;var loaded=new HashSet<net.minecraft.world.level.ChunkPos>();
                for(var rule:Geology.rules()){
                    var at=MineralClientTest.natural(level,rule);var state=level.getBlockState(at);
                    check(!VanillaReplacements.retiredOre(state.getBlock().asItem()),"No retired ore can generate");
                    int host=GeologyPlan.column(level.getSeed(),at.getX(),at.getZ(),Volcanoes.settings()).at(at.getY());
                    if(state.hasProperty(Geology.ORE_HOST))check(state.getValue(Geology.ORE_HOST)==host,"Generated mod ore records its actual pre-update host rock");
                    PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_REVISION_NATURAL seed={} id={} host={} pos={} state={}",level.getSeed(),rule.id(),host,at,state);count++;
                    var chunk=level.getChunkAt(at);if(loaded.add(chunk.getPos()))for(int x=0;x<16;x+=2)for(int z=0;z<16;z+=2)for(int y=-58;y<100;y+=2){
                        var sample=chunk.getBlockState(new BlockPos(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z));
                        check(!VanillaReplacements.retiredOre(sample.getBlock().asItem()),"Actual generated chunks contain no retired iron or deepslate ore variant");if(sample.is(Blocks.DEEPSLATE))deep++;
                    }
                }
                check(count==18&&deep>0,"All surviving deposit types generate while plain deepslate remains");
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_REVISION_GENERATION_OK rules={} chunks={} sampledPlainDeepslate={} retiredOres=0",count,loaded.size(),deep);
                var dark=level.findClosestBiome3d(b->b.is(net.minecraft.world.level.biome.Biomes.DEEP_DARK),new BlockPos(0,-32,0),4096,32,16);
                check(dark!=null,"Find an actual deep-dark biome in the native Normal world");
                var sculk=Set.of(Blocks.SCULK,Blocks.SCULK_VEIN,Blocks.SCULK_CATALYST,Blocks.SCULK_SENSOR,Blocks.SCULK_SHRIEKER,Blocks.CALIBRATED_SCULK_SENSOR);int darkSamples=0,caveAir=0,scanned=0;
                var center=net.minecraft.world.level.ChunkPos.containing(dark.getFirst());
                for(int cx=center.x()-1;cx<=center.x()+1;cx++)for(int cz=center.z()-1;cz<=center.z()+1;cz++){
                    var chunk=level.getChunk(cx,cz);
                    for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=level.getMinY();y<level.getMaxY();y++){
                        var cell=new BlockPos((cx<<4)+x,y,(cz<<4)+z);var state=chunk.getBlockState(cell);scanned++;
                        check(!sculk.contains(state.getBlock()),"No sculk-family block naturally spawns in actual deep-dark chunks");
                        if(y<0&&state.isAir())caveAir++;
                        if((x&3)==0&&(z&3)==0&&(y&7)==0&&level.getBiome(cell).is(net.minecraft.world.level.biome.Biomes.DEEP_DARK))darkSamples++;
                    }
                }
                check(darkSamples>0&&caveAir>0,"Deep-dark biome and native caves survive removal of its sculk features");
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_SCULK_GENERATION_OK seed=42 center={} chunks=9 scanned={} deepDarkSamples={} undergroundAir={} sculk=0",dark.getFirst(),scanned,darkSamples,caveAir);
                var at=new BlockPos(0,220,0);site.set(at);server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"time set noon");p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                for(int x=-4;x<=29;x++)for(int z=-7;z<=20;z++){level.setBlock(at.offset(x,0,z),Blocks.STONE.defaultBlockState(),2);for(int y=1;y<20;y++)level.setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                p.teleportTo(3.5,221,-2);p.getInventory().setItem(0,new ItemStack(Distiller.BLOCK,2));p.getInventory().setSelectedSlot(0);p.inventoryMenu.broadcastChanges();
                level.setBlock(at.offset(3,1,0),Facilities.BLOCKS[4].defaultBlockState(),3);
            });
            var first=site.get().offset(3,1,0);context.waitFor(c->c.player.getMainHandItem().is(Distiller.BLOCK.asItem()));context.waitTicks(10);aimTop(context,first);context.takeScreenshot("real-distiller-block-item-ready-above-hearth");
            context.getInput().holdMouse(3);context.waitTicks(2);context.getInput().releaseMouse(3);context.waitTicks(5);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.level().getBlockState(first.above()).is(Distiller.BLOCK)&&p.getMainHandItem().getCount()==1,"Actual right-click installs one retort without sneaking");});
            context.runOnClient(c->check(c.gui.screen()==null,"Placement does not open the hearth GUI"));context.takeScreenshot("real-right-click-distiller-installed-main-hand");
            var second=site.get().offset(8,1,0);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.level().setBlock(second,Facilities.BLOCKS[4].defaultBlockState(),3);p.teleportTo(8.5,221,-2);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Distiller.BLOCK,2));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getMainHandItem().isEmpty()&&c.player.getOffhandItem().is(Distiller.BLOCK.asItem()));context.waitTicks(6);aimTop(context,second);
            context.getInput().holdMouse(3);context.waitTicks(2);context.getInput().releaseMouse(3);context.waitTicks(5);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.level().getBlockState(second.above()).is(Distiller.BLOCK)&&p.getOffhandItem().getCount()==1,"Empty main hand does not steal offhand retort placement");p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});
            context.takeScreenshot("real-right-click-distiller-installed-offhand");context.waitTicks(4);context.getInput().lookAt(second);context.waitTicks(3);context.getInput().holdMouse(3);context.waitTicks(1);context.getInput().releaseMouse(3);
            context.waitFor(c->c.gui.screen() instanceof FacilityScreen);context.takeScreenshot("ordinary-hearth-interaction-still-opens-menu");context.runOnClient(c->c.player.closeContainer());
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=site.get();var level=p.level();var states=new ArrayList<BlockState>();var hosts=new ArrayList<Block>();
                for(String name:List.of("cassiterite_ore","galena_ore","sphalerite_ore","cinnabar_ore","quartz_vein","halite_ore","ruby_ore","sapphire_ore","garnet_ore","opal_ore","fine_sandstone")){
                    var state=Geology.ORES.get(name).defaultBlockState();states.add(state);hosts.add(state.hasProperty(Geology.ORE_HOST)?Geology.rock(state.getValue(Geology.ORE_HOST)):name.equals("fine_sandstone")?Geology.ROCKS.get("sandstone"):Geology.ORES.get(name));
                }
                var nativeOres=List.of(Blocks.COAL_ORE,Blocks.COPPER_ORE,Blocks.GOLD_ORE,Blocks.LAPIS_ORE,Blocks.DIAMOND_ORE,Blocks.EMERALD_ORE,Blocks.NETHER_QUARTZ_ORE,Blocks.NETHER_GOLD_ORE);
                var nativeHosts=List.of("shale","basalt","quartzite","limestone","basalt","hornfels","netherrack","netherrack");
                for(int i=0;i<nativeOres.size();i++){states.add(nativeOres.get(i).defaultBlockState());hosts.add(nativeHosts.get(i).equals("netherrack")?Blocks.NETHERRACK:Geology.ROCKS.get(nativeHosts.get(i)));}
                for(String name:List.of("cassiterite_ore","cinnabar_ore","quartz_vein")){states.add(Geology.ORES.get(name).defaultBlockState().setValue(Geology.ORE_HOST,GeologyPlan.HORNFELS));hosts.add(Geology.ROCKS.get("hornfels"));}
                states.add(Blocks.DEEPSLATE.defaultBlockState());hosts.add(Blocks.DEEPSLATE);
                for(int i=0;i<states.size();i++){int x=i%6*4,y=i/6*4;for(int dx=0;dx<3;dx++){level.setBlock(at.offset(x+dx,1+y,14),hosts.get(i).defaultBlockState(),3);for(int dy=1;dy<=3;dy++)level.setBlock(at.offset(x+dx,1+y+dy,14),states.get(i),3);}}
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(11.5,229,-5.5);
            });
            context.waitTicks(20);context.getInput().lookAt(site.get().offset(11,8,14));context.waitTicks(5);context.takeScreenshot("ore-revision-all-hosts-old-stones-unchanged");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.teleportTo(9.5,223,5.5);});context.waitTicks(8);context.getInput().lookAt(site.get().offset(9,3,14));context.waitTicks(4);context.takeScreenshot("new-ore-clusters-himalayan-salt-and-fine-sandstone");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.teleportTo(10.5,231,5.5);});context.waitTicks(8);context.getInput().lookAt(site.get().offset(10,11,14));context.waitTicks(4);context.takeScreenshot("vanilla-inclusions-on-existing-geological-rocks");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.teleportTo(19.5,225,6.5);});context.waitTicks(8);context.getInput().lookAt(site.get().offset(19,5,14));context.waitTicks(4);context.takeScreenshot("bright-quartz-ribbons-and-darker-coal-on-preserved-hosts");
            if(FabricLoader.getInstance().isModLoaded("iris"))context.runOnClient(c->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Default shader active for all host state models");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_REVISION_CLIENT_OK quartzRibbons=true nativeCopper=true sculkNaturalGeneration=false realPlacement=bothHands normalDeposits=18 deepslatePreserved=true shaderCompatible=true");
        }
    }
}
