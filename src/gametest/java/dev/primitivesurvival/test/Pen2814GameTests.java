package dev.primitivesurvival.test;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.*;
public final class Pen2814GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    public static CampPlan plan(BlockPos home,String culture,long seed){
        var draft=new CampPlan(home,culture,seed,false);var terrain=new HashMap<String,Integer>();
        for(int x=-30;x<=30;x++)for(int z=-30;z<=30;z++)terrain.put(CampPlan.column(home.getX()+x,home.getZ()+z),home.getY());
        for(int[] c:new int[][]{{10,0,1},{18,-5,1},{14,5,1},{18,0,2},{draft.radius,10,1}}){var at=draft.flatAt(c[0],0,c[1]);terrain.put(CampPlan.column(at.getX(),at.getZ()),home.getY()-c[2]);}
        return new CampPlan(home,culture,seed,false,terrain);
    }
    public static void verify(CampPlan plan,java.util.function.Function<BlockPos,net.minecraft.world.level.block.state.BlockState> blocks){
        for(int[] c:new int[][]{{18,-5}}){var at=plan.at(c[0],0,c[1]);if(!blocks.apply(at).is(Blocks.OAK_FENCE)||!blocks.apply(at.above()).is(Blocks.OAK_FENCE)||!blocks.apply(at.above(2)).isAir())throw new AssertionError("Only one extra fence closes each one-block step: "+at);}
        for(int[] c:new int[][]{{10,0},{10,1},{18,0},{13,5}}){var at=plan.at(c[0],0,c[1]);if(!blocks.apply(at).is(Blocks.OAK_FENCE)||!blocks.apply(at.above()).isAir())throw new AssertionError("Path/flat/higher/deeper columns keep one fence: "+at);}
        var gate=plan.at(14,0,5);if(!blocks.apply(gate).is(Blocks.OAK_FENCE_GATE)||!blocks.apply(gate.above()).isAir())throw new AssertionError("Gate stays walkable and single height");
        var outer=plan.at(plan.radius,0,10);if(!blocks.apply(outer).getBlock().equals(plan.culture.equals("woodland")?Blocks.SPRUCE_FENCE:Blocks.OAK_FENCE)||!blocks.apply(outer.above()).isAir())throw new AssertionError("Outer camp fences unchanged");
    }
    @GameTest public void localOneBlockDipsUseTwoRailsInEveryCultureAndRotation(GameTestHelper h){
        var rotations=new HashSet<Integer>();
        for(String culture:List.of("woodland","steppe","river","arid"))for(long i=0;i<16;i++){
            long seed=i*0x9e3779b97f4a7c15L;
            var plan=plan(new BlockPos(0,80,0),culture,seed);rotations.add(plan.turns);verify(plan,p->plan.blocks().getOrDefault(p,Blocks.AIR.defaultBlockState()));
            var flat=new CampPlan(plan.home,culture,seed,false);check(h,flat.blocks().entrySet().stream().filter(e->e.getValue().getBlock() instanceof FenceBlock).allMatch(e->!flat.blocks().containsKey(e.getKey().above())),"Flat ground never becomes a two-high pen");
        }
        check(h,rotations.size()==4,"All rotations are exercised");
        var draft=new CampPlan(new BlockPos(0,80,0),"woodland",42,false);var at=draft.flatAt(10,0,0);var sparse=new CampPlan(draft.home,draft.culture,draft.seed,false,Map.of(CampPlan.column(at.getX(),at.getZ()),79));check(h,!sparse.blocks().containsKey(sparse.at(10,1,0)),"Unknown columns do not inherit a false high ground from camp centre");h.succeed();
    }
    @GameTest public void realFenceGroundingAndLegacyLoweringDoNotRemoveNewStepRails(GameTestHelper h){
        var plan=plan(h.absolutePos(new BlockPos(600,70,600)),"woodland",42);
        for(var e:plan.blocks().entrySet())h.getLevel().setBlock(e.getKey(),e.getValue(),2);
        for(int z=-5;z<=5;z++)for(int x=10;x<=18;x++)h.getLevel().setBlock(plan.at(x,-1,z),Blocks.STONE.defaultBlockState(),2);
        for(var at:plan.sites().places().get("ground_fixtures"))h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);
        verify(plan,h.getLevel()::getBlockState);var sites=plan.sites();var camp=new CampLedger.Camp(h.getLevel().dimension().identifier().toString(),plan.marker(),plan.culture,false,Map.of(),List.of(),Map.of(),sites);
        check(h,CampPens.lower(h.getLevel(),camp)==sites,"New blueprint retains its completed low-pen marker");
        check(h,CampGrounding.repair(h.getLevel(),camp)!=null,"Fresh fixture grounding completes");verify(plan,h.getLevel()::getBlockState);h.succeed();
    }
}
