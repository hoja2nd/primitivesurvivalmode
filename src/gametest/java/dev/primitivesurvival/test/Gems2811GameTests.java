package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.tribes.CampMarket;
import dev.primitivesurvival.world.VanillaReplacements;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
public final class Gems2811GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void allFourCutGemsDecodeConvertWithMetadataAndLeaveOnlyNineCurrentGems(GameTestHelper h){
        check(h,Minerals.RETIRED_GEMS.size()==4,"Exactly the four custom cut-gem IDs retire");var catalog=CreativeCatalog.entries();
        for(var pair:Minerals.RETIRED_GEMS.entrySet()){var old=new ItemStack(pair.getKey(),31);old.set(DataComponents.CUSTOM_NAME,Component.literal("saved gemstone"));var encoded=ItemStack.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),old).getOrThrow();var decoded=ItemStack.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),encoded).getOrThrow();var converted=VanillaReplacements.convertSplit(decoded,s->{throw new AssertionError("Gem conversion must not spill");});check(h,VanillaReplacements.removed(pair.getKey())&&converted.is(pair.getValue())&&converted.getCount()==31&&converted.getHoverName().getString().equals("saved gemstone"),"Native legacy item NBT decodes then retains kind, quantity and custom name");check(h,catalog.stream().noneMatch(s->s.is(pair.getKey()))&&catalog.stream().anyMatch(s->s.is(pair.getValue())),"Cut gem is absent and its original rough form remains in creative");check(h,CampMarket.baseValue(old)==CampMarket.baseValue(converted),"A legacy cut stack already uses its raw form's price before normalization");String quoted="\""+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(pair.getKey())+"\"";check(h,RecipeCatalog.all().values().stream().noneMatch(row->row.toString().contains(quoted)),"No hand/native-imported recipe exposes retired cut gem");}
        for(var item:List.of(Items.DIAMOND,Items.EMERALD,Items.AMETHYST_SHARD,Items.LAPIS_LAZULI,Items.QUARTZ))check(h,!VanillaReplacements.removed(item)&&catalog.stream().anyMatch(s->s.is(item)),"Native gemstone remains available: "+item);h.succeed();
    }
    @GameTest public void nestedSavedGemContainersLoseNothingAndMigrationIsIdempotent(GameTestHelper h){
        var slots=net.minecraft.core.NonNullList.withSize(27,ItemStack.EMPTY);int i=0;for(var item:Minerals.RETIRED_GEMS.keySet())slots.set(i++,new ItemStack(item,12));var mutable=new BundleContents.Mutable();mutable.tryInsert(new ItemStack(Minerals.GARNET,9));var bundle=new ItemStack(Items.BUNDLE);bundle.set(DataComponents.BUNDLE_CONTENTS,mutable.toImmutable());slots.set(4,bundle);var box=new ItemStack(Items.SHULKER_BOX);box.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(slots));var excess=new ArrayList<ItemStack>();var result=VanillaReplacements.convertSplit(box,excess::add);check(h,excess.isEmpty()&&!VanillaReplacements.needs(result),"Shulker and nested bundle normalize with no spill or retired IDs");var contents=result.get(DataComponents.CONTAINER).itemCopies().toList();for(var rough:Minerals.RETIRED_GEMS.values())check(h,contents.stream().filter(s->s.is(rough)).mapToInt(ItemStack::getCount).sum()==12,"Every raw gem retains12 in the shulker");var inside=contents.stream().filter(s->s.is(Items.BUNDLE)).findFirst().orElseThrow().get(DataComponents.BUNDLE_CONTENTS);check(h,inside.itemCopies().filter(s->s.is(Minerals.ROUGH_GARNET)).mapToInt(ItemStack::getCount).sum()==9,"Nested bundle retains all9 rough garnets");check(h,VanillaReplacements.convertSplit(result,s->{throw new AssertionError("No second spill");})==result,"Already migrated container is unchanged on later ticks");h.succeed();
    }
}
