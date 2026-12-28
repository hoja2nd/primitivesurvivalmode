package dev.primitivesurvival.records;

import java.util.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Native six-slot storage, with tablet admission and a small display-only network snapshot. */
public final class RecordShelves {
    public static final Map<String,Shelf> BLOCKS=new LinkedHashMap<>();
    public static final List<String> WOODS=List.of("oak","spruce","birch","jungle","acacia","dark_oak","mangrove","cherry","pale_oak","poplar","bamboo","crimson","warped","pine","willow","yew","tea","coca");
    public static String plank(String wood){return (Set.of("pine","willow","yew","tea","coca").contains(wood)?"primitive_survival:":"minecraft:")+wood+"_planks";}
    public static void initialize(){
        for(String wood:WOODS){var id=Identifier.parse("primitive_survival:"+wood+"_record_shelf");var planks=BuiltInRegistries.BLOCK.getValue(Identifier.parse(plank(wood)));var block=Registry.register(BuiltInRegistries.BLOCK,id,new Shelf(wood,BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_BOOKSHELF).mapColor(planks.defaultBlockState().getMapColor(null,BlockPos.ZERO)).setId(ResourceKey.create(Registries.BLOCK,id))));BLOCKS.put(wood,block);((FabricBlockEntityType)BlockEntityTypes.CHISELED_BOOKSHELF).addValidBlock(block);Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(block,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));}
    }
    public static int display(ChiseledBookShelfBlockEntity shelf){int bits=0;for(int i=0;i<6;i++){var stack=shelf.getItem(i);int value=ClayTablets.is(stack)?1+(ClayTablets.written(stack)?1:0)+(ClayTablets.state(stack).fired()?2:0):0;bits|=value<<(3*i);}return bits;}
    public interface Display {int primitive$tabletDisplay();}
    public static final class Shelf extends ChiseledBookShelfBlock {public final String wood;Shelf(String wood,BlockBehaviour.Properties p){super(p);this.wood=wood;}}
    private RecordShelves(){}
}
