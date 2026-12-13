package dev.primitivesurvival.fire;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class GlowBerryLights {
    public static final int RIPE_LIGHT = 7;

    private GlowBerryLights() {}

    public static void initialize() {
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk, fresh) -> {
            if (fresh) return;
            // Saved chunks can still contain block-light data from before the brightness change.
            var engine = world.getLightEngine();
            var blockLight = engine.getLayerListener(LightLayer.BLOCK);
            chunk.findBlocks(state -> (state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT))
                && state.getValue(BlockStateProperties.BERRIES), (pos, state) -> {
                    if (blockLight.getLightValue(pos) > RIPE_LIGHT) engine.checkBlock(pos.immutable());
                });
        });
    }
}
