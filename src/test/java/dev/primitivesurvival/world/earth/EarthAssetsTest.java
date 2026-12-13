package dev.primitivesurvival.world.earth;

import com.google.gson.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Validate the shipped offline dataset, not a synthetic stand-in for it. */
final class EarthAssetsTest {
    private static InputStream resource(String path) {
        var in=EarthAssetsTest.class.getResourceAsStream("/data/primitive_survival/"+path);
        assertNotNull(in,path);return in;
    }
    private static JsonObject json(String path)throws IOException {
        try(var reader=new InputStreamReader(resource(path),java.nio.charset.StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
    private static BufferedImage image(String path)throws IOException {
        try(var in=resource(path)){return ImageIO.read(in);}
    }
    private static int sample(BufferedImage image,double longitude,double latitude) {
        int x=(int)Math.floor((longitude+180)/360*image.getWidth());
        int y=(int)Math.floor((90-latitude)/180*image.getHeight());
        return image.getRaster().getSample(x,y,0)-64;
    }
    @Test void packagedDataMatchesItsProvenanceChecksums()throws Exception {
        var manifest=json("earth/manifest.json");
        assertEquals(6,manifest.getAsJsonObject("sources").size());
        for(var entry:manifest.getAsJsonObject("output_sha256").entrySet()) {
            String name=entry.getKey().replace("src/main/resources/data/primitive_survival/","");
            try(var in=resource(name)) {
                assertEquals(entry.getValue().getAsString(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes())),name);
            }
        }
        assertEquals(3,manifest.getAsJsonObject("client_atlas_sha256").size());
        for(var entry:manifest.getAsJsonObject("client_atlas_sha256").entrySet()){
            try(var in=EarthAssetsTest.class.getResourceAsStream("/"+entry.getKey())){
                assertNotNull(in);assertEquals(entry.getValue().getAsString(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes())));
            }
        }
        for(String mode:new String[]{"earth_test","earth","earth_small"}) {
            var stats=manifest.getAsJsonObject("validation").getAsJsonObject(mode);
            assertEquals(0,stats.get("climate_no_data_land").getAsInt());
            assertTrue(stats.get("river_pixels").getAsInt()>1000);
            assertTrue(stats.get("lake_pixels").getAsInt()>1000);
            assertTrue(stats.get("land_neighbor_slope_p99_after").getAsDouble()<stats.get("land_neighbor_slope_p99_before").getAsDouble(),"Rounded DEM reduces extreme local slopes");
        }
    }
    @Test void actualReliefBathymetryWaterAndSeamSurviveOfflineProcessing()throws Exception {
        var terrain=image("novoatlas/heightmap/earth_terrain.png");
        assertEquals(8192,terrain.getWidth());assertEquals(4096,terrain.getHeight());
        assertEquals(16,terrain.getSampleModel().getSampleSize(0));
        assertTrue(sample(terrain,86.925,27.988)>190,"Himalayas");
        assertTrue(sample(terrain,-68,-20)>140,"Andes highlands east of the Pacific coastal strip");
        assertTrue(sample(terrain,85,32)>170,"Tibetan plateau");
        assertTrue(sample(terrain,0,0)<63,"Gulf of Guinea");
        assertTrue(sample(terrain,-150,0)<0,"Pacific bathymetry");
        for(int z=0;z<terrain.getHeight();z++)assertEquals(terrain.getRaster().getSample(0,z,0),terrain.getRaster().getSample(8191,z,0),"Pacific raster seam");
        var water=image("novoatlas/heightmap/earth_water.png");
        for(double[] lake:new double[][]{{33,-1},{108,53.5},{-82.4,44.8}}) {
            assertTrue(sample(water,lake[0],lake[1])>sample(terrain,lake[0],lake[1]),"Actual natural lake has depth");
        }
        assertTrue(sample(water,108,53.5)>75,"Baikal water level follows the rounded inland shoreline, not its deep lake bottom");
    }
    @Test void sourceClimateAndQuartCoordinateMapAgree()throws Exception {
        var image=image("novoatlas/biome_map/earth.png");
        for(Object[] place:new Object[][]{{15.,23.,0xD9C785},{-64.,-4.,0x31852C}}) {
            int x=(int)(((double)place[0]+180)/360*8192),z=(int)((90-(double)place[1])/180*4096);
            assertEquals((int)place[2],image.getRGB(x,z)&0xFFFFFF,"Actual Sahara/Amazon climate");
        }
        assertEquals(4,json("novoatlas/map_info/earth.json").getAsJsonObject("scaling").getAsJsonObject("horizontal_scale").get("value").getAsDouble());
        assertEquals(1,json("novoatlas/map_info/earth_biomes.json").getAsJsonObject("scaling").getAsJsonObject("horizontal_scale").get("value").getAsDouble());
    }
    @Test void compactEarthKeepsRealFeaturesAndBoundsCoastalCliffs()throws Exception {
        var terrain=image("novoatlas/heightmap/earth_small_terrain.png");
        assertEquals(4096,terrain.getWidth());assertEquals(2048,terrain.getHeight());
        assertTrue(sample(terrain,86.925,27.988)>130);assertTrue(sample(terrain,85,32)>120);
        assertTrue(sample(terrain,-68,-20)>110);assertTrue(sample(terrain,0,0)<63);
        var raster=terrain.getRaster();
        for(int z=0;z<terrain.getHeight();z++)for(int x=0;x<terrain.getWidth();x++) {
            int value=raster.getSample(x,z,0);
            assertTrue(Math.abs(value-raster.getSample((x+1)%terrain.getWidth(),z,0))<=8,"X height step at "+x+","+z);
            if(z+1<terrain.getHeight())assertTrue(Math.abs(value-raster.getSample(x,z+1,0))<=8,"Z height step");
        }
        assertEquals(2,json("novoatlas/map_info/earth_small.json").getAsJsonObject("scaling").getAsJsonObject("horizontal_scale").get("value").getAsDouble());
        assertEquals(4,json("novoatlas/map_info/earth.json").getAsJsonObject("scaling").getAsJsonObject("horizontal_scale").get("value").getAsDouble(),"Legacy world scale remains unchanged");
        assertEquals("primitive_survival:earth_small_caves",json("worldgen/world_preset/earth_small.json").getAsJsonObject("dimensions").getAsJsonObject("minecraft:overworld").getAsJsonObject("generator").get("underground_density_function").getAsString());
        assertEquals("novoatlas:caves",json("worldgen/world_preset/earth.json").getAsJsonObject("dimensions").getAsJsonObject("minecraft:overworld").getAsJsonObject("generator").get("underground_density_function").getAsString(),"Legacy cave selection stays unchanged");
    }

    @Test void legacyWorldGenerationDataAndSettingsRemainUnchanged()throws Exception {
        var expected=java.util.Map.ofEntries(
            java.util.Map.entry("novoatlas/heightmap/earth_terrain.png","f942558c5eb38a083ff8dac7b05e6ec2aed2a2a1388d0a851946a914d8d4ec4b"),
            java.util.Map.entry("novoatlas/heightmap/earth_water.png","5e29cc941470eeb56ebcc5b7560f48d7eedee964857ae6e79fc8d702c5edb992"),
            java.util.Map.entry("novoatlas/biome_map/earth.png","e1b90cf55d619222c2ad507a975ea4d662583a0f610a66058c834fbad2811bb1"),
            java.util.Map.entry("novoatlas/map_info/earth.json","3d03048e80e444c0531af7658c0d95e806e50ebe7effe1d7e14ea83e15474863"),
            java.util.Map.entry("novoatlas/map_info/earth_biomes.json","4ccc8410ebbf7d5993f5e40dd97bb016367e2906b0642427b62c01d5e6491188"),
            java.util.Map.entry("worldgen/world_preset/earth.json","e798f4ee47fb952243c2994a75a1bca0f4730757637daa915021d4b5eea2693b"));
        for(var entry:expected.entrySet())try(var in=resource(entry.getKey())) {
            var bytes=in.readAllBytes();
            if(entry.getKey().endsWith(".json"))bytes=new String(bytes,java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            assertEquals(entry.getValue(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)),entry.getKey());
        }
    }
    @Test void japaneseLowlandsAndNativeCherryGrovesRemainDistinct()throws Exception {
        var terrain=image("novoatlas/heightmap/earth_small_terrain.png");var biomes=image("novoatlas/biome_map/earth_small.png");
        assertTrue(sample(terrain,139.76,35.68)<=80,"Tokyo/Kanto remains lowland");
        assertTrue(sample(terrain,135.5,34.69)<=80,"Osaka remains lowland");
        int cherries=0,mountains=0,lowlands=0;
        for(int y=(int)((90-42.)/180*2048);y<(int)((90-31.)/180*2048);y++)for(int x=(int)((129.+180)/360*4096);x<(int)((143.+180)/360*4096);x++){
            if((biomes.getRGB(x,y)&0xffffff)==0xE7ACC7)cherries++;
            int height=terrain.getRaster().getSample(x,y,0)-64;if(height>=95)mountains++;if(height>=64&&height<80)lowlands++;
        }
        assertTrue(cherries>50&&mountains>50&&lowlands>200,"Japan keeps lowland, mountain and cherry foothill regions");
    }

    @Test void realVolcanoesUseLargerDiverseGvpLandforms()throws Exception {
        var forms=new java.util.HashSet<String>();int landforms=0,smallest=Integer.MAX_VALUE,largest=0;
        try(var reader=new InputStreamReader(resource("earth/volcanoes.json"),java.nio.charset.StandardCharsets.UTF_8)){
            for(var entry:JsonParser.parseReader(reader).getAsJsonArray()){
                var site=entry.getAsJsonObject();if(site.get("compact_landform").isJsonNull())continue;
                var form=site.getAsJsonObject("compact_landform");forms.add(form.get("kind").getAsString());landforms++;
                int radius=form.get("radius_blocks").getAsInt();smallest=Math.min(smallest,radius);largest=Math.max(largest,radius);
                assertTrue(form.get("crater_radius_blocks").getAsInt()>=10,"A summit has space for a visible contained lake");
            }
        }
        assertEquals(java.util.Set.of("stratocone","shield","caldera","complex","field","dome"),forms);
        assertTrue(landforms>500&&smallest>=28&&largest>=50,"Enlarge the former20-block identical cones with varied measured-site footprints");
    }

}
