package dev.primitivesurvival.furnace;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
public interface FurnaceAccess {
    ContainerData primitive$data();
    String primitive$recipe();
    void primitive$recipe(String value);
    int primitive$duration(ServerLevel level, ItemStack fuel);
}
