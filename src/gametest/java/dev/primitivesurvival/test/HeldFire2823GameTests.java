package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
public final class HeldFire2823GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static Vec3 wet(GameTestHelper h,net.minecraft.server.level.ServerPlayer p){var at=h.absolutePos(new BlockPos(3,3,3));h.getLevel().setBlock(at,Blocks.WATER.defaultBlockState(),3);var point=Vec3.atLowerCornerOf(at).add(.5,.5,.5);p.setPos(point.add(0,-1,0));return point;}
    @GameTest public void ripeVineHeadsAndPlantsEmitSevenAndBareVinesEmitZero(GameTestHelper h) {
        for (var block : List.of(Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT)) {
            for (var state : block.getStateDefinition().getPossibleStates()) {
                boolean ripe = state.getValue(BlockStateProperties.BERRIES);
                check(h, state.getLightEmission() == (ripe ? 7 : 0), "Both native cave vine types use the intended block light");
            }
        }
        h.succeed();
    }
    @GameTest public void flamePointWaterValidationAndBothLampFuelClocksPauseWithoutRefilling(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var point=wet(h,p);long now=LightingClock.now();
        for(var item:List.of(Lanterns.ITEM,Lanterns.STONE_ITEM))for(var hand:InteractionHand.values()){
            var s=new ItemStack(item);s.set(ModComponents.LANTERN_FUEL,123456L);s.set(ModComponents.LANTERN_DEADLINE,now+123456);s.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Owned partial lamp"));Lanterns.tick(s,now);p.setItemInHand(hand,s);
            check(h,!HeldFireWater.douse(p,hand,point.add(0,.49,0))&&!HeldFireWater.douse(p,hand,point.add(100,0,0))&&!HeldFireWater.douse(p,hand,new Vec3(Double.NaN,0,0)),"Dry, remote and non-finite reports cannot change the owned light");check(h,HeldFireWater.douse(p,hand,point),"Wet flame center douses either hand");check(h,!Lanterns.burning(s,now)&&Lanterns.remaining(s,now+500000)==123456&&!HeldFireWater.douse(p,hand,point),"A doused lamp stops its existing clock without refilling or repeating");var relit=Lanterns.ignite(s,now+500000);check(h,Lanterns.remaining(relit,now+500000)==123456&&relit.getHoverName().getString().equals("Owned partial lamp"),"Existing ignition resumes the same fuel and components");
        }h.succeed();
    }
    @GameTest public void torchPartialLifeFadeWearAndNativeSaveSurviveDousingAndBothRelightPaths(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var point=wet(h,p);long now=LightingClock.now();
        for(long left:new long[]{777777,-20000})for(var hand:InteractionHand.values()){
            var s=new ItemStack(Torches.ITEM);s.set(ModComponents.TORCH_DEADLINE,now+left);s.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Owned wet torch"));Torches.tick(s,now);int damage=s.getDamageValue();p.setItemInHand(hand,s);check(h,HeldFireWater.douse(p,hand,point),"Lit and fading torches douse at their flame center");var unlit=p.getItemInHand(hand);check(h,unlit.is(ModItems.UNLIT_TORCH)&&unlit.getCount()==1&&unlit.getMaxStackSize()==1&&unlit.getDamageValue()==damage&&unlit.get(ModComponents.TORCH_FUEL)==left&&!unlit.has(ModComponents.TORCH_DEADLINE),"Signed remaining fade time and wear are retained on one unlit torch");p.getInventory().setItem(20,unlit.copy());var tag=Mercenary288Cases.save(p);var loaded=Molar2812GameTests.player(h);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));var saved=loaded.getInventory().getItem(20);check(h,saved.get(ModComponents.TORCH_FUEL)==left&&saved.getDamageValue()==damage,"The new fuel component survives actual native player NBT");var relit=Torches.igniteUnlit(saved,now+500000);check(h,relit.get(ModComponents.TORCH_DEADLINE)==now+500000+left&&relit.getDamageValue()==damage&&relit.getHoverName().getString().equals("Owned wet torch"),"Block ignition resumes exactly the same wear, fade and name");var grid=new SimpleContainer(9);grid.setItem(0,saved);var row=RecipeCatalog.all().get("primitive_survival:light_torch_ember");var crafted=RecipeCatalog.output(row,grid);check(h,crafted.get(ModComponents.TORCH_DEADLINE)-LightingClock.now()==left&&crafted.getDamageValue()==damage,"Recipe output resumes rather than refreshing the torch");var actual=p.inventoryMenu.getCraftSlots();actual.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);actual.setItem(0,saved.copy());actual.setItem(8,new ItemStack(ModItems.EMBER));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,"primitive_survival:light_torch_ember",1,Map.of(),false).equals("crafted:1"),"The existing hand-crafting transaction relights a wet torch");var result=p.inventoryMenu.getCarried();check(h,result.get(ModComponents.TORCH_DEADLINE)-LightingClock.now()==left&&result.getDamageValue()==damage&&actual.isEmpty(),"Actual crafting consumes one ember and keeps partial wear and fade immediately");
        }h.succeed();
    }
    @GameTest public void sourceSurfaceCauldronAndContainedTroughWaterUseActualWaterVolumes(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(3,3,3));w.setBlock(at,Blocks.WATER.defaultBlockState(),3);check(h,HeldFireWater.wet(w,Vec3.atLowerCornerOf(at).add(.5,.8,.5))&&!HeldFireWater.wet(w,Vec3.atLowerCornerOf(at).add(.5,.99,.5)),"The actual water surface, not the containing block, decides immersion");w.setBlock(at,Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL,1),3);check(h,HeldFireWater.wet(w,Vec3.atLowerCornerOf(at).add(.5,.5,.5))&&!HeldFireWater.wet(w,Vec3.atLowerCornerOf(at).add(.05,.5,.5)),"Only water inside the cauldron can douse a flame");var trough=dev.primitivesurvival.world.LogTroughs.BY_LOG.get(Blocks.OAK_LOG);w.setBlock(at,trough.defaultBlockState().setValue(dev.primitivesurvival.world.LogTroughs.LEVEL,1),3);check(h,HeldFireWater.wet(w,Vec3.atLowerCornerOf(at).add(.5,.3,.5))&&!HeldFireWater.wet(w,Vec3.atLowerCornerOf(at).add(.5,.5,.5)),"Only the visible contained trough water participates");h.succeed();
    }
}
