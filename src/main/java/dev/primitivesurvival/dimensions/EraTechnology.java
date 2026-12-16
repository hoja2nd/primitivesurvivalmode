package dev.primitivesurvival.dimensions;

import java.util.Set;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import static net.minecraft.world.level.block.Blocks.*;

/** Shared by new ruins, survival placement and the server recipe catalog. */
public final class EraTechnology {
    private EraTechnology() {}
    private static final Set<Block> DEVICES=Set.of(
        REDSTONE_WIRE,REDSTONE_BLOCK,REDSTONE_TORCH,REDSTONE_WALL_TORCH,REPEATER,COMPARATOR,
        PISTON,STICKY_PISTON,PISTON_HEAD,MOVING_PISTON,OBSERVER,DROPPER,DISPENSER,REDSTONE_LAMP,
        LEVER,IRON_DOOR,IRON_TRAPDOOR,HOPPER,CRAFTER,DAYLIGHT_DETECTOR,TRIPWIRE_HOOK,TRIPWIRE,
        TARGET,DETECTOR_RAIL,POWERED_RAIL,ACTIVATOR_RAIL,NOTE_BLOCK,TRAPPED_CHEST,
        SCULK_SENSOR,CALIBRATED_SCULK_SENSOR);

    public static boolean restricted(Block block) {
        return DEVICES.contains(block) || block instanceof ButtonBlock
            || block instanceof BasePressurePlateBlock || block instanceof CopperBulbBlock;
    }

    public static boolean deviceOutput(Item item) {
        // Loose ingredients remain ordinary inventory items.
        return item!=Items.STRING && item!=Items.REDSTONE && item instanceof BlockItem block && restricted(block.getBlock());
    }
}
