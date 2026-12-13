package dev.primitivesurvival.test;

import com.mojang.serialization.JsonOps;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class VinegarGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void beerAndMeadReachVinegarAtExactlyElevenFermentationDurations(GameTestHelper h){
        long now=PotBrews.now(h.getLevel());int duration=PotBrews.fermentTicks();
        for(String stage:new String[]{"ferment_beer","ferment_mead"}){
            var s=PotBrews.create(stage);PotBrews.set(s,new PotBrew(stage,600,0,now-duration,600,duration));PotBrews.tick(s,h.getLevel());var b=PotBrews.content(s);
            check(h,PotBrews.alcohol(s)&&b.vinegarStarted()==now&&b.vinegarTotal()==10*duration&&b.vinegar()==0,"Alcohol completion begins a fresh ten-duration vinegar gauge");
            PotBrews.set(s,b.sour(now-10L*duration+1,0,10*duration));PotBrews.tick(s,h.getLevel());check(h,PotBrews.alcohol(s)&&PotBrews.content(s).vinegar()==10*duration-1,"One tick before deadline remains usable alcohol");
            PotBrews.set(s,b.sour(now-10L*duration,0,10*duration));PotBrews.tick(s,h.getLevel());check(h,PotBrews.content(s).stage().equals("vinegar")&&!PotBrews.alcohol(s)&&PotBrews.content(s).vinegarUses()==3,"Exact deadline turns both types into three-use vinegar");
            PotBrews.set(s,new PotBrew(stage,600,0,now-11L*duration,600,duration));PotBrews.tick(s,h.getLevel());check(h,PotBrews.content(s).stage().equals("vinegar"),"An unloaded batch catches up through both stages in one observation");
        }h.succeed();
    }
    @GameTest public void legacyCodecStartsNewTimerAndRealContainerSaveKeepsProgress(GameTestHelper h){
        long now=PotBrews.now(h.getLevel());var legacy=new PotBrew("beer",600,2400,now-100000,600,2400);
        var json=PotBrew.CODEC.encodeStart(JsonOps.INSTANCE,legacy).getOrThrow().getAsJsonObject();for(String key:new String[]{"vinegar_started","vinegar","vinegar_total","vinegar_uses"})json.remove(key);
        var s=PotBrews.create("water");PotBrews.set(s,PotBrew.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow());PotBrews.tick(s,h.getLevel());
        check(h,PotBrews.alcohol(s)&&PotBrews.content(s).vinegarStarted()==now,"Old six-field finished liquor gains a new timer instead of instantly spoiling");
        var b=PotBrews.content(s).sour(now-6000,6000,24000).spendVinegar();PotBrews.set(s,b);
        var pos=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(pos,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);var fire=(FacilityBlockEntity)h.getLevel().getBlockEntity(pos);fire.setItem(9,s);
        var saved=fire.saveWithFullMetadata(h.getLevel().registryAccess());var copy=(FacilityBlockEntity)BlockEntity.loadStatic(pos,fire.getBlockState(),saved,h.getLevel().registryAccess());copy.setLevel(h.getLevel());
        check(h,PotBrews.content(copy.getItem(9)).equals(b),"Real native container/item codecs preserve vinegar deadline, progress and doses");
        check(h,copy.data.get(10)==1&&copy.data.get(11)==12,"Native furnace sync exposes vinegar gauge at one quarter");h.succeed();
    }
}
