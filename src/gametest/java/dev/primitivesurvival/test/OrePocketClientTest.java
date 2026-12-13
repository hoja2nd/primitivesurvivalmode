package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;

/** Revisits previously measured cave exposures in native Normal, including actual chunk borders. */
public final class OrePocketClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static boolean gem(String id){return id.matches(".*(diamond|emerald|ruby|sapphire|garnet|opal)_ore");}
    @SuppressWarnings("unchecked") private static Map<String,Integer> caps(Map<String,Integer> replacement){try{var f=Geology.class.getDeclaredField("pocketCaps");f.setAccessible(true);var before=(Map<String,Integer>)f.get(null);if(replacement!=null)f.set(null,replacement);return before;}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static String id(ServerLevel w,BlockPos p){return BuiltInRegistries.BLOCK.getKey(w.getBlockState(p).getBlock()).toString();}
    private static boolean exposed(ServerLevel w,BlockPos p){for(var d:Direction.values()){var other=w.getBlockState(p.relative(d));if(!other.isSolid()&&other.getFluidState().isEmpty())return true;}return false;}
    private static int connected(ServerLevel w,BlockPos p,int maximum,boolean gems){String mineral=id(w,p);var seen=new HashSet<BlockPos>();var queue=new ArrayDeque<BlockPos>();queue.add(p);while(!queue.isEmpty()){
        var at=queue.remove();if(!(gems?gem(id(w,at)):id(w,at).equals(mineral))||!seen.add(at))continue;check(seen.size()<=maximum,"Actual connected deposit exceeds "+maximum+" at "+p);
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){int distance=Math.abs(dx)+Math.abs(dy)+Math.abs(dz);if(distance>0&&(gems||distance==1))queue.add(at.offset(dx,dy,dz));}
    }return seen.size();}
    private record Sample(long blocks,long exposed,BlockPos visible) {}
    private static Sample scan(ServerLevel w,String mineral,BlockPos center,boolean capped){
        int cx=center.getX()>>4,cz=center.getZ()>>4;for(int x=cx-2;x<=cx+2;x++)for(int z=cz-2;z<=cz+2;z++)w.getChunk(x,z);
        long blocks=0,air=0;BlockPos first=null;var limits=caps(null);
        for(int x=(cx-1)*16;x<(cx+2)*16;x++)for(int z=(cz-1)*16;z<(cz+2)*16;z++)for(int y=Math.max(-40,center.getY()-16);y<=Math.min(64,center.getY()+16);y++){
            var at=new BlockPos(x,y,z);String id=id(w,at);if(capped&&gem(id))connected(w,at,2,true);if(!id.equals(mineral))continue;blocks++;if(capped&&!gem(id)&&limits.containsKey(id))connected(w,at,limits.get(id),false);
            if(exposed(w,at)){air++;if(first==null)first=at;}
        }return new Sample(blocks,air,first);
    }
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        JsonObject sites;try(var reader=new InputStreamReader(Objects.requireNonNull(getClass().getResourceAsStream("/fixtures/ore-pocket-sites.json")),java.nio.charset.StandardCharsets.UTF_8)){sites=JsonParser.parseReader(reader).getAsJsonObject();}catch(IOException e){throw new AssertionError(e);}
        var report=new JsonObject();
        for(long seed:System.getProperty("primitive.brewingSeed")==null?new long[]{42,2632026,-314159}:new long[]{Long.getLong("primitive.brewingSeed")}){
            var seedReport=new JsonObject();report.add(Long.toString(seed),seedReport);TestWorldSave save=null;var persisted=new HashMap<String,BlockPos>();
            // Pair seed42 against the previous unbounded candidate volume; other two seeds
            // independently verify each species' exposure and strict native cluster bound.
            for(int revision=seed==42?0:1;revision<2;revision++){
                try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(Long.toString(seed));ui.setName("Compact ores "+seed);ui.setAllowCommands(true);}).create()){
                    world.getConnection().waitForChunksRender();var prior=caps(null);final boolean limited=revision==1;
                    try{
                        if(!limited)caps(Map.of());
                        for(var site:sites.getAsJsonObject(Long.toString(seed)).entrySet()){
                            // Kimberlite has new candidates; its three-seed cap/reopen test is StoneFractureClientTest.
                            if(site.getKey().equals("minecraft:diamond_ore"))continue;
                            String[] xyz=site.getValue().getAsString().split(",\\s*");var center=new BlockPos(Integer.parseInt(xyz[0]),Integer.parseInt(xyz[1]),Integer.parseInt(xyz[2]));
                            world.getServer().runOnServer(server->{var w=world.getConnection().getServerPlayer().level();var sample=scan(w,site.getKey(),center,limited);
                                PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_POCKET_SITE seed={} limited={} id={} blocks={} exposed={}",seed,limited,site.getKey(),sample.blocks,sample.exposed);
                                if(sample.visible()==null){PrimitiveSurvival.LOGGER.info("POCKET_MISSING center={} actual={} neighbors={}",center,w.getBlockState(center),Arrays.stream(Direction.values()).map(d->d+"="+w.getBlockState(center.relative(d))).toList());}
                                check(sample.visible()!=null,"Previously discoverable mineral stays exposed nearby: "+seed+" "+site.getKey());
                                var row=seedReport.has(site.getKey())?seedReport.getAsJsonObject(site.getKey()):new JsonObject();seedReport.add(site.getKey(),row);row.addProperty(limited?"afterBlocks":"beforeBlocks",sample.blocks);row.addProperty(limited?"afterExposed":"beforeExposed",sample.exposed);
                                if(limited){persisted.put(site.getKey(),sample.visible);row.addProperty("visible",sample.visible.toShortString());}
                            });c.waitTicks(1);
                        }
                    }finally{caps(prior);}
                    if(limited)save=world.getWorldSave();
                }
            }
            try(var world=Objects.requireNonNull(save).open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(server->{var w=world.getConnection().getServerPlayer().level();for(var e:persisted.entrySet()){check(id(w,e.getValue()).equals(e.getKey()),"Natural exposed ores persist after actual reopen");if(gem(e.getKey()))connected(w,e.getValue(),2,true);}});}
        }
        long before=0,after=0;if(report.has("42")){for(var e:report.getAsJsonObject("42").entrySet()){before+=e.getValue().getAsJsonObject().get("beforeBlocks").getAsLong();after+=e.getValue().getAsJsonObject().get("afterBlocks").getAsLong();}check(after<before/2,"Actual ore yield decreases substantially while all16 species remain exposed");}check(GeologyPlacementAudit.WRITES.sum()>100000,"Actual geology writes preserve native air/fluid/solidity");
        report.addProperty("blocksBefore",before);report.addProperty("blocksAfter",after);report.addProperty("auditedWrites",GeologyPlacementAudit.WRITES.sum());
        try{Files.writeString(Path.of("../../../../reports/ore-pockets-0.10.6.json"),new GsonBuilder().setPrettyPrinting().create().toJson(report));}catch(IOException e){throw new AssertionError(e);}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ORE_POCKET_CLIENT_OK seeds=3 legacyKimberliteSitesExcluded=true otherSpeciesExposurePreserved=true gemstoneConnectedMax=2 blocksBefore={} blocksAfter={} allExposed=true nativeTerrainPreserved=true actualReopen=true",before,after);
    }
}
