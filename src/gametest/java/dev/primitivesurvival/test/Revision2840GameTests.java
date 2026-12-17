package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.brewing.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

public final class Revision2840GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void paleInitialFiniteBottlesCoverAllSixtyThreeActualHerbCombinationsAndPersist(GameTestHelper h){
        var seen=new HashSet<Set<String>>();int allSix=0;
        for(int i=0;i<512;i++){
            var n=Tribes.TYPES.get("pale_tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.setUUID(new UUID(i*9137L,2840+i));n.configure(UUID.randomUUID(),"pale",BlockPos.ZERO,false);var bag=n.stock();int count=0;var distinct=new HashSet<Set<String>>();
            for(int s=0;s<bag.getContainerSize();s++){
                var item=bag.getItem(s);
                var dose=item.get(ModComponents.HERBAL_DOSE);
                if(dose==null)continue;
                var herbs=Set.copyOf(dose.herbs());
                check(h,item.getCount()==1&&distinct.add(herbs),"Distinct single bottles");
                check(h,!herbs.isEmpty()&&BrewingData.ultimateHerbs(true).containsAll(herbs),"Only the six local herbs");
                check(h,dose.equals(BrewingData.dose(dose.herbs()))&&dose.effects().stream().noneMatch(e->e.id().equals("minecraft:fire_resistance")),"Local effects only");
                check(h,item.is(BrewingItems.STIMULANT),"Ancient pale tribes carry ordinary infusions");
                if(herbs.size()==6)allSix++;
                seen.add(herbs);count++;
            }
            check(h,count>=1&&count<=3,"Original finite one-to-three bottle allowance is preserved");
            if(i<8){var copy=Mercenary288Cases.reload(n);for(int s=0;s<bag.getContainerSize();s++)check(h,ItemStack.matches(bag.getItem(s),copy.stock().getItem(s)),"Save/load never rerolls merchant-owned stock");copy.discard();}n.discard();
        }
        check(h,seen.size()==63&&allSix>0,"All 63 local infusions are reachable");h.succeed();
    }
    @GameTest public void fullBuildingsFaceLongCampfireStreetAcrossCulturesAndAllRotations(GameTestHelper h){
        var rotations=new HashSet<Integer>();for(String culture:List.of("woodland","river","steppe","arid","pale","neanderthal"))for(int seed=0;seed<16;seed++){
            var p=new CampPlan(BlockPos.ZERO,culture,seed*100003L,false);rotations.add(p.turns);var axis=p.flatAt(1,0,0).subtract(p.flatAt(0,0,0));
            for(var b:p.buildings){var front=p.buildingAt(b,0,0,1).subtract(p.buildingAt(b,0,0,0));if(b.z()!=0)check(h,front.getX()*axis.getX()+front.getZ()*axis.getZ()==0&&p.buildingTurns(b)==(b.z()>0?2:0),"All houses on each row face the street, including corner homes and both large rooms");}
            var legacy=new CampPlan(BlockPos.ZERO,culture,p.seed,false,Map.of(),true,p.troughWood,true,false);for(var b:legacy.buildings)check(h,legacy.buildingTurns(b)==(Math.abs(b.x())>Math.abs(b.z())?(b.x()<0?3:1):(b.z()>0?2:0)),"Version7 unfinished pieces keep their exact old radial rotation");
            check(h,p.sites().places().get("night_patrol").size()==4,"New street has four outdoor night patrol waypoints");
        }check(h,rotations.size()==4,"Whole villages retain all four world rotations");h.succeed();
    }
    @GameTest public void bedMetadataTracksRealHeadAndFootAfterWholeHouseRotation(GameTestHelper h){
        for(String culture:List.of("pale","woodland","neanderthal"))for(int seed=0;seed<8;seed++){var p=new CampPlan(BlockPos.ZERO,culture,seed,false);var beds=p.sites().places().get("bed");check(h,beds.size()==p.buildings.stream().filter(b->b.use().equals("home")).count(),"One real bed per home");for(var at:beds){var head=p.blocks().get(at);check(h,head.getBlock() instanceof BedBlock&&head.getValue(BedBlock.PART)==BedPart.HEAD,"Only actual head positions are registered");var foot=p.blocks().get(at.relative(head.getValue(BedBlock.FACING).getOpposite()));check(h,foot.getBlock()==head.getBlock()&&foot.getValue(BedBlock.PART)==BedPart.FOOT,"Foot and head rotate together, without phantom extra capacity");}}h.succeed();
    }
    @GameTest public void nativeSleepPoseSavedPositionAndTorchStowWorkForAllThreeTribes(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,220,2));w.setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);w.setBlock(at.south().below(),Blocks.STONE.defaultBlockState(),2);
        var state=dev.primitivesurvival.equipment.FiberBed.BLOCK.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
        w.setBlock(at.south(),state.setValue(BedBlock.PART,BedPart.FOOT),2);w.setBlock(at,state.setValue(BedBlock.PART,BedPart.HEAD),2);
        for(String role:List.of("tribesman","pale_tribesman","neanderthal")){
            var n=Tribes.TYPES.get(role).create(w,EntitySpawnReason.COMMAND);n.setPos(Vec3.atBottomCenterOf(at.south(2)));n.setNoAi(true);w.addFreshEntity(n);n.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(dev.primitivesurvival.fire.Torches.ITEM));n.nightLight.tick();check(h,n.startSleeping(at)&&n.isSleeping()&&n.getPose()==Pose.SLEEPING,"Native bed and lying pose work for "+role);n.nightLight.tick();check(h,!dev.primitivesurvival.fire.Torches.is(n.getOffhandItem()),"Sleeping never leaves an equipped burning torch");var copy=Mercenary288Cases.reload(n);check(h,copy.isSleeping()&&copy.getSleepingPos().orElseThrow().equals(at),"Native sleeping position survives entity save/load");copy.stopSleeping();copy.discard();n.stopSleeping();n.discard();check(h,!w.getBlockState(at).getValue(BedBlock.OCCUPIED),"Waking releases real bed occupancy");
        }h.succeed();
    }
}
