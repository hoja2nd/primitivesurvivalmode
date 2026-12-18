package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class RecipeCleanupGameTests {
    private static final String P="primitive_survival:";
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    @GameTest public void hearthBooksFollowProgressionWithoutHidingDistinctRecipes(GameTestHelper h){
        var book=RecipeCatalog.bookEntries().map(Map.Entry::getKey).toList();
        for(String station:List.of("hearth","furnace")) {
            String root=P+station+"/";
            check(h,book.indexOf(root+"minecraft/cooked_beef")>=0&&book.indexOf(root+"minecraft/cooked_beef")>book.indexOf(P+"glass"),"Food follows all non-cooking hearth recipes");
            check(h,!book.contains(root+"minecraft/glass"),"Direct-sand glass is replaced by the explicit large-hearth processing route");
        }
        var ids=List.of(P+"fired_pot",P+"hearth/minecraft/charcoal",P+"smelt_cassiterite",P+"copper_ingot",P+"iron_knife_blade",P+"bronze_helmet",P+"bronze_chestplate",P+"bronze_plates",P+"glass_bottles",P+"gold_coin");
        int previous=-1;for(String id:ids){int at=book.indexOf(id);check(h,at>previous,"Hearth progression retains every stage: "+id);previous=at;}
        for(var e:RecipeCatalog.all().entrySet()) {
            boolean duplicate=e.getKey().contains("netherite")||e.getValue().toString().contains("netherite")||e.getValue().has("book_hidden")&&e.getValue().get("book_hidden").getAsBoolean();
            check(h,book.contains(e.getKey())!=duplicate,"Only explicitly hidden duplicate/Netherite book cards disappear; manual recipes remain: "+e.getKey());
        }
        var small=new FacilityBlockEntity(BlockPos.ZERO,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState());
        check(h,!small.supports(RecipeCatalog.all().get(P+"bronze_helmet"))&&small.supports(RecipeCatalog.all().get(P+"fired_pot")),"Sorting cannot bypass large hearth restrictions");
        h.succeed();
    }
    @GameTest public void hiddenImportedSelectionSurvivesNativeSaveAndStillCooks(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);
        var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.selected=P+"hearth/primitive_survival/large_branch_charcoal";
        be.setItem(4,new ItemStack(ModItems.THICK_BRANCH));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,2));be.progress=73;
        var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());
        var loaded=(FacilityBlockEntity)BlockEntity.loadStatic(at,be.getBlockState(),tag,h.getLevel().registryAccess());
        check(h,loaded.selected.equals(be.selected)&&loaded.progress==73,"A hidden duplicate retains its saved native ID and progress");
        for(int i=0;i<127;i++)FacilityBlockEntity.tick(h.getLevel(),at,loaded.getBlockState(),loaded);
        check(h,loaded.getItem(9).is(Items.CHARCOAL)&&loaded.getItem(9).getCount()==2&&loaded.getItem(4).isEmpty(),"Old selected duplicate finishes with original timing, input and exact yield");h.succeed();
    }
}
