package dev.primitivesurvival.world;

import dev.primitivesurvival.brewing.HerbPlants;
import dev.primitivesurvival.brewing.HerbTrees;
import dev.primitivesurvival.equipment.FiberBed;
import dev.primitivesurvival.records.RecordShelves;
import dev.primitivesurvival.tribes.CampStandard;
import java.util.List;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;

/** Copying block properties does not copy the fire block's ignition and burn odds. */
public final class TreeFire {
    private TreeFire() {}

    public static boolean wetTrough(BlockState state) {
        return state.getBlock() instanceof LogTroughs.Trough && state.getValue(LogTroughs.LEVEL)>0;
    }

    public static boolean canIgnite(BlockState state) {
        if (!state.getFluidState().isEmpty()) return false;
        var entry=FlammableBlockRegistry.getDefaultInstance().get(state.getBlock());
        return entry!=null && entry.getIgniteOdds()>0;
    }

    public static void initialize() {
        var fire = FlammableBlockRegistry.getDefaultInstance();
        for (var log : List.of(Yews.LOG, Pines.LOG, HerbPlants.WILLOW_LOG, HerbTrees.TEA_LOG, HerbTrees.COCA_LOG)) {
            fire.add(log, 5, 5);
        }
        for (var stripped : WoodStripping.STRIPPED.values()) {
            fire.add(stripped, 5, 5);
        }
        for (var planks : List.of(Yews.PLANKS, Pines.PLANKS, Yews.WILLOW_PLANKS, HerbTrees.TEA_PLANKS, HerbTrees.COCA_PLANKS)) {
            fire.add(planks, 5, 20);
        }
        for (var shelf : RecordShelves.BLOCKS.values()) fire.add(shelf, 30, 20);
        for (var trough : LogTroughs.BY_LOG.values()) fire.add(trough, 5, 5);
        fire.add(CampStandard.BLOCK, 5, 20);
        fire.add(FiberBed.BLOCK, 5, 20);
        for (var branch : List.of(SurfaceResources.SMALL_BRANCH, SurfaceResources.MEDIUM_BRANCH,
                                  SurfaceResources.LARGE_BRANCH, Yews.BRANCHES)) {
            fire.add(branch, 5, 20);
        }
        for (var leaves : List.of(Yews.LEAVES, Pines.LEAVES, HerbPlants.WILLOW_LEAVES,
                                  HerbTrees.TEA_LEAVES, HerbTrees.COCA_LEAVES)) {
            fire.add(leaves, 30, 60);
        }
    }
}
