package dev.primitivesurvival.world;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SurfaceDepositsTest {
    static List<GeologyPlan.Ore> rules(String file) throws Exception {
        var rows=new ArrayList<GeologyPlan.Ore>();
        var json=JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/primitive_survival/geology/"+file+".json"))).getAsJsonObject();
        for(var element:json.getAsJsonArray("veins")){
            var v=element.getAsJsonObject();String id=v.get("block").getAsString();int radius=v.get("radius").getAsInt();
            rows.add(new GeologyPlan.Ore(id,v.get("min_y").getAsInt(),v.get("max_y").getAsInt(),v.get("attempts").getAsInt(),v.get("length").getAsInt(),radius,v.get("rarity").getAsInt(),
                v.has("province_size")?v.get("province_size").getAsInt():128,v.has("vertical_radius")?v.get("vertical_radius").getAsDouble():id.endsWith("fine_sandstone")?1/Math.sqrt(2):radius,
                v.has("surface_rarity")?v.get("surface_rarity").getAsInt():0,v.has("surface_radius")?v.get("surface_radius").getAsInt():1,v.has("surface_depth")?v.get("surface_depth").getAsInt():1));
        }
        return rows;
    }
    @Test void surfaceOresIncludeFineSandstoneButExcludeUndergroundKimberlite() throws Exception {
        var rows=new ArrayList<>(rules("default"));rows.addAll(rules("resources"));
        assertEquals(16,rows.stream().filter(r->r.surfaceRarity()>0).count());
        var diamond=rows.stream().filter(r->r.id().equals("minecraft:diamond_ore")).findFirst().orElseThrow();
        assertEquals(0,diamond.surfaceRarity());
        assertTrue(GeologyPlan.outcrops(42,0,0,List.of(diamond),0).isEmpty());
        var fine=rows.stream().filter(r->r.id().endsWith("fine_sandstone")).findFirst().orElseThrow();
        assertEquals(1,fine.surfaceRarity());assertEquals(3,fine.surfaceRadius());assertEquals(3,fine.surfaceDepth());
        for(var row:rows)if(row.surfaceRarity()>0){assertTrue(row.surfaceRadius()<=3);assertTrue(row.surfaceDepth()<=6);}
        for(long seed:new long[]{42,2632026,-314159})for(var row:rows)if(row.surfaceRarity()>0){
            boolean found=false;
            outer:for(int x=-4096;x<=4096;x+=32)for(int z=-4096;z<=4096;z+=32){
                for(var outcrop:GeologyPlan.outcrops(seed,x,z,List.of(row),0)){
                    assertEquals(GeologyPlan.outcrops(seed,x,z,List.of(row),0),GeologyPlan.outcrops(seed,x,z,List.of(row),0));
                    if(row.provinceSize()>128)assertTrue(GeologyPlan.veins(seed,x,z,List.of(row)).stream().anyMatch(v->v.contains(outcrop.x(),(int)Math.round(v.ay()),outcrop.z())));
                    found=true;break outer;
                }
            }
            assertTrue(found,"Surface candidate exists for "+row.id()+" seed="+seed);
        }
    }
    @Test void giantSaltBodiesAreRegionalThickAndContinueAcrossChunkAndEarthSeams() throws Exception {
        var salt=rules("resources").stream().filter(r->r.id().endsWith("halite_ore")).findFirst().orElseThrow();
        assertEquals(1024,salt.provinceSize());assertEquals(3,salt.rarity());
        for(long seed:new long[]{42,2632026,-314159}){
            int occupied=0,empty=0;
            for(int rx=-8;rx<8;rx++)for(int rz=-8;rz<8;rz++){
                var candidates=new ArrayList<GeologyPlan.Vein>();
                for(int x=0;x<8;x++)for(int z=0;z<8;z++)candidates.addAll(GeologyPlan.regionDeposits(seed,rx*8+x,rz*8+z,List.of(salt),0));
                assertTrue(candidates.size()<=1);
                if(candidates.isEmpty()){empty++;continue;}occupied++;
                var v=candidates.getFirst();assertEquals(512,Math.hypot(v.bx()-v.ax(),v.bz()-v.az()),1e-6);assertEquals(72,v.radius());assertEquals(9,v.verticalRadius());
                int x=(int)Math.round((v.ax()+v.bx())/2),z=(int)Math.round((v.az()+v.bz())/2),y=(int)v.ay();
                assertTrue(v.contains(x,y+8,z));assertFalse(v.contains(x,y+10,z));
                int chunks=0;for(int px=x-320;px<=x+320;px+=16)for(int pz=z-320;pz<=z+320;pz+=16)
                    if(GeologyPlan.veins(seed,px,pz,List.of(salt)).contains(v))chunks++;
                assertTrue(chunks>=100,"A giant salt lens spans many chunks");
            }
            assertTrue(occupied>55&&occupied<115);assertTrue(empty>130,"Most regions have no salt body");
            for(int z=-4096;z<=4096;z+=128){
                var a=GeologyPlan.veins(seed,-4096,z,List.of(salt),8192);var b=GeologyPlan.veins(seed,4096,z,List.of(salt),8192);
                assertEquals(a.size(),b.size());for(int i=0;i<a.size();i++)assertEquals(a.get(i).ax()+8192,b.get(i).ax(),1e-8);
                var ca=GeologyPlan.outcrops(seed,-4096,z,List.of(salt),8192);var cb=GeologyPlan.outcrops(seed,4096,z,List.of(salt),8192);
                assertEquals(ca.size(),cb.size());for(int i=0;i<ca.size();i++)assertEquals(ca.get(i).x()+8192,cb.get(i).x());
            }
        }
    }
}
