package dev.primitivesurvival.records;
import dev.primitivesurvival.brewing.BrewingItems;
import dev.primitivesurvival.metallurgy.Minerals;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
/** Pre-invention research furniture and deterministic inherited inscriptions; no magic behavior. */
public final class PaleRecords {
    public static Block TABLE;
    public static void initialize(){var id=Identifier.parse("primitive_survival:research_table");TABLE=Registry.register(BuiltInRegistries.BLOCK,id,new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN).setId(ResourceKey.create(Registries.BLOCK,id)).strength(2).noOcclusion()){
        @Override protected VoxelShape getShape(BlockState s,net.minecraft.world.level.BlockGetter level,BlockPos pos,CollisionContext context){return Block.box(0,0,0,16,10,16);}
        @Override protected boolean isPathfindable(BlockState s,net.minecraft.world.level.pathfinder.PathComputationType type){return false;}
    });Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(TABLE,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));}
    public static void archive(ChiseledBookShelfBlockEntity shelf,long seed){
        var random=new Random(seed);for(int slot=0;slot<6;slot++){
            var pages=new ArrayList<String>();for(int page=0,n=1+random.nextInt(ClayTablets.MAX_PAGES);page<n;page++){
                var text=new StringBuilder();for(int row=0;row<ClayTablets.GLYPH_ROWS;row++){for(int ch=0;ch<ClayTablets.GLYPH_COLUMNS;ch++)text.append((char)('a'+random.nextInt(26)));if(row<ClayTablets.GLYPH_ROWS-1)text.append('\n');}pages.add(text.toString());
            }shelf.getItems().set(slot,ClayTablets.glyphRecord(pages));
        }shelf.setChanged();
    }
    private record Valuable(Item item, int maxCount) {}

    public static void laboratory(Container chest, long seed) {
        if (!chest.isEmpty()) return;
        var random = new Random(seed);
        var goods = new ArrayList<>(List.of(
            new Valuable(Items.EMERALD, 3), new Valuable(Items.GOLD_INGOT, 3),
            new Valuable(Minerals.GOLD_COIN, 9), new Valuable(Minerals.MERCURY_BOTTLE, 3),
            new Valuable(BrewingItems.SPIRIT, 3), new Valuable(Minerals.ROUGH_RUBY, 2),
            new Valuable(Minerals.ROUGH_SAPPHIRE, 2), new Valuable(Minerals.ROUGH_GARNET, 2),
            new Valuable(Minerals.ROUGH_OPAL, 2)));
        if (random.nextInt(4) == 0) goods.add(new Valuable(Items.DIAMOND, 1));
        Collections.shuffle(goods, random);

        var slots = new ArrayList<Integer>(chest.getContainerSize());
        for (int slot = 0; slot < chest.getContainerSize(); slot++) slots.add(slot);
        Collections.shuffle(slots, random);
        int count = Math.min(slots.size(), 3 + random.nextInt(3));
        for (int i = 0; i < count; i++) {
            var valuable = goods.get(i);
            chest.setItem(slots.get(i), new ItemStack(valuable.item(), 1 + random.nextInt(valuable.maxCount())));
        }
        chest.setChanged();
    }
    private PaleRecords(){}
}
