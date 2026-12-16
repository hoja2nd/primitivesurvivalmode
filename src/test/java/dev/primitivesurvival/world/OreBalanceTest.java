package dev.primitivesurvival.world;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class OreBalanceTest {
    private static Map<String,JsonObject> data(String directory) throws Exception {
        var rows=new LinkedHashMap<String,JsonObject>();
        for(String file:List.of("default","resources"))for(var e:JsonParser.parseString(Files.readString(Path.of(directory,file+".json"))).getAsJsonObject().getAsJsonArray("veins")){
            var row=e.getAsJsonObject();rows.put(row.get("block").getAsString(),row);
        }
        return rows;
    }
    private static double volume(JsonObject r){return r.get("attempts").getAsDouble()*r.get("length").getAsDouble()*Math.pow(r.get("radius").getAsDouble(),2)/r.get("rarity").getAsDouble();}
    @Test void satisfactoryCommonDepositsAreExactlyPreservedWhileRareVeinsGainReachableVolume() throws Exception {
        var old=data("src/gametest/resources/fixtures/geology-0.10.4");var now=data("src/main/resources/data/primitive_survival/geology");
        var common=Set.of("primitive_survival:hematite_ore","primitive_survival:fine_sandstone","minecraft:copper_ore","minecraft:coal_ore");
        // Restored after the 0.10.4 baseline. It has its own deep, underground-only geometry.
        var redstone=now.remove("minecraft:redstone_ore");
        assertNotNull(redstone);
        assertEquals(-54,redstone.get("min_y").getAsInt());
        assertEquals(0,redstone.get("max_y").getAsInt());
        assertEquals(0,redstone.get("surface_rarity").getAsInt());
        assertEquals(8,redstone.get("max_blocks").getAsInt());
        old.remove("primitive_survival:quartz_vein");assertEquals(old.keySet(),now.keySet());
        for(var e:now.entrySet()){
            if(common.contains(e.getKey())){var geometry=e.getValue().deepCopy();geometry.remove("max_blocks");if(e.getKey().endsWith("fine_sandstone"))for(String field:List.of("surface_rarity","surface_radius","surface_depth"))geometry.remove(field);assertEquals(old.get(e.getKey()),geometry,e.getKey());continue;}
            if(e.getKey().equals("minecraft:diamond_ore")){
                var k=e.getValue();assertEquals(1,k.get("attempts").getAsInt());assertEquals(32,k.get("length").getAsInt());assertEquals(2,k.get("rarity").getAsInt());
                assertEquals(2,k.get("max_blocks").getAsInt());assertEquals(8,k.get("min_cover").getAsInt());assertEquals(0,k.get("surface_rarity").getAsInt());continue;
            }
            var r=e.getValue();assertTrue(r.get("min_y").getAsInt()>=-36,"Every rare vein has accessible centers at/above -36");
            if(e.getKey().endsWith("halite_ore"))assertTrue(volume(r)>volume(old.get(e.getKey()))*1.8);
            else{
                assertTrue(volume(r)>=volume(old.get(e.getKey()))*6,"Substantial candidate-volume increase for "+e.getKey());
                assertTrue(r.get("radius").getAsInt()>=2,"Visible, multi-block cross-section");
                assertTrue(r.get("surface_rarity").getAsInt()<old.get(e.getKey()).get("surface_rarity").getAsInt());
            }
        }
    }
    @Test void seededRareVeinsRemainAccessibleAcrossSeedsAndIncludeShallowDiamond() throws Exception {
        var rules=new ArrayList<>(SurfaceDepositsTest.rules("default"));rules.addAll(SurfaceDepositsTest.rules("resources"));
        rules.removeIf(r->r.id().matches(".*(hematite_ore|copper_ore|coal_ore|fine_sandstone)"));
        for(long seed:new long[]{42,2632026,-314159}){
            var found=new HashSet<String>();int diamonds=0,shallow=0;
            for(int x=-16;x<16;x++)for(int z=-16;z<16;z++)for(var v:GeologyPlan.regionDeposits(seed,x,z,rules,0)){
                if(v.id().equals("minecraft:diamond_ore")){diamonds++;if((v.ay()+v.by())/2>=0)shallow++;}
                for(int i=0;i<=16;i++){
                    double t=i/16.0;int px=(int)Math.round(v.ax()+(v.bx()-v.ax())*t),py=(int)Math.round(v.ay()+(v.by()-v.ay())*t),pz=(int)Math.round(v.az()+(v.bz()-v.az())*t);
                    if(py>=-40&&GeologyPlan.oreHost(v.id(),GeologyPlan.column(seed,px,pz).at(py)))found.add(v.id());
                }
            }
            assertTrue(found.contains("minecraft:redstone_ore"));
            assertEquals(14,found.size(),"Every rare mineral intersects its existing host above -40; seed="+seed);
            assertTrue(shallow>diamonds*.4&&shallow<diamonds*.55,"Diamond centers now span accessible negative and positive heights");
        }
    }
}
