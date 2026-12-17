package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Check baked vertices, saved orientations, and overlap repair on a real chunk reopen. */
public final class SurfaceRotationClientTest implements FabricClientGameTest {
    private static final BlockPos DISPLAY = new BlockPos(36, 190, 0);
    private static final BlockPos BOUNDARY = new BlockPos(15, 190, 0);
    private static final BlockPos PEBBLE = BOUNDARY.south(3);
    private static final BlockPos CROWDED = new BlockPos(14, 190, 7);
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static List<Block> blocks(){var list=new ArrayList<Block>(List.of(SurfaceResources.SMALL_BRANCH,SurfaceResources.MEDIUM_BRANCH,SurfaceResources.LARGE_BRANCH));for(int rock=0;rock<=GeologyPlan.STONE;rock++)list.add(SurfaceResources.pebble(rock));return list;}
    private static void baked(ClientGameTestContext c){c.runOnClient(mc->{
        int checked=0;var models=mc.getModelManager().getBlockStateModelSet();
        var covers=blocks();
        covers.add(Yews.BRANCHES);
        int flames=0;
        for(var block:covers)for(var state:block.getStateDefinition().getPossibleStates()){
            if(!SurfaceCoverBlock.burning(state))continue;
            var parts=new ArrayList<BlockStateModelPart>();
            models.get(state).collectParts(net.minecraft.util.RandomSource.create(1),parts);
            check(parts.size()==5,"Ground cover and four fire faces for "+state+" got "+parts.size());
            flames++;
        }
        check(flames==224,"All fourteen covers, eight orientations and two flame types");
        PrimitiveSurvival.LOGGER.info("SURFACE_FIRE_BAKED_OK states={}",flames);
        for(var block:blocks())for(int n=0;n<8;n++){
            var state=block.defaultBlockState().setValue(PebbleBlock.ROTATION,n);var model=models.get(state);check(model!=models.missingModel(),"Every orientation has a baked native model");
            var parts=new ArrayList<BlockStateModelPart>();model.collectParts(net.minecraft.util.RandomSource.create(1),parts);
            double[] min={1e9,1e9,1e9},max={-1e9,-1e9,-1e9};int vertices=0;var directions=new ArrayList<Direction>();directions.add(null);directions.addAll(List.of(Direction.values()));
            for(var part:parts)for(var direction:directions)for(var quad:part.getQuads(direction))for(int v=0;v<4;v++){var p=quad.position(v);for(int axis=0;axis<3;axis++){double x=axis==0?p.x():axis==1?p.y():p.z();min[axis]=Math.min(min[axis],x);max[axis]=Math.max(max[axis],x);}vertices++;}
            check(vertices>=24,"Native model contains all six cube faces");var box=state.getShape(mc.level,BlockPos.ZERO).bounds();double[] wantMin={box.minX,box.minY,box.minZ},wantMax={box.maxX,box.maxY,box.maxZ};
            for(int axis=0;axis<3;axis++)check(Math.abs(min[axis]-wantMin[axis])<.00001&&Math.abs(max[axis]-wantMax[axis])<.00001,"Actual baked model and pickup bounds align for "+block+" rotation="+n+" axis="+axis+" mesh="+Arrays.toString(min)+Arrays.toString(max)+" shape="+box);checked++;
        }check(checked==104,"All thirteen resources times eight orientations are covered");PrimitiveSurvival.LOGGER.info("SURFACE_NATIVE_BAKED_BOUNDS_OK states={}",checked);
    });}

