package dev.primitivesurvival.world;

import dev.primitivesurvival.records.RecordShelves;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import java.util.Set;

/** Pale gardens are replaced and the Nether cannot be opened in this era. IDs stay registered. */
public final class SurvivalWoods {
    public static boolean obtainable(String wood){return !Set.of("pale_oak","crimson","warped","bamboo").contains(wood);}
    public static boolean visible(Item item){
        if(!(item instanceof BlockItem block))return true;
        if(block.getBlock() instanceof RecordShelves.Shelf shelf)return obtainable(shelf.wood);
        for(var entry:LogTroughs.BY_LOG.entrySet())if(entry.getValue()==block.getBlock()){
            String source=BuiltInRegistries.BLOCK.getKey(entry.getKey()).getPath();
            // One representative per species. All log/wood/stripped IDs remain usable in saved worlds.
            return source.endsWith("_log")&&!source.startsWith("stripped_")&&obtainable(source.substring(0,source.length()-4));
        }return true;
    }
    private SurvivalWoods(){}
}
