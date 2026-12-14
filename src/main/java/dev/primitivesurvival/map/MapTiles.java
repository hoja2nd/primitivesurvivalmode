package dev.primitivesurvival.map;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Bounded explored surface cache, one color per block; unknown terrain stays unknown. */
public final class MapTiles {
    public static final int LIMIT=65_536, UNKNOWN=0xFF22262C;
    private final LinkedHashMap<Long,int[]> tiles=new LinkedHashMap<>();
    public static String fileName(String dimension) {
        if ("minecraft:overworld".equals(dimension)) return Integer.toHexString(dimension.hashCode())+".map.gz";
        return Base64.getUrlEncoder().withoutPadding().encodeToString(dimension.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".map.gz";
    }
    public static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
    public void put(int chunkX,int chunkZ,int[] colors){
        if(colors.length!=256)throw new IllegalArgumentException("16x16 terrain tile required");
        long key=key(chunkX,chunkZ);tiles.remove(key);tiles.put(key,colors.clone());
        while(tiles.size()>LIMIT)tiles.remove(tiles.keySet().iterator().next());
    }
    public int sample(int x,int z){var tile=tiles.get(key(Math.floorDiv(x,16),Math.floorDiv(z,16)));return tile==null?UNKNOWN:tile[Math.floorMod(z,16)*16+Math.floorMod(x,16)];}
    public int size(){return tiles.size();}
    // Tile arrays are owned by this class. Updates always replace a tile, so snapshots can share its pixels.
    public MapTiles copy(){var copy=new MapTiles();copy.tiles.putAll(tiles);return copy;}
    public void save(Path path)throws IOException{
        Files.createDirectories(path.getParent());var temporary=path.resolveSibling(path.getFileName()+".tmp");
        try(var out=new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(temporary)))){
            out.writeInt(0x50534D31);out.writeInt(tiles.size());
            for(var entry:tiles.entrySet()){out.writeLong(entry.getKey());for(int color:entry.getValue())out.writeInt(color);}
        }
        try{Files.move(temporary,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException e){Files.move(temporary,path,StandardCopyOption.REPLACE_EXISTING);}
    }
    public static MapTiles load(Path path)throws IOException{
        var cache=new MapTiles();if(!Files.exists(path))return cache;
        try(var in=new DataInputStream(new GZIPInputStream(Files.newInputStream(path)))){
            if(in.readInt()!=0x50534D31)throw new IOException("Unknown map cache version");
            int size=in.readInt();if(size<0||size>LIMIT)throw new IOException("Map cache size out of bounds");
            for(int n=0;n<size;n++){long key=in.readLong();var colors=new int[256];for(int i=0;i<256;i++)colors[i]=in.readInt();cache.tiles.put(key,colors);}
        }
        return cache;
    }
}
