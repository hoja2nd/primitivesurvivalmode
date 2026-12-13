package dev.primitivesurvival.world.earth;

import com.exoticworlds.api.v1.option.GenerationOptions;
import com.exoticworlds.api.v1.shape.LoopSpans;
import com.exoticworlds.api.v1.shape.ShapeDimensions;
import com.google.gson.JsonParser;
import com.thedeathlycow.novoatlas.impl.gen.chunk.ImageBasedChunkGenerator;
import dev.primitivesurvival.world.VolcanicPlan;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldDimensions;

/** Small integration layer; image generation and seamless entity/chunk folding stay upstream. */
public final class EarthWorld {
    private static final Map<EarthProjection, Catalog> CATALOGS = new HashMap<>();

    public static EarthProjection projection(ChunkGenerator generator) {
        if (!(generator instanceof ImageBasedChunkGenerator image)) return null;
        var key = image.getMapInfo().unwrapKey().orElse(null);
        if (key == null || !key.identifier().getNamespace().equals("primitive_survival")) return null;
        return switch (key.identifier().getPath()) {
            case "earth" -> EarthProjection.LEGACY;
            case "earth_small" -> EarthProjection.EARTH;
            case "earth_test" -> EarthProjection.TEST;
            default -> null;
        };
    }

    /** Called only for our opt-in presets. Stored engine codecs carry the geometry across reloads. */
    public static WorldDimensions withEarthShape(WorldDimensions dimensions) {
        var map = projection(dimensions.overworld());
        if (map == null) return dimensions;
        return ShapeDimensions.withSpans(dimensions, LoopSpans.ofWidth(Direction.Axis.X, map.width()/16),
            LoopSpans.NONE, LoopSpans.NONE, GenerationOptions.DEFAULT);
    }

    public static synchronized void initialize() {
        if (!CATALOGS.isEmpty()) return;
        try (var stream = EarthWorld.class.getResourceAsStream("/data/primitive_survival/earth/volcanoes.json")) {
            if (stream == null) throw new IllegalStateException("Missing packaged GVP volcano catalog");
            var points = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
            for (var map : List.of(EarthProjection.EARTH, EarthProjection.LEGACY, EarthProjection.TEST)) {
                var bins = new HashMap<Long, List<Site>>();
                for (var element : points) {
                    var p = element.getAsJsonObject();
                    if (p.get("elevation").isJsonNull() || p.get("elevation").getAsInt() <= 0) continue;
                    var at = map.toWorld(p.get("longitude").getAsDouble(), p.get("latitude").getAsDouble());
                    int x = (int)Math.floor(at.x()), z = (int)Math.floor(at.z());
                    int radius = Math.max(map.equals(EarthProjection.EARTH)?48:3, (int)((28 + Math.min(32, p.get("elevation").getAsInt()/180.0)) * map.width()/32768.0));
                    boolean landform=p.has("compact_landform")&&!p.get("compact_landform").isJsonNull();
                    var site = new Site(x,z,radius,p.get("active").getAsBoolean()?VolcanicPlan.Type.ACTIVE:VolcanicPlan.Type.DORMANT,landform);
                    bins.computeIfAbsent(bin(Math.floorDiv(x,64),Math.floorDiv(z,64)), ignored -> new ArrayList<>()).add(site);
                }
                CATALOGS.put(map,new Catalog(map,bins));
            }
        } catch (java.io.IOException failure) { throw new IllegalStateException("Cannot read GVP catalog",failure); }
    }

    public static VolcanicPlan.Zone volcanoZone(EarthProjection map,int x,int z) {
        var catalog = CATALOGS.get(map);
        if (catalog == null) throw new IllegalStateException("Earth catalog not initialized");
        int canonicalX = (int)map.foldX(x), bx = Math.floorDiv(canonicalX,64), bz = Math.floorDiv(z,64);
        var best = new VolcanicPlan.Zone(VolcanicPlan.Type.NONE,0,0,0,0);
        double nearest=Double.POSITIVE_INFINITY;
        boolean bestActiveCore=false;
        for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) {
            int binX = Math.floorMod(bx+dx+map.width()/128,map.width()/64)-map.width()/128;
            for(var site:catalog.bins.getOrDefault(bin(binX,bz+dz),List.of())) {
                double distance = Math.hypot(map.shortestDeltaX(site.x,canonicalX),z-site.z);
                double weight = Math.clamp((site.radius-distance)/Math.max(2,site.radius*.3),0,1);
                boolean activeCore=map.equals(EarthProjection.EARTH)&&site.type==VolcanicPlan.Type.ACTIVE&&distance<=16;
                boolean compactTie=map.equals(EarthProjection.EARTH)&&weight>0&&weight==best.weight()&&(distance<nearest||distance==nearest&&site.type==VolcanicPlan.Type.ACTIVE);
                if(activeCore&&!bestActiveCore||activeCore==bestActiveCore&&(weight>best.weight()||compactTie)){best=new VolcanicPlan.Zone(site.type,weight,site.x,site.z,site.radius);nearest=distance;bestActiveCore=activeCore;}
            }
        }
        return best;
    }

    /** Core-adjacent chunks can host a bowl when a summit falls on a chunk edge or above a cave. */
    public static List<VolcanicPlan.Zone> activeCores(EarthProjection map,int chunkX,int chunkZ){
        if(!map.equals(EarthProjection.EARTH))return List.of();
        var catalog=CATALOGS.get(map);int bx=Math.floorDiv(chunkX*16,64),bz=Math.floorDiv(chunkZ*16,64);
        var sites=new ArrayList<Site>();
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(var site:catalog.bins.getOrDefault(bin(bx+dx,bz+dz),List.of()))if(site.landform&&site.type==VolcanicPlan.Type.ACTIVE){
            double distanceToChunk=Math.hypot(site.x-Math.clamp(site.x,chunkX*16,chunkX*16+15),site.z-Math.clamp(site.z,chunkZ*16,chunkZ*16+15));
            if(distanceToChunk>8)continue;
            sites.add(site);
        }
        sites.sort(Comparator.comparingDouble(site->Math.hypot(site.x-(chunkX*16+8),site.z-(chunkZ*16+8))));
        return sites.stream().map(site->new VolcanicPlan.Zone(site.type,1,site.x,site.z,site.radius)).toList();
    }

    private static long bin(int x,int z) { return ((long)x<<32) ^ (z&0xffffffffL); }
    private record Site(int x,int z,int radius,VolcanicPlan.Type type,boolean landform) {}
    private record Catalog(EarthProjection projection,Map<Long,List<Site>> bins) {}
    private EarthWorld() {}
}
