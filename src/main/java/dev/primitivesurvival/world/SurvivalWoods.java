package dev.primitivesurvival.world;

import dev.primitivesurvival.records.RecordShelves;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import java.util.Set;

/** One creative entry per obtainable species. The era filter removes Nether woods in Primitive. */
public final class SurvivalWoods {
    public static boolean obtainable(String wood){return !Set.of("pale_oak","bamboo").contains(wood);}
    public static boolean visible(Item item){
        if(!(item instanceof BlockItem block))return true;
        if(block.getBlock() instanceof RecordShelves.Shelf shelf)return obtainable(shelf.wood);
        for(var entry:LogTroughs.BY_LOG.entrySet())if(entry.getValue()==block.getBlock()){
            String source=BuiltInRegistries.BLOCK.getKey(entry.getKey()).getPath();
            // One representative per species. All log/wood/stripped IDs remain usable in saved worlds.
            if(source.equals("crimson_stem")||source.equals("warped_stem"))return true;
            return source.endsWith("_log")&&!source.startsWith("stripped_")&&obtainable(source.substring(0,source.length()-4));
        }return true;
    }
    private SurvivalWoods(){}
}
