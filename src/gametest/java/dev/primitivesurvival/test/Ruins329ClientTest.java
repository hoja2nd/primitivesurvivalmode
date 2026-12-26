package dev.primitivesurvival.test;

import dev.primitivesurvival.dimensions.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.*;
import java.util.*;

public final class Ruins329ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    private static BlockPos inspect(ServerPlayer p){
        var w=p.level();
        var biomes=w.getServer().getLevel(Level.NETHER).getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        check(biomes.stream().anyMatch(b->b.is(net.minecraft.world.level.biome.Biomes.WARPED_FOREST)),"Warped forest");
        for(var biome:biomes){
            var spawns=biome.value().getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,
                net.minecraft.world.level.biome.MobSpawnSettings.EMPTY);
            for(var group:net.minecraft.world.entity.MobCategory.values())
                check(spawns.getMobsToSpawn(group).unwrap().stream().noneMatch(e->e.value().type()==net.minecraft.world.entity.EntityTypes.ENDERMAN),"No nether endermen "+biome);
        }
        System.out.println("RUIN_NETHER_BIOMES "+biomes.stream().map(b->b.unwrapKey().orElseThrow().identifier()).toList());
        var start=DimensionClientTest.locate(w,BuiltinStructures.STRONGHOLD,BlockPos.ZERO);
        var target=w.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED,BlockPos.ZERO,100,false);
        check(target!=null&&ChunkPos.containing(target).equals(start.getChunkPos()),"Eye target");
        check(start.getPieces().size()==1&&start.getPieces().getFirst() instanceof EndRuin,"Only a ruin");
        var ruin=(EndRuin)start.getPieces().getFirst();
        var center=ruin.center();
        int frames=0,bricks=0,cracked=0;
        var columns=new HashSet<Integer>();
        for(var pos:BlockPos.betweenClosedStream(ruin.getBoundingBox()).map(BlockPos::immutable).toList()){
            var state=w.getBlockState(pos);
            check(!state.is(Blocks.SPAWNER)&&!state.is(Blocks.BOOKSHELF)&&!state.is(Blocks.CHEST)
                &&!state.is(Blocks.END_PORTAL)&&!(state.getBlock() instanceof BaseTorchBlock),"Later facility "+pos);
            if(state.is(Blocks.END_PORTAL_FRAME))frames++;
            if(state.is(Blocks.CRACKED_STONE_BRICKS))cracked++;
            if(state.is(Blocks.STONE_BRICKS)||state.is(Blocks.CHISELED_STONE_BRICKS)||state.is(Blocks.MOSSY_STONE_BRICKS))bricks++;
        }
        for(var d:Direction.Plane.HORIZONTAL)for(int i=-1;i<=1;i++){
            var at=center.relative(d,2).relative(d.getClockWise(),i);
            var state=w.getBlockState(at);
            check(w.getBlockState(at.below()).isSolidRender()&&w.getBlockState(at.below(2)).isSolidRender(),
                "Frame touches floor "+at);
            check(state.is(Blocks.END_PORTAL_FRAME)&&!state.getValue(EndPortalFrameBlock.HAS_EYE)
                &&state.getValue(EndPortalFrameBlock.FACING)==d.getOpposite()&&w.isEmptyBlock(at.above()),"Frame "+at+" "+state);
        }
        for(var at:BlockPos.betweenClosed(center.offset(-1,0,-1),center.offset(1,1,1)))check(w.isEmptyBlock(at),"Clear 3x3");
        for(int z=-5;z<=5;z++)for(int x=-5;x<=5;x++){
            int h=0;
            for(int y=0;y<=5;y++)if(w.getBlockState(center.offset(x,y,z)).is(Blocks.CRACKED_STONE_BRICKS))h++;
            columns.add(h);
        }
        check(frames==12&&cracked>bricks&&columns.size()>=3,"Ruin shape frames="+frames+" cracked="+cracked+" bricks="+bricks+" heights="+columns);
        System.out.println("RUIN329 seed="+w.getSeed()+" center="+center+" frames="+frames+" cracked="+cracked+" other="+bricks+" heights="+columns);
        p.setGameMode(GameType.SPECTATOR);
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,4000,0,false,false));
        p.teleportTo(center.getX()+.5,center.getY()+2.65,center.getZ()+4.15);
        return center;
    }
    private static void checkCavern(ServerLevel w,BlockPos center){
        var start=DimensionClientTest.locate(w,BuiltinStructures.STRONGHOLD,BlockPos.ZERO);
        var ruin=(EndRuin)start.getPieces().getFirst();
        for(var d:Direction.Plane.HORIZONTAL)for(int i=-1;i<=1;i++){
            var at=center.relative(d,2).relative(d.getClockWise(),i);
            w.setBlock(at.below(8),Blocks.STONE.defaultBlockState(),2);
            for(int depth=1;depth<8;depth++)w.setBlock(at.below(depth),Blocks.CAVE_AIR.defaultBlockState(),2);
        }
        ruin.postProcess(w,w.structureManager(),w.getChunkSource().getGenerator(),w.getRandom(),
            ruin.getBoundingBox(),start.getChunkPos(),center);
        for(var d:Direction.Plane.HORIZONTAL)for(int i=-1;i<=1;i++){
            var at=center.relative(d,2).relative(d.getClockWise(),i);
            for(int depth=1;depth<=8;depth++)check(w.getBlockState(at.below(depth)).isSolidRender(),"Unsupported "+at+" depth="+depth);
            check(w.getBlockState(at.below(8)).is(Blocks.STONE),"Foundation stops at stone");
        }
        System.out.println("RUIN_FLOOR_OK frames=12 voidDepth=7 stoneIntact=true");
    }
    private static void contact(ServerPlayer p,BlockPos at){
        p.setPortalCooldown(0);
        p.teleportTo(at.getX()+.5,at.getY()+.95,at.getZ()+.5);
    }
    private static void open(ServerPlayer p,BlockPos center){
        var w=p.level();
        var frame=center.north(2);
        p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(center.getX()+.5,center.getY(),center.getZ()+.5);
        for(var hand:InteractionHand.values()){
            var stack=new ItemStack(Items.ENDER_EYE,12);
            p.setItemInHand(hand,stack);
            check(stack.useOn(new UseOnContext(p,hand,new BlockHitResult(Vec3.atCenterOf(frame),Direction.UP,frame,false)))==InteractionResult.FAIL
                &&stack.getCount()==12&&!w.getBlockState(frame).getValue(EndPortalFrameBlock.HAS_EYE),"Preserve eye "+hand);
        }
        p.setGameMode(GameType.CREATIVE);
        p.teleportTo(center.getX()+.5,center.getY()+1,center.getZ()+2.5);
        for(var d:Direction.Plane.HORIZONTAL)for(int i=-1;i<=1;i++){
            var at=center.relative(d,2).relative(d.getClockWise(),i);
            p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));
        }
        for(var at:BlockPos.betweenClosed(center.offset(-1,0,-1),center.offset(1,0,1)))check(w.getBlockState(at).is(Blocks.END_PORTAL),"Active 3x3");
        p.setGameMode(GameType.SURVIVAL);
        contact(p,center);
    }
    private static void blocked(ServerPlayer p,BlockPos at){
        check(p.level().dimension()==Level.OVERWORLD&&p.level().getBlockState(at).is(Blocks.END_PORTAL)
            &&p.onGround()&&Math.abs(p.getY()-at.getY()-.75)<.01
            &&p.getOffhandItem().is(Items.ENDER_EYE)&&p.getOffhandItem().getCount()==12,"Survival stays home with eyes");
        check(((EndPortalBlock)Blocks.END_PORTAL).getPortalDestination(p.level(),p,at)==null,"No destination");
        var end=p.level().getServer().getLevel(Level.END);
        check(p.teleport(new TeleportTransition(end,new Vec3(100,55,0),Vec3.ZERO,0,0,TeleportTransition.DO_NOTHING))==null,"No fallback entry");
    }
    private static void home(ClientGameTestContext c,TestSingleplayerContext w,boolean survival){
        c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.END&&mc.gui.overlay()==null,900);
        w.getServer().runOnServer(s->{
            var p=w.getConnection().getServerPlayer();
            p.seenCredits=true;
            if(survival)p.setGameMode(GameType.SURVIVAL);
            DimensionRules.ensureExit(p.level());
            contact(p,DimensionRules.exitPosition(p.level()).east());
        });
        c.waitFor(mc->mc.level!=null&&mc.level.dimension()==Level.OVERWORLD&&mc.gui.overlay()==null,900);
    }
    @Override public void runTest(ClientGameTestContext c){
        for(String seed:List.of("42","2873","31029")){
            TestWorldSave save;
            BlockPos at;
            try(var w=c.worldBuilder().adjustSettings(ui->{
                ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setGenerateStructures(true);ui.setSeed(seed);
                ui.setName("Ruin "+seed);ui.setAllowCommands(true);
            }).create()){
                w.getConnection().waitForChunksRender();
                save=w.getWorldSave();
                at=w.getServer().computeOnServer(s->inspect(w.getConnection().getServerPlayer()));
                c.waitTicks(15);
                c.getInput().lookAt(180,43);
                w.getConnection().waitForChunksRender();
                c.waitTicks(30);
                c.takeScreenshot("329-ruin-"+seed);
                if(seed.equals("2873"))w.getServer().runOnServer(s->checkCavern(s.overworld(),at));
                if(!seed.equals("42"))continue;
                w.getServer().runOnServer(s->open(w.getConnection().getServerPlayer(),at));
                c.waitTicks(50);
                w.getServer().runOnServer(s->blocked(w.getConnection().getServerPlayer(),at));
            }
            try(var w=save.open()){
                w.getConnection().waitForChunksRender();
                c.waitTicks(50);
                w.getServer().runOnServer(s->{
                    var p=w.getConnection().getServerPlayer();
                    blocked(p,at);
                    check(DimensionClientTest.locate(p.level(),BuiltinStructures.STRONGHOLD,BlockPos.ZERO).getPieces().getFirst() instanceof EndRuin,"Saved ruin");
                    p.setGameMode(GameType.CREATIVE);contact(p,at);
                });
                home(c,w,false);
                w.getServer().runOnServer(s->{
                    var p=w.getConnection().getServerPlayer();
                    p.setGameMode(GameType.SURVIVAL);
                    s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),"execute in minecraft:the_end run tp "+p.getScoreboardName()+" 100 50 0");
                    check(p.level().dimension()==Level.END,"Command exemption");
                });
                home(c,w,true);
                System.out.println("RUIN329_TRAVEL savedPortalBlocked=true creativeRoundTrip=true admin=true survivalReturn=true");
            }
        }
    }
}
