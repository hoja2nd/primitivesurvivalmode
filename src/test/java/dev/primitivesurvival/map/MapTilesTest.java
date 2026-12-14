package dev.primitivesurvival.map;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
final class MapTilesTest {
    @TempDir Path directory;
    @Test void negativeCoordinatesAndSnapshotSaveLoadKeepExploredColors()throws Exception{
        var tiles=new MapTiles();var pixels=new int[256];for(int i=0;i<256;i++)pixels[i]=0xFF000000|i;
        tiles.put(-1,2,pixels);assertEquals(pixels[255],tiles.sample(-1,47));assertEquals(MapTiles.UNKNOWN,tiles.sample(0,47));
        var saved=tiles.copy();tiles.put(-1,2,new int[256]);var file=directory.resolve("world/overworld.map.gz");saved.save(file);
        assertEquals(pixels[255],MapTiles.load(file).sample(-1,47));assertEquals(1,MapTiles.load(file).size());
        assertEquals(0,MapTiles.load(directory.resolve("other-world.map.gz")).size());
    }
    @Test void dimensionsPersistIndependentPixelsAtIdenticalCoordinates()throws Exception{
        assertEquals(Integer.toHexString("minecraft:overworld".hashCode())+".map.gz",MapTiles.fileName("minecraft:overworld"));
        var names=java.util.List.of("minecraft:overworld","minecraft:the_nether","minecraft:the_end");
        for(int i=0;i<3;i++){
            var cache=new MapTiles();
            var pixel=new int[256];
            pixel[0]=0xffa52450+i;
            cache.put(0,0,pixel);
            cache.save(directory.resolve(MapTiles.fileName(names.get(i))));
        }
        for(int i=0;i<3;i++)
            assertEquals(0xffa52450+i,MapTiles.load(directory.resolve(MapTiles.fileName(names.get(i)))).sample(0,0));
    }
    @Test void cacheEvictsOldTilesAndRejectsMalformedTileDimensions(){
        var tiles=new MapTiles();var colors=new int[256];java.util.Arrays.fill(colors,0xFFABCD12);
        for(int x=0;x<=4096;x++)tiles.put(x,0,colors);
        assertEquals(0xFFABCD12,tiles.sample(0,0));
        for(int x=4097;x<MapTiles.LIMIT+10;x++)tiles.put(x,0,colors);
        assertEquals(MapTiles.LIMIT,tiles.size());assertEquals(MapTiles.UNKNOWN,tiles.sample(0,0));assertEquals(0xFFABCD12,tiles.sample(MapTiles.LIMIT*16,0));
        assertThrows(IllegalArgumentException.class,()->tiles.put(0,0,new int[1]));
    }
}
