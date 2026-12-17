package dev.primitivesurvival.world;

import dev.primitivesurvival.brewing.HerbPlants;
import dev.primitivesurvival.brewing.HerbTrees;
import java.util.List;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;

/** Copying block properties does not copy the fire block's ignition and burn odds. */
public final class TreeFire {
    private TreeFire() {}

    public static void initialize() {
        var fire = FlammableBlockRegistry.getDefaultInstance();
        for (var log : List.of(Yews.LOG, Pines.LOG, HerbPlants.WILLOW_LOG, HerbTrees.TEA_LOG, HerbTrees.COCA_LOG)) {
            fire.add(log, 5, 5);
        }
        for (var stripped : WoodStripping.STRIPPED.values()) {
            fire.add(stripped, 5, 5);
        }
        for (var planks : List.of(Yews.PLANKS, Pines.PLANKS, Yews.WILLOW_PLANKS)) {
            fire.add(planks, 5, 20);
        }
        for (var leaves : List.of(Yews.LEAVES, Pines.LEAVES, HerbPlants.WILLOW_LEAVES,
                                  HerbTrees.TEA_LEAVES, HerbTrees.COCA_LEAVES)) {
            fire.add(leaves, 30, 60);
        }
    }
}
