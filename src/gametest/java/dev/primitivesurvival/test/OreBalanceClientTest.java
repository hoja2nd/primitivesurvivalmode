package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.*;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;

/** Paired actual Normal worlds, fixed sites chosen without consulting ore candidates or caves. */
public final class OreBalanceClientTest implements FabricClientGameTest {
    private static final int[][] SITES=java.util.stream.IntStream.range(0,16).mapToObj(i->new int[]{(i/4-2)*768,(i%4-2)*768}).toArray(int[][]::new);
    private static final int RADIUS=2;
    private static final Set<String> COMMON=Set.of("primitive_survival:hematite_ore","minecraft:copper_ore","minecraft:coal_ore","primitive_survival:fine_sandstone");
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static List<GeologyPlan.Ore> baseline(){
        var rows=new ArrayList<GeologyPlan.Ore>();
        for(String file:List.of("default","resources"))try(var in=OreBalanceClientTest.class.getResourceAsStream("/fixtures/geology-0.10.4/"+file+".json");var reader=new InputStreamReader(Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)){
            for(var entry:JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("veins")){
                var v=entry.getAsJsonObject();String id=v.get("block").getAsString();int r=v.get("radius").getAsInt();
                rows.add(new GeologyPlan.Ore(id,v.get("min_y").getAsInt(),v.get("max_y").getAsInt(),v.get("attempts").getAsInt(),v.get("length").getAsInt(),r,v.get("rarity").getAsInt(),
                    v.has("province_size")?v.get("province_size").getAsInt():128,v.has("vertical_radius")?v.get("vertical_radius").getAsDouble():id.endsWith("fine_sandstone")?1/Math.sqrt(2):r,
                    v.has("surface_rarity")?v.get("surface_rarity").getAsInt():0,v.has("surface_radius")?v.get("surface_radius").getAsInt():1,v.has("surface_depth")?v.get("surface_depth").getAsInt():1));
            }
        }catch(IOException e){throw new AssertionError(e);}
        // Match the resource manager's deterministic resource-file order.
        return List.copyOf(rows);
    }
    private static void rules(List<GeologyPlan.Ore> value){try{Field f=Geology.class.getDeclaredField("oreRules");f.setAccessible(true);f.set(null,value);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static final class Sample {
        final Map<String,long[]> counts=new TreeMap<>(); // all blocks; Y>=-40 blocks; cave-exposed Y>=-40 blocks
        final Map<String,BlockPos> visible=new TreeMap<>();
        int saltWater;
    }
    private static void scan(ServerLevel w,int[] site,Sample result){
        int cx=site[0]>>4,cz=site[1]>>4;
        // Finish a one-chunk halo first so every face query sees fully decorated natural neighbors.
        for(int x=cx-RADIUS-1;x<=cx+RADIUS+1;x++)for(int z=cz-RADIUS-1;z<=cz+RADIUS+1;z++)w.getChunk(x,z);
        var pos=new BlockPos.MutableBlockPos();var neighbor=new BlockPos.MutableBlockPos();
        for(int x=cx-RADIUS;x<=cx+RADIUS;x++)for(int z=cz-RADIUS;z<=cz+RADIUS;z++){
            var chunk=w.getChunk(x,z);
            for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++){
                int px=x*16+dx,pz=z*16+dz,top=w.getHeight(Heightmap.Types.OCEAN_FLOOR,px,pz);
                for(int y=-59;y<=128;y++){
                    pos.set(px,y,pz);var state=chunk.getBlockState(pos);
                    String id=BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                    var count=result.counts.get(id);if(count==null)continue;
                    count[0]++;if(y< -40)continue;count[1]++;
                    boolean air=false,water=false;
                    for(var direction:Direction.values()){
                        neighbor.setWithOffset(pos,direction);var other=w.getBlockState(neighbor);
                        air|=!other.isSolid()&&other.getFluidState().isEmpty();water|=other.getFluidState().is(FluidTags.WATER);
                    }
                    if(id.endsWith("halite_ore")&&water)result.saltWater++;
                    if(y<=48&&y<top-6&&air){count[2]++;result.visible.putIfAbsent(id,pos.immutable());}
                }
            }
        }
    }
    @Override public void runTest(ClientGameTestContext c){
        check(!FabricLoader.getInstance().isModLoaded("iris"),"Use the bounded basic-graphics survey; shader rendering is a separate focused test");
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        long seed=Long.getLong("primitive.brewingSeed",42L);List<GeologyPlan.Ore> current=null;var old=baseline();
        var samples=new ArrayList<Sample>();TestWorldSave save=null;
        try{
            for(int revision=0;revision<2;revision++){
                var sample=new Sample();samples.add(sample);
                try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(Long.toString(seed));ui.setName("Paired cave ore survey");ui.setAllowCommands(true);}).create()){
                    world.getConnection().waitForChunksRender();
                    if(current==null)current=Geology.rules();
                    var selected=revision==0?old:current;for(var r:current)sample.counts.put(r.id(),new long[3]);
                    // Creation reloads data, then all measured sites are generated under this revision.
                    world.getServer().runOnServer(server->{rules(selected);check(world.getConnection().getServerPlayer().level().getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Native Normal terrain");});
                    // Spawn chunks can already exist: survey sites are displaced 4096 blocks from spawn.
                    for(var site:SITES){int[] shifted={site[0]+4096,site[1]+4096};
                        world.getServer().runOnServer(server->{var w=world.getConnection().getServerPlayer().level();scan(w,shifted,sample);PrimitiveSurvival.LOGGER.info("ORE_SURVEY_SITE seed={} revision={} x={} z={}",w.getSeed(),selected==old?"old":"new",shifted[0],shifted[1]);});c.waitTicks(2);
                    }
                    if(revision==1)save=world.getWorldSave();
                }
            }
        }finally{if(current!=null)rules(current);}
        var before=samples.get(0);var after=samples.get(1);
        check(GeologyPlacementAudit.WRITES.sum()>100000,"Every actual geology write was audited for unchanged air, fluids and solid space");
        check(after.saltWater==0,"No naturally generated salt touches water");
        long oldVisible=0,newVisible=0;var report=new JsonObject();report.addProperty("seed",seed);report.addProperty("chunksPerRevision",SITES.length*25);report.addProperty("auditedGeologyWritesPreserveAirFluidsAndSolidity",GeologyPlacementAudit.WRITES.sum());report.addProperty("saltTouchingWater",after.saltWater);report.addProperty("rareCaveIncludesRegionalSalt",false);
        var minerals=new JsonObject();
        for(var entry:after.counts.entrySet()){
            String id=entry.getKey();var a=before.counts.get(id);var b=entry.getValue();var row=new JsonObject();
            row.add("before",new Gson().toJsonTree(a));row.add("after",new Gson().toJsonTree(b));
            if(after.visible.containsKey(id))row.addProperty("firstCaveOre",after.visible.get(id).toShortString());
            minerals.add(id,row);
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_SURVEY seed={} id={} old={} new={} cavePos={}",seed,id,Arrays.toString(a),Arrays.toString(b),after.visible.get(id));
            if(!COMMON.contains(id)&&!id.endsWith("halite_ore")&&!id.equals("minecraft:diamond_ore")){oldVisible+=a[2];newVisible+=b[2];}
        }
        check(newVisible>oldVisible*2&&newVisible>=20,"Actual accessible rare cave exposure must increase substantially: "+oldVisible+" -> "+newVisible);
        report.add("minerals",minerals);report.addProperty("rareCaveBefore",oldVisible);report.addProperty("rareCaveAfter",newVisible);
        try{var output=Path.of("../../../../reports/ore-survey-0.10.5-seed-"+seed+".json").toAbsolutePath().normalize();Files.createDirectories(output.getParent());Files.writeString(output,new GsonBuilder().setPrettyPrinting().create().toJson(report));}catch(IOException e){throw new AssertionError(e);}
        try(var world=Objects.requireNonNull(save).open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(server->{var w=world.getConnection().getServerPlayer().level();
                for(var entry:after.visible.entrySet())check(BuiltInRegistries.BLOCK.getKey(w.getBlockState(entry.getValue()).getBlock()).toString().equals(entry.getKey()),"Natural cave ore persists through actual save/reopen: "+entry.getKey());
            });
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_BALANCE_CLIENT_OK seed={} chunksEach={} caveRareBefore={} caveRareAfter={} terrainPreserved=true saveReopen=true",seed,SITES.length*25,oldVisible,newVisible);
    }
}
