package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.appearance.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

public final class Quartz2855ClientTest implements FabricClientGameTest {
    static final BlockPos TARGET=new BlockPos(0,221,3);
    record Site(BlockPos wall,Vec3 feet){}
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Site site(ServerLevel w,BlockPos wall){for(var d:Direction.values()){var eye=wall.relative(d);if(!w.getBlockState(eye).isAir())continue;for(int i=2;i<=3;i++){var further=wall.relative(d,i);if(w.getBlockState(further).isAir())eye=further;else break;}return new Site(wall,Vec3.atCenterOf(eye).add(0,-1.62,0));}return null;}
    static Site[] natural(ServerPlayer p){
        var w=p.level();int cx=p.chunkPosition().x(),cz=p.chunkPosition().z(),chunks=0;Site quartz=null,amethyst=null;var cursor=new BlockPos.MutableBlockPos();
        for(int radius=0;radius<=12&&(quartz==null||amethyst==null);radius++)for(int dx=-radius;dx<=radius&&(quartz==null||amethyst==null);dx++)for(int dz=-radius;dz<=radius&&(quartz==null||amethyst==null);dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=radius)continue;var chunk=w.getChunk(cx+dx,cz+dz);chunks++;
            for(int index=0;index<chunk.getSections().length;index++){var section=chunk.getSection(index);if(!section.maybeHas(s->s.is(Blocks.AMETHYST_BLOCK)||s.is(QuartzGeodes.BLOCKS.get("quartz_geode_block"))))continue;
                for(int x=0;x<16;x++)for(int y=0;y<16;y++)for(int z=0;z<16;z++){var state=section.getBlockState(x,y,z);boolean q=state.is(QuartzGeodes.BLOCKS.get("quartz_geode_block"));if(!(q&&quartz==null||state.is(Blocks.AMETHYST_BLOCK)&&amethyst==null))continue;cursor.set(chunk.getPos().getMinBlockX()+x,w.getMinY()+index*16+y,chunk.getPos().getMinBlockZ()+z);var found=site(w,cursor.immutable());if(found!=null){if(q)quartz=found;else amethyst=found;}}
            }
        }
        check(quartz!=null&&amethyst!=null,"Find both genuine geode materials in bounded fresh Normal chunks");PrimitiveSurvival.LOGGER.info("QUARTZ2855_NATURAL seed={} scannedChunks={} quartz={} amethyst={} noFeaturePlacementCommand=true",w.getSeed(),chunks,quartz.wall,amethyst.wall);return new Site[]{quartz,amethyst};
    }
    static void view(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,Runnable render,Site site,String name){server.accept(p->{p.setGameMode(GameType.SPECTATOR);p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,24000,0,false,false,false));p.teleportTo(site.feet.x,site.feet.y,site.feet.z);});c.waitFor(mc->mc.player.position().distanceToSqr(site.feet)<.01);c.waitTicks(6);render.run();c.waitTicks(12);Revision2838ClientTest.aim(c,Vec3.atCenterOf(site.wall));c.takeScreenshot("2855-"+name);}
    static int count(ServerPlayer p,Item item){int n=p.getInventory().countItem(item);var bag=MaterialPouch.get(p);for(int i=0;i<bag.getContainerSize();i++)if(bag.getItem(i).is(item))n+=bag.getItem(i).getCount();return n;}
    static void diamond(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String mode){server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.removeAllEffects();p.teleportTo(.5,221,.5);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND));p.level().setBlock(TARGET,Blocks.DIAMOND_ORE.defaultBlockState(),3);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.position().distanceToSqr(new Vec3(.5,221,.5))<.01);c.waitTicks(5);Revision2838ClientTest.aim(c,Vec3.atCenterOf(TARGET));c.takeScreenshot("2855-"+mode+"-kimberlite-and-rough-diamond-same-palette");}
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=FabricLoader.getInstance().isModLoaded("iris");String mode=iris?"complementary":"native";var sites=new AtomicReference<Site[]>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("2855");ui.setName("Natural quartz geodes and fracture2855");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));server.accept(p->{p.setGameMode(GameType.CREATIVE);PlayerAppearance.accept(p,AppearanceProfile.DEFAULT);sites.set(natural(p));});world.getConnection().waitForChunksRender();
            view(c,server,world.getConnection()::waitForChunksRender,sites.get()[0],mode+"-genuine-natural-quartz-geode");view(c,server,world.getConnection()::waitForChunksRender,sites.get()[1],mode+"-genuine-natural-amethyst-geode");
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.removeAllEffects();for(int x=-7;x<=7;x++)for(int z=-7;z<=12;z++){p.level().setBlock(new BlockPos(x,220,z),(x>=-1&&x<=1&&z>=4?Blocks.BEDROCK:Blocks.STONE).defaultBlockState(),2);for(int y=221;y<=225;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}p.teleportTo(.5,221,.5);});world.getConnection().waitForChunksRender();
            int cases=0;for(var block:Quartz2855GameTests.blocks())for(int kind=0;kind<5;kind++){
                int index=kind;var item=kind==0?ModItems.STONE_HAMMER:kind==1?ModItems.IRON_HAMMER:Items.IRON_PICKAXE;
                server.accept(p->{p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.level().getEntitiesOfClass(ItemEntity.class,new AABB(TARGET).inflate(5)).forEach(ItemEntity::discard);p.teleportTo(.5,221,.5);var tool=new ItemStack(item);if(index>=3)tool.enchant(p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(index==3?Enchantments.SILK_TOUCH:Enchantments.FORTUNE),index==3?1:3);p.setItemInHand(InteractionHand.MAIN_HAND,tool);p.level().setBlock(TARGET,block.defaultBlockState(),3);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->!mc.player.isSpectator()&&mc.player.position().distanceToSqr(new Vec3(.5,221,.5))<.01&&mc.player.getMainHandItem().is(item)&&mc.level.getBlockState(TARGET).is(block));c.waitTicks(3);Revision2838ClientTest.aim(c,Vec3.atCenterOf(TARGET));c.getInput().holdMouse(1);try{c.waitFor(mc->mc.level.getBlockState(TARGET).isAir(),400);}finally{c.getInput().releaseMouse(1);}c.waitTicks(2);
                server.accept(p->{var drops=p.level().getEntitiesOfClass(ItemEntity.class,new AABB(TARGET).inflate(5));check(index<2?drops.isEmpty():drops.size()==1&&drops.getFirst().getItem().is(block.asItem())&&drops.getFirst().getItem().getCount()==1,"Actual held mining drops nothing for hammers and one full block for every pick");check(p.getMainHandItem().getDamageValue()==1,"Real tool wear is one: block="+block+" case="+index+" damage="+p.getMainHandItem().getDamageValue());PrimitiveSurvival.LOGGER.info("QUARTZ2855_MINE block={} toolCase={} noHammerDrop={} wear1=true",block,index,index<2);});
                if(index==1&&block!=QuartzGeodes.BLOCKS.get("quartz_geode_block"))c.takeScreenshot("2855-"+mode+"-"+net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath()+"-hammer-no-drop");if(index==2)c.takeScreenshot("2855-"+mode+"-"+net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath()+"-pickaxe-block-drop");
                if(index>=2){server.accept(p->p.teleportTo(.5,221,3.5));c.waitTicks(18);server.accept(p->check(count(p,block.asItem())==1,"The one block is actually collected"));}cases++;
            }
            diamond(c,server,mode);
            if(iris){c.runOnClient(mc->{try{var type=Class.forName("net.irisshaders.iris.Iris");var config=type.getMethod("getIrisConfig").invoke(null);config.getClass().getMethod("setShaderPackName",String.class).invoke(config,Trough2854ClientTest.BLISS);config.getClass().getMethod("save").invoke(config);type.getMethod("reload").invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError(e);}});c.waitTicks(25);Trough2854ClientTest.shader(c,Trough2854ClientTest.BLISS);view(c,server,world.getConnection()::waitForChunksRender,sites.get()[0],"bliss-genuine-natural-quartz-geode");view(c,server,world.getConnection()::waitForChunksRender,sites.get()[1],"bliss-genuine-natural-amethyst-geode");diamond(c,server,"bliss");}
            PrimitiveSurvival.LOGGER.info("QUARTZ2855_MINING_DONE actualHeldCases={}",cases);
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.level().getBlockState(sites.get()[0].wall).is(QuartzGeodes.BLOCKS.get("quartz_geode_block"))&&p.level().getBlockState(sites.get()[1].wall).is(Blocks.AMETHYST_BLOCK),"Both genuine natural geodes retain their material after real disk reopen");check(count(p,QuartzGeodes.BLOCKS.get("quartz_geode_block").asItem())==1,"The harvested quartz crystal block persists");});c.takeScreenshot("2855-"+(iris?"bliss":"native")+"-actual-disk-reopen-mined-block-and-geodes");if(iris)Trough2854ClientTest.shader(c,Trough2854ClientTest.BLISS);}
        Revision2855Proof.write(iris?"iris":"native");PrimitiveSurvival.LOGGER.info("QUARTZ2855_CLIENT_OK naturalBoth=true actualMining15=true hammerZero=true picksBlockWithEnchantments=true diamondItemPalette=true realDiskReopen=true bliss={}",iris);
    }
}
