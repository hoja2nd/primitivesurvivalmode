package dev.primitivesurvival.equipment;

import dev.primitivesurvival.PrimitiveSurvival;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Uses the native two-block bed, sleeping, respawn and dimension rules. */
public final class FiberBed {
    private static final Identifier ID=Identifier.fromNamespaceAndPath(PrimitiveSurvival.MOD_ID,"fiber_bed");
    public static final BedBlock BLOCK=Registry.register(BuiltInRegistries.BLOCK,ID,new BedBlock(DyeColor.BROWN,
        BlockBehaviour.Properties.ofFullCopy(Blocks.BED.brown()).setId(ResourceKey.create(Registries.BLOCK,ID))));
    public static final Item ITEM=Registry.register(BuiltInRegistries.ITEM,ID,new BlockItem(BLOCK,
        new Item.Properties().setId(ResourceKey.create(Registries.ITEM,ID)).stacksTo(1).useBlockDescriptionPrefix()));
    public static void initialize(){}
    private FiberBed(){}
}