    private static void legacyBranches(ServerLevel level) {
        for (var at : BlockPos.betweenClosed(BOUNDARY.offset(-5, -1, -3), CROWDED.offset(5, 2, 3))) {
            level.setBlockAndUpdate(at, at.getY() == BOUNDARY.getY()-1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        var large = SurfaceResources.LARGE_BRANCH.defaultBlockState().setValue(PebbleBlock.ROTATION, 0);
        level.setBlockAndUpdate(BOUNDARY, large);
        level.setBlockAndUpdate(BOUNDARY.east(), Blocks.OAK_LOG.defaultBlockState());
        level.setBlockAndUpdate(PEBBLE, large);
        level.setBlockAndUpdate(PEBBLE.east(), SurfaceResources.GRANITE.defaultBlockState());
        level.setBlockAndUpdate(CROWDED, large);
        for (int angle = 0; angle < 8; angle++) {
            level.setBlockAndUpdate(ringPosition(angle), SurfaceResources.SMALL_BRANCH.defaultBlockState()
                .setValue(PebbleBlock.ROTATION, angle));
        }
        check(level.getBlockState(BOUNDARY) == large && level.getBlockState(PEBBLE) == large
            && level.getBlockState(CROWDED) == large, "The saved fixture starts with overlapping branches");
    }

    private static BlockPos ringPosition(int angle) {
        double radians = angle * Math.PI / 4;
        return CROWDED.offset((int) Math.round(Math.cos(radians)), 0, (int) Math.round(Math.sin(radians)));
    }

    private static void checkLegacyRepair(ServerLevel level) {
        var byLog = level.getBlockState(BOUNDARY);
        var byPebble = level.getBlockState(PEBBLE);
        check(byLog.is(SurfaceResources.LARGE_BRANCH) && byLog.getValue(PebbleBlock.ROTATION) % 4 != 0
            && level.getBlockState(BOUNDARY.east()).is(Blocks.OAK_LOG), "The branch turns away from the log across a loaded chunk boundary");
        check(byPebble.is(SurfaceResources.LARGE_BRANCH) && byPebble.getValue(PebbleBlock.ROTATION) % 4 != 0
            && level.getBlockState(PEBBLE.east()).is(SurfaceResources.GRANITE), "The branch turns away from a non-colliding pebble");
        check(level.getBlockState(CROWDED).isAir(), "A large branch blocked in every direction moves from its old anchor");
        int moved = 0;
        for (var at : BlockPos.withinBoxByManhattanDistance(CROWDED, 2, 0, 2)) {
            if (level.getBlockState(at).is(SurfaceResources.LARGE_BRANCH)) moved++;
        }
        check(moved == 1, "Exactly one branch is moved to nearby ground");
        for (int angle = 0; angle < 8; angle++) {
            var small = level.getBlockState(ringPosition(angle));
            check(small.is(SurfaceResources.SMALL_BRANCH) && small.getValue(PebbleBlock.ROTATION) == angle,
                "The surrounding small branches keep their original positions and rotations");
        }
    }

    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var placed=new LinkedHashMap<BlockPos,Integer>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Eight surface resource directions");ui.setAllowCommands(true);}).create()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
                p.teleportTo(DISPLAY.getX(), DISPLAY.getY()+24, DISPLAY.getZ()+27);
            });
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();int row=0;
                for(var block:blocks()){for(int n=0;n<8;n++){var at=DISPLAY.offset((n-4)*3,0,(row-6)*3);p.level().setBlock(at.below(),Blocks.GRASS_BLOCK.defaultBlockState(),3);p.level().setBlock(at,block.defaultBlockState().setValue(PebbleBlock.ROTATION,n),3);placed.put(at,n);}row++;}
            });c.waitTicks(8);baked(c);c.getInput().lookAt(180,55);c.waitTicks(4);c.takeScreenshot("all-thirteen-resources-eight-directions");
            c.runOnClient(mc->mc.reloadResourcePacks());c.waitFor(mc->mc.gui.overlay()==null);baked(c);
            world.getServer().runOnServer(s -> legacyBranches(world.getConnection().getServerPlayer().level()));
            save=world.getWorldSave();
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();placed.forEach((at,rotation)->check(p.level().getBlockState(at).getValue(PebbleBlock.ROTATION)==rotation,"Native chunk save preserves every chosen orientation"));
                checkLegacyRepair(p.level());
                p.teleportTo(15.5, 201, 10);
            });baked(c);c.getInput().lookAt(180,59);c.waitTicks(8);c.takeScreenshot("large-branches-after-actual-disk-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SURFACE_ROTATION_CLIENT_OK nativeStates=104 bakedVertexBounds=true reload=true actualDiskReopen=true repairedAcrossChunks=true movedWhenCrowded=true");
    }
}
