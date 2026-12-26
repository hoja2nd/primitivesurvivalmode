package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.food.Bread;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class Advanced282GameTests {
    private static final String P="primitive_survival:";
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    private static FacilityBlockEntity hearth(GameTestHelper h,int type){var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().removeBlock(at,false);h.getLevel().setBlock(at,Facilities.BLOCKS[type].defaultBlockState(),3);var b=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);b.setItem(10,new ItemStack(ModItems.EMBER));b.setItem(11,new ItemStack(Items.CHARCOAL,4));return b;}
    private static void ticks(GameTestHelper h,FacilityBlockEntity b,int n){for(int i=0;i<n;i++)FacilityBlockEntity.tick(h.getLevel(),b.getBlockPos(),b.getBlockState(),b);}
    @GameTest public void limestonePebbleNeedsNoToolAndEverySandIncludingMixedSandMakesBatch(GameTestHelper h){
        for(int slot=0;slot<9;slot++){var p=player(h);p.inventoryMenu.getCraftSlots().setItem(slot,new ItemStack(ModItems.LIMESTONE_PEBBLE));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,P+"limestone_pebble_powder",1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(Minerals.LIMESTONE_POWDER)&&p.inventoryMenu.getCraftSlots().isEmpty(),"A limestone pebble in any hand cell gives one powder without a tool");}
        for(int variant=0;variant<4;variant++){
            var p=player(h);String[] sand={"minecraft:sand","minecraft:red_sand",P+"black_sand"};for(int i=0;i<3;i++)p.getInventory().add(new ItemStack(RecipeCatalog.item(sand[variant==3?i:variant])));p.getInventory().add(new ItemStack(Minerals.ASH));p.getInventory().add(new ItemStack(Minerals.LIMESTONE_POWDER));
            check(h,HandCrafting.select(p,P+"glass_batch").isEmpty(),"All three sand types and mixed sand can be auto-filled");check(h,HandCrafting.craft(p,P+"glass_batch",1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(Minerals.GLASS_BATCH)&&p.inventoryMenu.getCarried().getCount()==3&&p.getInventory().isEmpty(),"Three sand, one ash and one limestone powder really yield three batch units");
        }h.succeed();
    }
    @GameTest public void bothHearthsUseTheBookForSpearheadsAndLooseIngotsForPlates(GameTestHelper h){
        var p=player(h);
        String spearhead=P+"iron_spear_head";
        var plate=RecipeCatalog.item(P+"iron_plate");
        for(int type:new int[]{Facilities.SMALL,Facilities.LARGE}) {
            var b=hearth(h,type);
            p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(b.getBlockPos()));
            p.getInventory().clearContent();
            var menu=new FacilityMenu(1,p.getInventory(),b);
            p.containerMenu=menu;
            b.bind(p);
            int manualSlot=type==Facilities.SMALL?4:8;
            b.setItem(manualSlot,new ItemStack(Items.IRON_INGOT));
            ticks(h,b,205);
            check(h,b.getItem(9).isEmpty()&&b.getItem(manualSlot).getCount()==1,"Loose ingot stays in place without a hammer");

            check(h,FacilityCrafting.select(p,menu,spearhead).isEmpty()&&b.batch==1&&b.getItem(4).is(Items.IRON_INGOT)&&b.getItem(4).getCount()==1,"The book prepares one ingot without a tool");
            p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
            ticks(h,b,199);
            check(h,b.getItem(9).isEmpty()&&b.selected.equals(spearhead),"The explicit selection wins even with a plate hammer and needs the full 200 ticks");
            ticks(h,b,1);
            check(h,b.getItem(4).isEmpty()&&b.getItem(9).is(ModItems.IRON_SPEAR_HEAD)&&b.getItem(9).getCount()==1,"Either hearth heats one ingot into one spearhead");

            b.setItem(9,ItemStack.EMPTY);
            b.setItem(manualSlot,new ItemStack(Items.IRON_INGOT));
            ticks(h,b,200);
            check(h,b.getItem(manualSlot).isEmpty()&&b.getItem(FacilityBlockEntity.outputSlot(manualSlot)).is(plate)&&b.getItem(FacilityBlockEntity.outputSlot(manualSlot)).getCount()==4,"A new loose ingot defaults to four plates after the spearhead batch ends");
            check(h,ToolWear.damage(p.getInventory().getItem(0))==1,"Only the plates wear the hammer");
        }
        p.containerMenu=p.inventoryMenu;
        p.inventoryMenu.getCraftSlots().setItem(4,new ItemStack(Items.IRON_INGOT));
        check(h,!HandCrafting.craft(p,spearhead,1,Map.of(),false).startsWith("crafted"),"Hand crafting cannot bypass heating");
        h.succeed();
    }
    @GameTest public void nineSeparateBatchCellsMakeGlassAndOriginalBottlesAreUnchanged(GameTestHelper h){
        var b=hearth(h,Facilities.LARGE);b.selected=P+"glass";b.setItem(4,new ItemStack(Minerals.GLASS_BATCH,9));ticks(h,b,220);check(h,b.getItem(9).isEmpty()&&b.getItem(4).getCount()==9,"Nine stacked units in one cell cannot bypass the full grid");for(int i=0;i<9;i++)b.setItem(i,new ItemStack(Minerals.GLASS_BATCH));ticks(h,b,199);check(h,b.getItem(9).isEmpty(),"Glass needs200ticks");ticks(h,b,1);check(h,b.getItem(9).is(Items.GLASS)&&b.getItem(9).getCount()==1,"The full nine-cell grid gives exactly one glass block");for(int i=0;i<9;i++)check(h,b.getItem(i).isEmpty(),"All nine actual batch units are consumed");
        b=hearth(h,Facilities.LARGE);b.selected=P+"glass_bottles";for(int i:new int[]{3,5,7})b.setItem(i,new ItemStack(Minerals.GLASS_BATCH));ticks(h,b,240);check(h,b.getItem(9).is(Items.GLASS_BOTTLE)&&b.getItem(9).getCount()==3,"Original three-cell240tick bottle recipe is preserved");
        check(h,h.getLevel().getServer().getRecipeManager().getRecipes().stream().noneMatch(r->r.id().identifier().toString().equals("minecraft:glass")),"Native direct-sand glass recipe cannot bypass batch processing");h.succeed();
    }
    @GameTest public void fermentationBookLabelsDoNotChangeTheActualBrewingStages(GameTestHelper h){
        for(var e:Map.of("prepare_beer_pot","ferment_beer","prepare_mead_pot","ferment_mead","mash_in_pot","ferment_beer").entrySet()){var row=RecipeCatalog.all().get(P+"brewing/"+e.getKey());check(h,row.get("recipe_label").getAsString().equals("primitive.pot."+e.getValue()),"Book label identifies the fermenting drink");var output=RecipeCatalog.output(row,new net.minecraft.world.SimpleContainer(9));check(h,PotBrews.content(output).stage().equals(row.get("pot_stage").getAsString()),"Only presentation changes; actual output stage remains intact");}
        h.succeed();
    }

    @GameTest public void sugarCaneJuiceBoilsIntoSugarAndReturnsTheBowl(GameTestHelper h) {
        var p = player(h);
        var grid = p.inventoryMenu.getCraftSlots();
        for (int slot = 0; slot < 9; slot++) grid.setItem(slot, new ItemStack(slot == 4 ? ModItems.FIRED_BOWL : Items.SUGAR_CANE));
        HandCrafting.refresh(p);
        check(h, p.inventoryMenu.getResultSlot().getItem().isEmpty(), "The sugar cane press requires a hammer");
        p.getInventory().setItem(0, new ItemStack(ModItems.STONE_HAMMER));
        HandCrafting.refresh(p);
        check(h, HandCrafting.craft(p,P+"food/sugar_cane_juice_bowl",1,Map.of(),false).equals("crafted:1")
            && p.inventoryMenu.getCarried().is(ModItems.SUGAR_CANE_JUICE_BOWL) && grid.isEmpty()
            && p.getInventory().getItem(0).getDamageValue()==1, "One center bowl, eight canes in separate cells and one hammer wear make juice");

        p.getFoodData().setFoodLevel(10);
        p.getFoodData().setSaturation(0);
        var emptied = p.inventoryMenu.getCarried().copy().finishUsingItem(h.getLevel(), p);
        check(h, emptied.is(ModItems.FIRED_BOWL) && emptied.getCount()==1 && p.getFoodData().getFoodLevel()==11,
            "Drinking a bowl of juice adds one hunger point and returns the fired bowl");

        var furnace = hearth(h, Facilities.LARGE);
        furnace.setItem(7, p.inventoryMenu.getCarried().copy());
        furnace.setItem(FacilityBlockEntity.outputSlot(7), new ItemStack(Items.BRICK));
        ticks(h,furnace,210);
        check(h, furnace.getItem(7).is(ModItems.SUGAR_CANE_JUICE_BOWL) && furnace.getItem(FacilityBlockEntity.outputSlot(7)).is(Items.BRICK), "A blocked sugar result leaves the full bowl intact");
        furnace.setItem(FacilityBlockEntity.outputSlot(7), ItemStack.EMPTY);
        ticks(h,furnace,199);
        check(h, furnace.getItem(7).is(ModItems.SUGAR_CANE_JUICE_BOWL) && furnace.getItem(FacilityBlockEntity.outputSlot(7)).isEmpty(), "The whole boil time is required");
        ticks(h,furnace,1);
        check(h, furnace.getItem(FacilityBlockEntity.outputSlot(7)).is(Items.SUGAR) && furnace.getItem(FacilityBlockEntity.outputSlot(7)).getCount()==1
            && furnace.getItem(7).is(ModItems.FIRED_BOWL) && Arrays.stream(furnace.getSlotsForFace(Direction.DOWN)).anyMatch(i->i==7),
            "The hearth returns sugar and the emptied bowl together, and a bottom hopper can collect both");

        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        grid.setItem(4, new ItemStack(Bread.DOUGH));
        grid.setItem(1, furnace.removeItem(FacilityBlockEntity.outputSlot(7), 1));
        HandCrafting.refresh(p);
        check(h, HandCrafting.craft(p,P+"food/bread_mix",1,Map.of(),false).equals("crafted:1"), "Sugar mixes into dough through the normal bread workflow");
        var bread = Bread.baked(p.inventoryMenu.getCarried());
        check(h, bread.is(Items.BREAD) && Bread.contents(bread).ingredients().stream().anyMatch(part->part.item().equals("minecraft:sugar")),
            "Baked bread retains its sugar ingredient");
        h.succeed();
    }

    @GameTest public void sugarCaneWineFollowsTheSavedPotFermentationAndStill(GameTestHelper h) {
        var p = player(h);
        var grid = p.inventoryMenu.getCraftSlots();
        for (int slot = 0; slot < 9; slot++) grid.setItem(slot, slot == 4 ? PotBrews.create("water") : new ItemStack(Items.SUGAR));
        HandCrafting.refresh(p);
        check(h, HandCrafting.craft(p,P+"brewing/prepare_cane_wine_pot",1,Map.of(),false).equals("crafted:1") && grid.isEmpty(),
            "The normal eight-ingredient pot recipe consumes only water and sugar");
        var wine = p.inventoryMenu.getCarried();
        var batch = PotBrews.content(wine);
        long now = PotBrews.now(h.getLevel());
        check(h, PotBrews.fermenting(batch) && batch.started()==now && batch.fermentTotal()==PotBrews.fermentTicks(),
            "The wine starts the same saved fermentation timer as mead");
        PotBrews.set(wine,batch.with(batch.stage(),0,0,now-batch.fermentTotal()+1));
        PotBrews.tick(wine,h.getLevel());
        check(h, !PotBrews.drinkable(wine), "An unfinished batch cannot be drunk one tick before its deadline");
        PotBrews.set(wine,batch.with(batch.stage(),0,0,now-batch.fermentTotal()));
        PotBrews.tick(wine,h.getLevel());
        check(h, PotBrews.content(wine).stage().equals(PotBrews.CANE_WINE) && PotBrews.drinkable(wine), "The same timer finishes sugar cane wine");
        check(h, wine.copy().finishUsingItem(h.getLevel(),p).is(ModItems.FIRED_POT), "Drinking returns the fired pot");

        var fire = hearth(h,Facilities.SMALL);
        var stillPos = fire.getBlockPos().above();
        h.getLevel().setBlockAndUpdate(stillPos,Brewing.STILL.defaultBlockState().setValue(Brewing.MOUNTED,true));
        var still = (BrewingBlockEntity)h.getLevel().getBlockEntity(stillPos);
        check(h, still.pour(wine.copy()) && still.tankData.get(3)==3, "The still identifies poured sugar cane wine separately from mead");
        fire.burn=1000;
        still.setItem(BrewingBlockEntity.GLASS,new ItemStack(Items.GLASS_BOTTLE));
        for (int i=0;i<still.distillTicks();i++) BrewingBlockEntity.tick(h.getLevel(),stillPos,still.getBlockState(),still);
        check(h, still.getItem(BrewingBlockEntity.OUTPUT).is(BrewingItems.SPIRIT), "The cane wine distills through the ordinary heated still flow");
        h.succeed();
    }
}
