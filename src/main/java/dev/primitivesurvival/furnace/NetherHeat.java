package dev.primitivesurvival.furnace;

import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

public final class NetherHeat {
    public static final BooleanProperty SOUL = BooleanProperty.create("soul_fire");
    private NetherHeat() {}

    public static boolean soul(ItemStack fuel) {
        return fuel.is(Items.SOUL_SAND) || fuel.is(Items.SOUL_SOIL);
    }

    public static BlockState state(BlockState state,boolean lit,boolean soul) {
        return state.setValue(BlockStateProperties.LIT,lit).setValue(SOUL,lit && soul);
    }
}
