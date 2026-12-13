package dev.primitivesurvival.test;

import java.util.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;

public final class PotBrewingGameTests {
    private static final String P="primitive_survival:brewing/";
    private static void check(GameTestHelper h,boolean yes,String message){h.assertTrue(yes,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static FacilityBlockEntity hearth(GameTestHelper h,int station){var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[station].defaultBlockState(),3);return (FacilityBlockEntity)h.getLevel().getBlockEntity(at);}
    private static BrewingBlockEntity still(GameTestHelper h){var fire=hearth(h,Facilities.SMALL);h.getLevel().setBlock(fire.getBlockPos().above(),Brewing.STILL.defaultBlockState().setValue(Brewing.MOUNTED,true),3);return (BrewingBlockEntity)h.getLevel().getBlockEntity(fire.getBlockPos().above());}
    private static void tick(GameTestHelper h,BrewingBlockEntity be,int n){for(int i=0;i<n;i++)BrewingBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static int count(ServerPlayer p,Item item){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    @GameTest public void waterCollectionWorksInBothHandsAndRejectsLava(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(1,2,1));p.setPos(at.getX()+.5,at.getY()+1,at.getZ()+.5);p.setXRot(90);
        for(var hand:InteractionHand.values()){
            p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(ModItems.FIRED_POT));h.getLevel().setBlock(at,Blocks.LAVA.defaultBlockState(),3);
            check(h,!PotBrews.fillFromWater(p,h.getLevel(),hand)&&p.getItemInHand(hand).is(ModItems.FIRED_POT),"Lava never fills a water pot");h.getLevel().setBlock(at,Blocks.WATER.defaultBlockState(),3);
            check(h,PotBrews.fillFromWater(p,h.getLevel(),hand)&&PotBrews.content(p.getItemInHand(hand)).stage().equals("water")&&PotBrews.pot(p.getItemInHand(hand)),"Actual source-water ray fills the selected hand: "+hand);
        }h.succeed();
    }
    @GameTest public void grainScattersOnDirtAndNativeLootUsesExactHarvestStages(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(1,2,1)).atY(230);var previous=h.getLevel().getBlockState(at);
        // This sowing case requires daylight; native terrain above the low test cell varies by seed.
        for(int y=at.getY();y<=h.getLevel().getMaxY();y++)h.getLevel().setBlock(at.atY(y),Blocks.AIR.defaultBlockState(),2);
        p.setPos(at.getX()+.5,at.getY(),at.getZ()+1.5);
        h.getLevel().setBlock(at,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(at.below(),Blocks.DIRT.defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(BrewingItems.EMMER,2));
        var hit=new BlockHitResult(Vec3.atCenterOf(at.below()),Direction.UP,at.below(),false);
        var planted=p.getMainHandItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit));
        check(h,planted.consumesAction()&&h.getLevel().getBlockState(at).is(HerbPlants.CROP)&&p.getMainHandItem().getCount()==1,"One real grain plants directly on dirt; prior="+previous+" result="+planted+" crop="+h.getLevel().getBlockState(at)+" soil="+h.getLevel().getBlockState(at.below())+" sky="+h.getLevel().canSeeSky(at));
        var malt=Block.getDrops(HerbPlants.CROP.getStateForAge(1),h.getLevel(),at,null,p,ItemStack.EMPTY);
        check(h,malt.size()==1&&malt.getFirst().is(BrewingItems.MALT)&&malt.getFirst().getCount()==1,"Growth stage one yields exactly one malt");
        int[] outcomes=new int[3];for(int i=0;i<3000;i++){
            var drops=Block.getDrops(HerbPlants.CROP.getStateForAge(7),h.getLevel(),at,null,p,ItemStack.EMPTY);int grain=drops.stream().filter(s->s.is(BrewingItems.EMMER)).mapToInt(ItemStack::getCount).sum();
            check(h,grain>=0&&grain<=2&&drops.stream().filter(s->s.is(ModItems.PLANT_FIBER)).mapToInt(ItemStack::getCount).sum()==1,"Every mature harvest has fiber one and grain zero to two");outcomes[grain]++;
        }
        check(h,outcomes[0]>220&&outcomes[0]<380&&outcomes[1]>1650&&outcomes[1]<1950&&outcomes[2]>750&&outcomes[2]<1050,"Native weighted loot follows ten/sixty/thirty percent");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_EMMER_LOOT samples=3000 zero={} one={} two={}",outcomes[0],outcomes[1],outcomes[2]);h.succeed();
    }
    @GameTest public void waterPotAndEightHoneyOrMaltUseRealHandBookAndRejectWrongContents(GameTestHelper h){
        for(boolean mead:new boolean[]{false,true}){
            var p=player(h);p.getInventory().setItem(0,PotBrews.create("beer"));p.getInventory().setItem(1,PotBrews.create("water"));p.getInventory().setItem(2,new ItemStack(mead?dev.primitivesurvival.bees.Honey.COMB:BrewingItems.MALT,8));String id=P+(mead?"prepare_mead_pot":"prepare_beer_pot");
            check(h,HandCrafting.select(p,id).isEmpty(),"Book allocates water pot and eight surrounding ingredients");var grid=p.inventoryMenu.getCraftSlots();
            check(h,PotBrews.content(grid.getItem(4)).stage().equals("water")&&java.util.stream.IntStream.range(0,9).filter(i->i!=4).allMatch(i->grid.getItem(i).getCount()==1),"Center five contains water and all eight perimeter cells are occupied");
            check(h,HandCrafting.craft(p,id,1,Map.of()).equals("crafted:1"),"Server hand engine crafts exactly once");
            var result=p.getInventory().getNonEquipmentItems().stream().filter(PotBrews::pot).filter(s->!PotBrews.content(s).stage().equals("beer")).findFirst().orElseThrow();var data=PotBrews.content(result);
            check(h,data.stage().equals(mead?"ferment_mead":"mash")&&(!mead||data.started()>=0),"Honey starts fermentation immediately; malt waits for heat");
            check(h,count(p,dev.primitivesurvival.bees.Honey.WAX)==(mead?8:0)&&count(p,Items.GLASS_BOTTLE)==0&&count(p,ModItems.FIRED_POT)==0,"Only eight used comb return wax; the pot remains filled");
            grid.setItem(4,PotBrews.create("beer"));for(int i=0;i<9;i++)if(i!=4)grid.setItem(i,new ItemStack(mead?dev.primitivesurvival.bees.Honey.COMB:BrewingItems.MALT));HandCrafting.refresh(p);
            check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Beer cannot substitute for water in preview or crafting");
        }h.succeed();
    }
    @GameTest public void mashingPausesPersistsAndFermentsWithoutHeatOrOutputSpace(GameTestHelper h){
        var fire=hearth(h,Facilities.SMALL);var pot=PotBrews.create("mash");PotBrews.set(pot,new PotBrew("mash",0,0,-1,3,8));fire.setItem(4,pot);
        PotBrews.hearth(fire,h.getLevel(),false);check(h,PotBrews.content(pot).mash()==0,"Cold malt pot never saccharifies");PotBrews.hearth(fire,h.getLevel(),true);PotBrews.hearth(fire,h.getLevel(),true);
        var saved=fire.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(FacilityBlockEntity)BlockEntity.loadStatic(fire.getBlockPos(),fire.getBlockState(),saved,h.getLevel().registryAccess());loaded.setLevel(h.getLevel());
        check(h,PotBrews.content(loaded.getItem(4)).mash()==2,"Block and pot codecs retain exact partial mash");PotBrews.hearth(loaded,h.getLevel(),false);check(h,PotBrews.content(loaded.getItem(4)).mash()==2,"Removing heat pauses without resetting");PotBrews.hearth(loaded,h.getLevel(),true);
        check(h,PotBrews.content(loaded.getItem(4)).stage().equals("ferment_beer"),"Last heated tick starts natural fermentation");fire.setItem(4,loaded.removeItemNoUpdate(4));fire.setItem(9,new ItemStack(Items.DIRT));
        h.runAfterDelay(12,()->{PotBrews.hearth(fire,h.getLevel(),false);check(h,PotBrews.drinkable(fire.getItem(4)),"Real game time completes fermentation with no heat and a blocked output");fire.setItem(9,ItemStack.EMPTY);PotBrews.hearth(fire,h.getLevel(),false);check(h,PotBrews.drinkable(fire.getItem(9))&&fire.getItem(4).isEmpty(),"Finished pot transfers once when output clears");h.succeed();});
    }
    @GameTest public void stillLowerSlotReturnsCursorPotAndSavedTankNeedsHeatAndDedicatedBottle(GameTestHelper h){
        var be=still(h);var p=player(h);p.setPos(Vec3.atCenterOf(be.getBlockPos()));var menu=new CopperStillMenu(1,p.getInventory(),be);menu.setCarried(PotBrews.create("beer"));menu.clicked(0,0,ContainerInput.PICKUP,p);
        check(h,menu.getCarried().is(ModItems.FIRED_POT)&&be.liquorUnits==8&&be.getItem(0).isEmpty(),"Lower slot pours only liquid and leaves empty pot on cursor");
        menu.setCarried(PotBrews.create("mead"));menu.clicked(0,0,ContainerInput.PICKUP,p);check(h,PotBrews.drinkable(menu.getCarried())&&be.liquor.equals("beer")&&be.liquorUnits==8,"A full tank rejects a second pot without consuming it");
        check(h,menu.getSlot(1).mayPlace(new ItemStack(Items.GLASS_BOTTLE))&&!menu.getSlot(1).mayPlace(new ItemStack(Items.DIRT))&&!menu.getSlot(2).mayPlace(new ItemStack(Items.GLASS_BOTTLE)),"Dedicated bottle slot and extraction-only result");
        be.setItem(11,new ItemStack(Items.GLASS_BOTTLE,8));tick(h,be,650);check(h,be.distillProgress==0&&be.getItem(11).getCount()==8,"Unheated distillation consumes nothing");var fire=(FacilityBlockEntity)h.getLevel().getBlockEntity(be.getBlockPos().below());fire.burn=10000;tick(h,be,599);
        var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(BrewingBlockEntity)BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),saved,h.getLevel().registryAccess());loaded.setLevel(h.getLevel());
        check(h,loaded.distillProgress==599&&loaded.liquorUnits==8&&loaded.liquor.equals("beer"),"Actual block codec retains liquid, glass and distillation progress");loaded.setItem(9,new ItemStack(Items.DIRT));tick(h,loaded,100);check(h,loaded.distillProgress==599&&loaded.getItem(11).getCount()==8,"Blocked result preserves bottle and liquid");loaded.setItem(9,ItemStack.EMPTY);tick(h,loaded,1);
        check(h,loaded.getItem(9).is(BrewingItems.SPIRIT)&&loaded.getItem(11).getCount()==7&&loaded.liquorUnits==7&&loaded.distillProgress==0,"One final tick consumes one bottle and one liquid unit atomically");h.succeed();
    }
    @GameTest public void actualStillPlacementRequiresSmallHearthInBothHands(GameTestHelper h){
        var p=player(h);var base=h.absolutePos(new BlockPos(1,2,1));p.setPos(Vec3.atCenterOf(base).add(0,1,2));
        for(var support:List.of(Blocks.STONE,Facilities.BLOCKS[Facilities.LARGE],Facilities.BLOCKS[Facilities.SMALL]))for(var hand:InteractionHand.values()){
            h.getLevel().setBlock(base.above(),Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(base,support.defaultBlockState(),3);p.getInventory().clearContent();p.setItemInHand(hand,new ItemStack(Brewing.STILL));
            p.gameMode.useItemOn(p,h.getLevel(),p.getItemInHand(hand),hand,new BlockHitResult(Vec3.atCenterOf(base).add(0,.49,0),Direction.UP,base,false));boolean placed=h.getLevel().getBlockState(base.above()).is(Brewing.STILL);
            check(h,placed==(support==Facilities.BLOCKS[Facilities.SMALL]),"Real block interaction places only above small hearth: "+support+" "+hand);
            if(placed)check(h,p.getItemInHand(hand).isEmpty()&&h.getLevel().getBlockState(base.above()).getValue(Brewing.MOUNTED),"Successful native placement consumes exactly one and tracks support");p.closeContainer();
        }h.succeed();
    }
    @GameTest public void hotbarShiftPourAndBreakingCannotDuplicateOrRecoverLiquor(GameTestHelper h){
        var be=still(h);var p=player(h);p.setPos(Vec3.atCenterOf(be.getBlockPos()));var menu=new CopperStillMenu(1,p.getInventory(),be);p.getInventory().setItem(0,PotBrews.create("water"));menu.clicked(0,0,ContainerInput.SWAP,p);check(h,be.liquorUnits==0&&PotBrews.pot(p.getInventory().getItem(0)),"Water cannot fill alcohol tank");
        p.getInventory().setItem(0,PotBrews.create("mead"));menu.clicked(0,0,ContainerInput.SWAP,p);check(h,p.getInventory().getItem(0).is(ModItems.FIRED_POT)&&be.liquorUnits==8,"Hotbar swap pours once and returns pot");
        int color=be.liquidColor();check(h,color==0xFFD6AF52,"Mead splash retains mead liquid color");var at=be.getBlockPos();h.getLevel().destroyBlock(at,true,p);check(h,be.liquorUnits==0,"Destruction discards the contained liquor");
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(2));check(h,drops.stream().noneMatch(e->PotBrews.pot(e.getItem())||e.getItem().is(BrewingItems.SPIRIT)||e.getItem().has(ModComponents.POT_BREW)),"Dropped still never stores or returns its former liquid");
        h.getLevel().setBlock(at,Brewing.STILL.defaultBlockState().setValue(Brewing.MOUNTED,true),3);var empty=(BrewingBlockEntity)h.getLevel().getBlockEntity(at);var again=new CopperStillMenu(2,p.getInventory(),empty);p.getInventory().setItem(9,PotBrews.create("beer"));again.quickMoveStack(p,3);check(h,p.getInventory().getItem(9).is(ModItems.FIRED_POT)&&empty.liquorUnits==8&&empty.liquidColor()!=color,"Shift-click also pours once; beer uses a different splash color");h.succeed();
    }
}
