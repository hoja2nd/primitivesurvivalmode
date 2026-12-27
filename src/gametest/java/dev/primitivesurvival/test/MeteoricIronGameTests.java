package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;

public final class MeteoricIronGameTests {
    private static final String P="primitive_survival:meteoric_iron/";
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static Item item(String name){return MeteoricIron.ITEMS.get("meteoric_iron"+(name.isEmpty()?"":"_"+name));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));RecipeKnowledge.learn(p,RecipeLessons.METEORIC_IRON);return p;}
    private static FacilityBlockEntity fire(GameTestHelper h,ServerPlayer p,int station){var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().removeBlock(at,false);h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);p.setPos(Vec3.atCenterOf(at));be.bind(p);p.containerMenu=new FacilityMenu(1,p.getInventory(),be);be.burn=10000;return be;}
    private static void ticks(GameTestHelper h,FacilityBlockEntity be,int n){for(int i=0;i<n;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest public void nativeDepositHasHeadDimensionsBurialSaveAndExactlyOneHandPickup(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at.below(),Blocks.SAND.defaultBlockState(),3);var p=player(h);
        for(int burial=2;burial<=4;burial++){
            var state=MeteoricIron.BLOCK.defaultBlockState().setValue(MeteoricIron.BURIAL,burial);h.getLevel().setBlock(at,state,3);var be=(MeteoricIron.Deposit)h.getLevel().getBlockEntity(at);var box=state.getShape(h.getLevel(),at).bounds();
            check(h,Math.abs(box.getXsize()-.5)<1e-6&&Math.abs(box.getYsize()-.5)<1e-6&&Math.abs(box.getZsize()-.5)<1e-6,"Full meteorite envelope is a half block on each axis");
            check(h,Math.abs(-box.minY/.5-burial/10.)<1e-6,"Exactly twenty/thirty/forty percent sits below soil surface");
            var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());var copy=(MeteoricIron.Deposit)BlockEntity.loadStatic(at,state,tag,h.getLevel().registryAccess());check(h,copy.remaining==1&&copy.getBlockState().getValue(MeteoricIron.BURIAL)==burial,"Native block entity and state preserve remaining amount and burial");
            check(h,SurvivalRules.canBreak(p,state),"Empty hand can break meteorite without ore/host restrictions");
            var drops=Block.getDrops(state,h.getLevel(),at,be,p,ItemStack.EMPTY);check(h,drops.size()==1&&drops.getFirst().is(item(""))&&drops.getFirst().getCount()==1,"Native bare-hand mining drops exactly one raw meteorite");
            int before=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item(""))).mapToInt(ItemStack::getCount).sum();
            state.useWithoutItem(h.getLevel(),p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));state.useWithoutItem(h.getLevel(),p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
            check(h,h.getLevel().isEmptyBlock(at)&&p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item(""))).mapToInt(ItemStack::getCount).sum()==before+1,"Repeated stale hand interaction never duplicates the one raw find");
        }h.succeed();
    }
    @GameTest public void refinementRequiresLargeHeatBothToolsAndYieldsExactlySixteen(GameTestHelper h){
        var p=player(h);var be=fire(h,p,Facilities.LARGE);be.selected=P+"refine";be.setItem(4,new ItemStack(item("")));ticks(h,be,410);
        check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==1,"Both tools absent: no consumption");p.getInventory().setItem(0,new ItemStack(Items.IRON_AXE));ticks(h,be,410);check(h,be.getItem(9).isEmpty(),"Iron axe alone cannot refine");
        p.getInventory().setItem(1,new ItemStack(ModItems.IRON_HAMMER));ticks(h,be,400);check(h,be.getItem(9).is(item("chunk"))&&be.getItem(9).getCount()==16&&be.getItem(4).isEmpty(),"One raw deposit gives exactly sixteen chunks");
        check(h,p.getInventory().getItem(0).getDamageValue()==1&&p.getInventory().getItem(1).getDamageValue()==1,"Both live iron tools wear only on successful completion");
        be=fire(h,p,Facilities.SMALL);be.selected=P+"refine";be.setItem(4,new ItemStack(item("")));ticks(h,be,410);check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==1,"Small hearth cannot refine meteorites even with both tools");h.succeed();
    }
    @GameTest public void armorRecipesCraftAndAllMeteoricNamesUseEpicRarity(GameTestHelper h){
        check(h,MeteoricIron.ITEMS.size()==8,"Meteoric items include greaves and both blade parts");for(var it:MeteoricIron.ITEMS.values())check(h,new ItemStack(it).getRarity()==Rarity.EPIC,"Every meteoric item uses enchanted-golden-apple name rarity");
        var repair=new ItemStack(item("knife")).get(DataComponents.REPAIRABLE);check(h,repair.isValidRepairItem(new ItemStack(item("chunk")))&&!repair.isValidRepairItem(new ItemStack(Items.IRON_INGOT)),"Meteoric knife overrides the native iron tool's ordinary repair material");
        var p=player(h);p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
        for(String kind:List.of("helmet","chestplate","greaves")){
            var be=fire(h,p,Facilities.LARGE);be.selected=P+kind;var row=RecipeCatalog.all().get(be.selected);var recipe=RecipeCatalog.resolve(be.selected,row,true);
            for(var cell:RecipeLayout.cells(row,0,recipe.materials()))be.setItem(cell.slot(),new ItemStack(RecipeCatalog.item(row.getAsJsonArray("materials").get(cell.ingredient()).getAsJsonObject().get("item").getAsString()),cell.count()));
            ticks(h,be,row.get("duration").getAsInt());check(h,be.getItem(9).is(item(kind))&&!MeteoricFinish.etched(be.getItem(9)),"Native hearth creates one rough, unetched "+kind);
        }h.succeed();
    }
    @GameTest public void arbitraryPlacementFinishingPreservesWearNameUsesThreeAcidDosesAndSaves(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();var acid=PotBrews.create("vinegar");var stone=new ItemStack(Minerals.WHETSTONE);grid.setItem(8,acid);grid.setItem(2,stone);
        ItemStack finished=ItemStack.EMPTY;
        for(String kind:List.of("knife","helmet","chestplate")){
            var raw=new ItemStack(item(kind));raw.setDamageValue(7);raw.set(DataComponents.CUSTOM_NAME,Component.literal("kept name"));grid.setItem(6,raw);HandCrafting.refresh(p);
            check(h,HandCrafting.selected(p).equals(P+"etch_"+kind),"Manual arbitrary cells infer the correct finishing recipe");
            var preview=RecipeCatalog.output(RecipeCatalog.all().get(P+"etch_"+kind),grid);check(h,MeteoricFinish.etched(preview)&&preview.hasFoil()&&raw.getDamageValue()==7,"Preview does not consume or alter input");
            check(h,HandCrafting.craft(p,P+"etch_"+kind,64,Map.of(),false).equals("crafted:1"),"One transactional finish reaches native cursor");finished=p.inventoryMenu.getCarried().copy();p.inventoryMenu.setCarried(ItemStack.EMPTY);
            check(h,finished.is(item(kind))&&finished.getDamageValue()==7&&finished.getHoverName().getString().equals("kept name")&&finished.hasFoil(),"Finishing preserves native item, wear and user name and gains native glint");
            check(h,MeteoricFinish.etched(finished)&&!MeteoricFinish.validMaterial(RecipeCatalog.all().get(P+"etch_"+kind),finished),"Finished equipment cannot be etched a second time");
        }
        check(h,grid.getItem(8).is(ModItems.FIRED_POT)&&grid.getItem(2).is(Minerals.WHETSTONE)&&grid.getItem(2).getOrDefault(ModComponents.POLISH_WEAR,0)==3,"Three finishes spend exactly one three-dose pot; stone still has4093 uses");
        var be=fire(h,p,Facilities.LARGE);be.setItem(9,finished);be.setItem(4,grid.getItem(2));var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());var copy=(FacilityBlockEntity)BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),tag,h.getLevel().registryAccess());check(h,ItemStack.isSameItemSameComponents(copy.getItem(9),finished)&&copy.getItem(4).getOrDefault(ModComponents.POLISH_WEAR,0)==3,"Native item/container codec preserves finish, glint, appearance, damage, name and stone wear");h.succeed();
    }
    @GameTest public void failedFinishingPreservesEquipmentAcidAndStone(GameTestHelper h){
        var p=player(h);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));var grid=p.inventoryMenu.getCraftSlots();grid.setItem(0,new ItemStack(item("knife")));grid.setItem(4,PotBrews.create("vinegar"));grid.setItem(7,new ItemStack(Minerals.WHETSTONE));HandCrafting.refresh(p);
        var before=java.util.stream.IntStream.range(0,9).mapToObj(i->grid.getItem(i).copy()).toList();check(h,!HandCrafting.craft(p,P+"etch_knife",1,Map.of(),true).equals("crafted:1"),"Full native inventory refuses finish");
        for(int i=0;i<9;i++)check(h,ItemStack.matches(grid.getItem(i),before.get(i)),"Failed finish leaves all input counts and components untouched");h.succeed();
    }
}
