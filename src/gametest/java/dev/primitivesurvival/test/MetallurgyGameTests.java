package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.*;
public final class MetallurgyGameTests {
    @GameTest public void fourBloomsInTranslatedSquareYieldExactlyOneIngot(GameTestHelper h){
        var p=player(h);var be=facility(h,Facilities.LARGE);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));be.bind(p);p.getInventory().setItem(0,new ItemStack(ModItems.GRANITE_PEBBLE));
        be.selected="primitive_survival:refine_bloom";be.setItem(4,new ItemStack(ModItems.IRON_BLOOM,4));heat(h,be);ticks(h,be,300);
        check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==4,"Four blooms stacked in one cell cannot use the old one-cell recipe");
        int crafts=0;
        for(int origin:new int[]{0,1,3,4}){
            be.clearContent();be.progress=0;be.selected="primitive_survival:refine_bloom";heat(h,be);
            for(int offset:new int[]{0,1,3})be.setItem(origin+offset,new ItemStack(ModItems.IRON_BLOOM));ticks(h,be,300);
            check(h,be.getItem(9).isEmpty(),"Three blooms never produce an ingot");be.setItem(origin+4,new ItemStack(ModItems.IRON_BLOOM));ticks(h,be,299);
            check(h,be.getItem(9).isEmpty(),"Complete2x2 must still finish heating");ticks(h,be,1);crafts++;
            check(h,be.getItem(9).is(Items.IRON_INGOT)&&be.getItem(9).getCount()==1,"Every translated2x2 yields exactly one ingot");
            for(int offset:new int[]{0,1,3,4})check(h,be.getItem(origin+offset).isEmpty(),"Exactly four blooms are consumed");
        }
        check(h,ToolWear.damage(p.getInventory().getItem(0))==crafts*2,"Existing live hammer wear is unchanged");h.succeed();
    }
    private void check(GameTestHelper h,boolean value,String message) {h.assertTrue(value,Component.literal(message));}
    private ServerPlayer player(GameTestHelper h) {return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    private FacilityBlockEntity facility(GameTestHelper h,int station) {
        var pos=h.absolutePos(new BlockPos(1,2,1)); h.getLevel().setBlock(pos,Facilities.BLOCKS[station].defaultBlockState(),3);
        return (FacilityBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    private void heat(GameTestHelper h,FacilityBlockEntity be) {be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,4));}
    private void ticks(GameTestHelper h,FacilityBlockEntity be,int count) {for(int i=0;i<count;i++) FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest public void kilnFiresPotAndOnlySuitableBranchesMakeCharcoal(GameTestHelper h) {
        var be=facility(h,Facilities.SMALL); heat(h,be); be.selected="primitive_survival:kiln_large_branches";be.setItem(4,new ItemStack(ModItems.THICK_BRANCH));
        ticks(h,be,200);check(h,be.getItem(9).is(Items.CHARCOAL)&&be.getItem(9).getCount()==2,"Large branch produces two charcoal in dedicated kiln");
        be.setItem(9,ItemStack.EMPTY);be.setItem(4,new ItemStack(ModItems.SMALL_BRANCH));ticks(h,be,200);
        check(h,be.getItem(9).isEmpty()&&be.getItem(4).is(ModItems.SMALL_BRANCH),"Small branch cannot produce charcoal");
        be.selected="primitive_survival:fired_pot";be.setItem(4,new ItemStack(ModItems.CLAY_POT));ticks(h,be,200);
        check(h,be.getItem(9).is(ModItems.FIRED_POT),"Clay pottery is fired in the kiln");h.succeed();
    }
    @GameTest public void oreFragmentsNineCellBloomAndBellowsSpeed(GameTestHelper h) {
        var be=facility(h,Facilities.SMALL);heat(h,be);be.setItem(4,new ItemStack(ModItems.HEMATITE,2));
        ticks(h,be,200);check(h,be.getItem(9).is(ModItems.IRON_PIECE)&&be.getItem(9).getCount()==1,"Manual hematite yields fragments, not ingots");
        check(h,be.materials().size()==1&&be.fuelEnd()-10==5&&!be.canPlaceItem(0,new ItemStack(Items.CLAY_BALL))&&!be.canPlaceItem(20,new ItemStack(ModItems.BELLOWS)),"Small hearth has one material and five fuel slots, no bellows");
        var p=player(h);var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;
        check(h,FacilityCrafting.select(p,menu,"primitive_survival:refine_iron_pieces").equals("missing_station"),"Small hearth cannot consolidate bloom");
        var large=facility(h,Facilities.LARGE);heat(h,large);large.selected="";
        for(int i=0;i<8;i++)large.setItem(i,new ItemStack(ModItems.IRON_PIECE));
        ticks(h,large,300);check(h,large.getItem(9).isEmpty(),"Eight fragments cannot produce bloom");
        large.setItem(8,new ItemStack(ModItems.IRON_PIECE));large.setItem(20,new ItemStack(ModItems.BELLOWS));
        ticks(h,large,149);check(h,large.getItem(9).isEmpty(),"Bellows doubles the 300 tick process");ticks(h,large,1);
        check(h,large.getItem(9).is(ModItems.IRON_BLOOM),"Nine fragments in large hearth produce one bloom");
        for(int i=0;i<9;i++)check(h,large.getItem(i).isEmpty(),"All nine cells consumed once");
        check(h,large.materials().size()==9&&large.fuelEnd()-10==10&&large.canPlaceItem(20,new ItemStack(ModItems.BELLOWS)),"Large hearth exposes nine inputs, ten fuels and separate bellows");h.succeed();
    }
    @GameTest public void mixedFuelsOneEmberCopyAndLegacyMigration(GameTestHelper h) {
        var be=facility(h,Facilities.SMALL);heat(h,be);be.setItem(12,new ItemStack(Items.OAK_PLANKS));
        check(h,!be.canPlaceItem(13,new ItemStack(ModItems.EMBER)),"Second ember rejected in every fuel slot");
        ticks(h,be,1);check(h,be.burn>0,"Ember plus fuel ignites even without input");
        var p=player(h);var menu=new FacilityMenu(1,p.getInventory(),be);menu.clicked(10,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);
        check(h,Embers.is(menu.getCarried())&&Embers.is(be.getItem(10))&&menu.getCarried().has(ModComponents.EMBER_DEADLINE),"Burning source copies an expiring ember");
        var source=facility(h,0);source.setItem(4,new ItemStack(ModItems.CLAY_POT,3));source.setItem(9,new ItemStack(ModItems.FIRED_POT,2));source.setItem(21,new ItemStack(ModItems.GRANITE_PEBBLE));source.setItem(10,new ItemStack(ModItems.EMBER));source.burn=50;
        dev.primitivesurvival.world.VanillaReplacements.migrateHearth(h.getLevel().getChunkAt(source.getBlockPos()),source.getBlockPos());
        var migrated=(FacilityBlockEntity)h.getLevel().getBlockEntity(source.getBlockPos());
        check(h,migrated.station()==Facilities.LARGE&&migrated.getItem(4).getCount()==3&&migrated.getItem(9).getCount()==2&&migrated.getItem(21).is(ModItems.GRANITE_PEBBLE)&&migrated.burn==50,"Old facility migrates occupied inventory and burning state without loss");
        p.getInventory().clearContent();migrated.createMenu(2,p.getInventory(),p);
        check(h,migrated.getItem(21).isEmpty()&&p.getInventory().contains(s->s.is(ModItems.GRANITE_PEBBLE)),"Opening an old save returns the legacy hammer without losing it");
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
        for(int i=0;i<54;i++)dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(i,new ItemStack(Items.DIRT,64));
        migrated.setItem(21,new ItemStack(ModItems.GRANITE_PEBBLE));var recovery=migrated.createMenu(3,p.getInventory(),p);
        check(h,migrated.getItem(21).is(ModItems.GRANITE_PEBBLE)&&recovery.getSlot(21).isActive()&&!recovery.getSlot(21).mayPlace(new ItemStack(ModItems.GRANITE_PEBBLE)),"Full storage exposes only a legacy retrieval slot, with no new insertion");h.succeed();
    }
    @GameTest public void facilityAutoFillLimitsPersistAndFullOutputDoesNotConsume(GameTestHelper h) {
        var p=player(h);var be=facility(h,Facilities.LARGE);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;
        p.getInventory().setItem(0,new ItemStack(Items.IRON_INGOT,2));p.getInventory().setItem(1,new ItemStack(ModItems.BRANCH,2));p.getInventory().setItem(2,new ItemStack(ModItems.ROPE,2));p.getInventory().setItem(3,new ItemStack(ModItems.GRANITE_PEBBLE));
        for(int i=0;i<6;i++)check(h,FacilityCrafting.select(p,menu,"primitive_survival:iron_knife_blade").isEmpty(),"Facility book clamps at available materials");
        check(h,be.batch==2&&be.getItem(FacilityBlockEntity.TOOL).isEmpty()&&p.getInventory().getItem(3).is(ModItems.GRANITE_PEBBLE),"Working hammer stays in inventory and batch stays two");
        heat(h,be);be.setItem(9,new ItemStack(Items.DIRT,64));ticks(h,be,250);
        check(h,be.getItem(4).getCount()==2&&ToolWear.damage(p.getInventory().getItem(3))==0,"Blocked output consumes neither materials nor tool wear");
        be.setItem(9,ItemStack.EMPTY);ticks(h,be,200);check(h,be.getItem(9).is(ModItems.IRON_KNIFE_BLADE)&&be.batch==1,"Forge makes first iron knife blade with fixed duration");
        var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),saved,h.getLevel().registryAccess());
        check(h,loaded instanceof FacilityBlockEntity restored&&restored.selected.equals(be.selected)&&restored.batch==1&&restored.getItem(9).is(ModItems.IRON_KNIFE_BLADE)&&restored.getItem(FacilityBlockEntity.TOOL).isEmpty()&&ToolWear.damage(p.getInventory().getItem(3))==2,"Recipe, batch and output persist while hammer wear remains on the player");h.succeed();
    }
    @GameTest public void fourIronHeadsForgeWithOwnedHammerThenAssembleWithOneBranch(GameTestHelper h){
        var p=player(h);var be=facility(h,Facilities.LARGE);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));
        String[] heads={"iron_pickaxe_head","iron_axe_head","iron_knife_blade","iron_hammer_head"};
        String[] assemblies={"forged_iron_pickaxe","forged_iron_axe","iron_knife","iron_hammer"};
        Item[] results={Items.IRON_PICKAXE,Items.IRON_AXE,ModItems.IRON_KNIFE,ModItems.IRON_HAMMER};int[] ingots={3,3,1,2};
        for(int n=0;n<heads.length;n++){
            be.clearContent();be.selected="";be.progress=0;be.burn=0;p.getInventory().clearContent();p.containerMenu=new FacilityMenu(1,p.getInventory(),be);
            p.getInventory().setItem(0,new ItemStack(Items.IRON_INGOT,ingots[n]));p.getInventory().setItem(3,new ItemStack(ModItems.GRANITE_PEBBLE));
            check(h,FacilityCrafting.select(p,(FacilityMenu)p.containerMenu,"primitive_survival:"+heads[n]).isEmpty(),"Head materials auto-fill without moving the hammer");
            heat(h,be);ticks(h,be,be.duration());var head=be.getItem(9).copy();be.setItem(9,ItemStack.EMPTY);
            check(h,head.is(RecipeCatalog.item("primitive_survival:"+heads[n]))&&ToolWear.damage(p.getInventory().getItem(3))==2,"Correct metal head and owned hammer wear");
            check(h,be.getItem(21).isEmpty()&&!be.canPlaceItem(21,new ItemStack(ModItems.IRON_HAMMER)),"There is no insertable working-tool slot");
            p.getInventory().setItem(10,head);p.getInventory().setItem(11,new ItemStack(ModItems.BRANCH));p.containerMenu=p.inventoryMenu;
            check(h,HandCrafting.select(p,"primitive_survival:"+assemblies[n]).isEmpty()&&HandCrafting.craft(p,"primitive_survival:"+assemblies[n],1,java.util.Map.of()).equals("crafted:1"),"Head and exactly one medium branch assemble by hand");
            Item expected=results[n];check(h,p.getInventory().contains(s->s.is(expected))&&!p.getInventory().contains(s->s.is(ModItems.BRANCH)),"Finished tool consumes its one handle");
        }
        h.succeed();
    }
    @GameTest public void hammerHeadRequiresTwoHorizontalIngotsAndLiveOwnedHammer(GameTestHelper h){
        var p=player(h);var be=facility(h,Facilities.LARGE);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));be.bind(p);be.selected="primitive_survival:iron_hammer_head";
        be.setItem(1,new ItemStack(Items.IRON_INGOT));be.setItem(4,new ItemStack(Items.IRON_INGOT));p.getInventory().setItem(0,new ItemStack(ModItems.GRANITE_PEBBLE));
        check(h,be.plan()==null,"Vertical ingots cannot forge a hammer head");be.setItem(1,ItemStack.EMPTY);be.setItem(3,new ItemStack(Items.IRON_INGOT));
        check(h,be.plan()!=null&&be.plan().crafted()==1,"Exactly two horizontal ingots match");
        heat(h,be);ticks(h,be,199);p.getInventory().setItem(0,ItemStack.EMPTY);ticks(h,be,1);check(h,be.getItem(9).isEmpty(),"Removing the hammer before completion prevents crafting");
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(ModItems.GRANITE_PEBBLE));ticks(h,be,4);
        check(h,be.getItem(9).is(ModItems.IRON_HAMMER_HEAD)&&ToolWear.damage(p.getOffhandItem())==2,"Offhand hammer resumes forging and is worn on the server");
        be.setItem(9,ItemStack.EMPTY);be.setItem(3,new ItemStack(Items.IRON_INGOT));be.setItem(4,new ItemStack(Items.IRON_INGOT));p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,ItemStack.EMPTY);
        dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(0,new ItemStack(ModItems.GRANITE_PEBBLE));
        var nearby=p.position();p.setPos(nearby.add(10,0,0));ticks(h,be,210);
        check(h,be.getItem(9).isEmpty()&&ToolWear.damage(dev.primitivesurvival.storage.MaterialPouch.get(p).getItem(0))==0,"A distant owner cannot supply or wear a pouch hammer");
        p.setPos(nearby);ticks(h,be,200);
        check(h,be.getItem(9).is(ModItems.IRON_HAMMER_HEAD)&&ToolWear.damage(dev.primitivesurvival.storage.MaterialPouch.get(p).getItem(0))==2,"Returning nearby resumes with the pouch hammer and applies server wear");h.succeed();
    }
}
