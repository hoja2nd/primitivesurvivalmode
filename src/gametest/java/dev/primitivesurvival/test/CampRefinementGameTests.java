package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.Vec3;
public final class CampRefinementGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,3,2))));return p;}
    @GameTest public void largePotHasChestCapacityAndEverySlotSurvivesNativeSave(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlock(at,Blocks.DECORATED_POT.defaultBlockState(),3);var be=(DecoratedPotBlockEntity)h.getLevel().getBlockEntity(at);Container c=be;check(h,c.getContainerSize()==27,"Native pot has one full chest's27 real slots");c.setItem(0,new ItemStack(Items.WHEAT,37));c.setItem(26,new ItemStack(Items.DIAMOND,5));
        var copy=(DecoratedPotBlockEntity)BlockEntity.loadStatic(at,be.getBlockState(),be.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());copy.setLevel(h.getLevel());check(h,copy.getItem(0).getCount()==37&&copy.getItem(26).getCount()==5&&copy.getContainerSize()==27,"First and last native storage slots round-trip without replacing the vanilla entity or renderer");
        var p=player(h);LargePots.open(h.getLevel(),at,p);check(h,p.containerMenu instanceof ChestMenu menu&&menu.getRowCount()==3,"Uses the native27-slot inventory screen");p.closeContainer();h.succeed();
    }
    @GameTest public void oldSingleSlotPotMigratesOnceWithoutLossOrDuplication(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));var original=new DecoratedPotBlockEntity(at,Blocks.DECORATED_POT.defaultBlockState());var tag=original.saveWithFullMetadata(h.getLevel().registryAccess());tag.remove("PrimitiveLargePot");tag.store("item",ItemStack.CODEC,new ItemStack(Items.EMERALD,11));var loaded=(DecoratedPotBlockEntity)BlockEntity.loadStatic(at,original.getBlockState(),tag,h.getLevel().registryAccess());loaded.setLevel(h.getLevel());check(h,loaded.getItem(0).getCount()==11&&loaded.getContainerSize()==27,"Old native item field becomes first storage slot");var again=(DecoratedPotBlockEntity)BlockEntity.loadStatic(at,original.getBlockState(),loaded.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());check(h,again.getItem(0).getCount()==11&&again.getItem(1).isEmpty(),"A second save cannot duplicate legacy contents");h.succeed();
    }
    @GameTest public void storagePotNativeHelpersAndToolRemovalKeepRealChestContents(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlock(at,Blocks.DECORATED_POT.defaultBlockState(),3);var pot=(DecoratedPotBlockEntity)h.getLevel().getBlockEntity(at);pot.setTheItem(new ItemStack(Items.WHEAT,9));check(h,pot.getItem(0).getCount()==9&&pot.splitTheItem(2).getCount()==2&&pot.getTheItem().getCount()==7,"Native single-item helpers refer to the same first storage slot");pot.setItem(26,new ItemStack(Items.DIAMOND,4));var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));var next=Blocks.DECORATED_POT.playerWillDestroy(h.getLevel(),at,h.getLevel().getBlockState(at),p);check(h,!next.getValue(DecoratedPotBlock.CRACKED),"A storage pot is recoverable with tools, like a chest");h.getLevel().destroyBlock(at,true);var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(3));check(h,drops.stream().filter(e->e.getItem().is(Items.DECORATED_POT)).mapToInt(e->e.getItem().getCount()).sum()==1&&drops.stream().filter(e->e.getItem().is(Items.DIAMOND)).mapToInt(e->e.getItem().getCount()).sum()==4,"Tool removal recovers the actual pot and last-slot contents once");h.succeed();
    }
    @GameTest public void breakingPotDropsAllRealInventoryOnce(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));h.getLevel().setBlock(at,Blocks.DECORATED_POT.defaultBlockState(),3);var pot=(Container)h.getLevel().getBlockEntity(at);pot.setItem(0,new ItemStack(Items.DIAMOND,3));pot.setItem(26,new ItemStack(Items.EMERALD,7));h.getLevel().destroyBlock(at,true);var area=new net.minecraft.world.phys.AABB(at).inflate(3);var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area);check(h,drops.stream().filter(e->e.getItem().is(Items.DIAMOND)).mapToInt(e->e.getItem().getCount()).sum()==3&&drops.stream().filter(e->e.getItem().is(Items.EMERALD)).mapToInt(e->e.getItem().getCount()).sum()==7,"Native removal drains all27 slots into exact real drops");h.succeed();
    }
    @GameTest(maxTicks=60) public void nativeHopperCanExtractFromTheLastLargePotSlot(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,4,2));h.getLevel().setBlock(at,Blocks.DECORATED_POT.defaultBlockState(),3);var pot=(Container)h.getLevel().getBlockEntity(at);pot.setItem(26,new ItemStack(Items.DIAMOND));h.getLevel().setBlock(at.below(),Blocks.HOPPER.defaultBlockState(),3);h.runAfterDelay(12,()->{var hopper=(Container)h.getLevel().getBlockEntity(at.below());check(h,pot.isEmpty()&&java.util.stream.IntStream.range(0,hopper.getContainerSize()).map(i->hopper.getItem(i).is(Items.DIAMOND)?hopper.getItem(i).getCount():0).sum()==1,"Real native hopper ticking transfers the last-slot item exactly once");h.succeed();});
    }
    @GameTest public void sevenClayExactPatternCraftsUnfiredLargePot(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();for(int i:new int[]{0,2,3,5,6,7,8})grid.setItem(i,new ItemStack(Items.CLAY_BALL));HandCrafting.refresh(p);String id="primitive_survival:unfired_large_pot";check(h,HandCrafting.selected(p).equals(id)&&HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(ModItems.UNFIRED_LARGE_POT),"Exactly positions2and5 are empty; seven actual clay balls are consumed");p.inventoryMenu.setCarried(ItemStack.EMPTY);grid.clearContent();for(int i=0;i<9;i++)if(i!=0&&i!=4)grid.setItem(i,new ItemStack(Items.CLAY_BALL));HandCrafting.refresh(p);check(h,!HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1"),"Different empty cells cannot use the seven-clay recipe");h.succeed();
    }
    @GameTest public void barbarianPlansContainNoWorkbenchChestOrBarrel(GameTestHelper h){
        for(int seed=0;seed<64;seed++){var plan=new CampPlan(BlockPos.ZERO,"neanderthal",seed,false);check(h,plan.blocks().values().stream().noneMatch(s->s.is(Blocks.CRAFTING_TABLE)||s.is(Blocks.BARREL)||s.is(Blocks.CHEST)),"Every shelter/storage variant uses large pots and a stone working surface");check(h,plan.sites().places().get("stock").stream().allMatch(p->plan.blocks().get(p).is(Blocks.DECORATED_POT)),"All barbarian registered stores are real large pots");}h.succeed();
    }
    @GameTest public void knownOldBarbarianStoresConvertWithoutLosingActualGoods(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));var work=at.offset(3,0,0);h.getLevel().setBlock(at,Blocks.BARREL.defaultBlockState(),3);var c=(Container)h.getLevel().getBlockEntity(at);c.setItem(0,new ItemStack(Items.BEEF,9));c.setItem(26,new ItemStack(Items.LEATHER,6));h.getLevel().setBlock(work,Blocks.CRAFTING_TABLE.defaultBlockState(),3);var sites=new CampSites(1,15,3,Map.of("stock",List.of(at),"fire",List.of(at.north(2)),"workshop",List.of(work.south())),Map.of(),CampSites.Raid.EMPTY);var camp=new CampLedger.Camp(h.getLevel().dimension().identifier().toString(),at,"neanderthal",false,Map.of(),List.of(),Map.of(),sites);check(h,LargePots.migrateBarbarianCamp(h.getLevel(),camp),"Loaded old camp can migrate");var pot=(Container)h.getLevel().getBlockEntity(at);check(h,h.getLevel().getBlockState(at).is(Blocks.DECORATED_POT)&&pot.getItem(0).getCount()==9&&pot.getItem(1).getCount()==6&&!h.getLevel().getBlockState(work).is(Blocks.CRAFTING_TABLE),"Known storage converts with contents and the workbench becomes stone");h.succeed();
    }
    @GameTest public void terrainPlanKeepsMultipleGroundHeightsAndFoundationsOnlyUnderRooms(GameTestHelper h){
        var flat=new CampPlan(new BlockPos(0,80,0),"woodland",171,false);var map=new HashMap<String,Integer>();for(int x=-25;x<=25;x++)for(int z=-25;z<=25;z++)map.put(CampPlan.column(x,z),80+Math.floorDiv(x,10));var plan=new CampPlan(flat.home,flat.culture,flat.seed,false,map);check(h,plan.at(-20,0,0).getY()!=plan.at(20,0,0).getY(),"Yard and path positions follow real column heights");check(h,plan.foundations().size()<400&&plan.foundations().stream().noneMatch(p->plan.blocks().get(p).is(Blocks.DIRT_PATH)),"No rectangular whole-camp fill is generated");h.succeed();
    }
}
