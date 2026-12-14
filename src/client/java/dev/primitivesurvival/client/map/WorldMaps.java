package dev.primitivesurvival.client.map;

import com.mojang.blaze3d.platform.*;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.map.*;
import dev.primitivesurvival.world.earth.EarthProjection;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/** Offline Earth overview plus persistent explored surface tiles in every world. */
public final class WorldMaps {
    public static KeyMapping OPEN;
    private static final Identifier MINI=Identifier.parse("primitive_survival:map_mini"), FULL=Identifier.parse("primitive_survival:map_full");
    private static DynamicTexture mini,full;
    private static NativeImage atlas;
    private static MapTiles tiles=new MapTiles();
    private static Path path;
    private static CompletableFuture<Void> writing=CompletableFuture.completedFuture(null);
    private static final Map<Path,MapTiles> pendingWrites=new ConcurrentHashMap<>();
    private static WorldMapSync.Info currentMap;
    private static EarthProjection projection;
    private static Object level;
    private static int ticks,scan;
    private static boolean dirty,miniReady;
    private static double lastX=Double.NaN,lastZ,lastSpanX,lastSpanZ;
    private static int lastRevision=-1;
    public static void initialize(){
        OPEN=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.primitive_survival.map",InputConstants.KEY_M,
            KeyMapping.Category.register(Identifier.parse("primitive_survival:maps"))));
        ClientPlayNetworking.registerGlobalReceiver(WorldMapSync.Info.TYPE,(info,ctx)->configure(info));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{save();miniReady=false;MapMarkers.close();currentMap=null;path=null;projection=null;level=null;tiles=new MapTiles();closeAtlas();});
        ClientTickEvents.END_CLIENT_TICK.register(WorldMaps::tick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,MINI,(g,delta)->hud(g));
    }
    private static void configure(WorldMapSync.Info info){
        // A same-dimension respawn sends the same map identity. Keep unsaved explored tiles in memory.
        if(info.equals(currentMap))return;
        save();tiles=new MapTiles();closeAtlas();scan=0;level=null;dirty=false;miniReady=false;
        lastX=Double.NaN;lastRevision=-1;
        projection=info.width()==8192&&info.height()==4096?EarthProjection.EARTH:
            info.width()==32768&&info.height()==16384?EarthProjection.LEGACY:
            info.width()==2048&&info.height()==1024?EarthProjection.TEST:null;
        var client=Minecraft.getInstance();
        // Preserve the original overworld cache. Use exact identifiers for every other dimension.
        path=client.gameDirectory.toPath().resolve("primitive-maps").resolve(UUID.fromString(info.world()).toString())
            .resolve(MapTiles.fileName(info.dimension()));
        currentMap=info;
        MapMarkers.load(path.getParent(),info.dimension());
        var pending=pendingWrites.get(path);
        if(pending!=null)tiles=pending.copy();
        else try {
            var legacy=path.resolveSibling(Integer.toHexString(info.dimension().hashCode())+".map.gz");
            if (!Files.exists(path) && Files.exists(legacy) && info.dimension().equals("minecraft:the_end")) {
                tiles=MapTiles.load(legacy);
                dirty=true;
            } else tiles=MapTiles.load(path);
        } catch(java.io.IOException e){PrimitiveSurvival.LOGGER.warn("Map cache could not load: {}",e.getMessage());}
        if(projection!=null)try(var in=WorldMaps.class.getResourceAsStream("/assets/primitive_survival/textures/gui/"+(projection.equals(EarthProjection.EARTH)?"earth_small":projection.equals(EarthProjection.LEGACY)?"earth":"earth_test")+"_map.png")){
            if(in!=null)atlas=NativeImage.read(in);
        }catch(java.io.IOException e){PrimitiveSurvival.LOGGER.warn("Earth atlas could not load",e);}
    }
    private static void closeAtlas(){if(atlas!=null){atlas.close();atlas=null;}}
    public static EarthProjection projection(){return projection;}
    public static int exploredChunks(){return tiles.size();}
    private static boolean isNether(){return currentMap!=null && currentMap.dimension().equals("minecraft:the_nether");}
    public static boolean ready(){
        var world=Minecraft.getInstance().level;
        return path!=null && world!=null && world.dimension().identifier().toString().equals(currentMap.dimension());
    }
    public static net.minecraft.network.chat.Component title(){
        var text=net.minecraft.network.chat.Component.translatable("primitive.map.title");
        if(currentMap!=null && !currentMap.dimension().equals("minecraft:overworld"))
            text.append(" · ").append(net.minecraft.network.chat.Component.translatableWithFallback(
                "primitive.map."+currentMap.dimension().replace(':','.'),currentMap.dimension()));
        return text;
    }
    // Look for a floor with headroom near the player, not the inaccessible Nether roof.
    private static void cavern(LevelChunk chunk,int cx,int cz,int feet,int[] colors) {
        var pos=new BlockPos.MutableBlockPos();
        int top=Math.min(124,feet+5),bottom=Math.max(chunk.getMinY()+1,feet-48);
        for(int z=0;z<16;z++) for(int x=0;x<16;x++) {
            int open=0, pixel=0xFF39262B;
            for(int y=top;y>=bottom;y--) {
                pos.set(cx*16+x,y,cz*16+z);
                var state=chunk.getBlockState(pos);
                if(state.isAir() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)){open++;continue;}
                if(state.is(Blocks.NETHER_PORTAL)) {pixel=0xFFBF65FF;break;}
                if(open>=2) {
                    int color=state.getMapColor(chunk,pos).col;
                    if(state.is(Blocks.LAVA)) color=0xFFFF7416;
                    else if(state.is(Blocks.NETHER_BRICKS)) color=0xFFB75D68;
                    else if(state.is(Blocks.POLISHED_BLACKSTONE_BRICKS)||state.is(Blocks.POLISHED_BLACKSTONE)
                        ||state.is(Blocks.BLACKSTONE)) color=0xFF837D96;
                    else if(state.is(Blocks.NETHERRACK)) color=0xFF94463D;
                    else if(color==0) color=0xFF633E3F;
                    pixel=shade(color,Math.clamp(1+(y+1-feet)*.024,.58,1.16));
                    break;
                }
                // Solid rock at eye level is a wall, not a cave hidden beneath it.
                if(y<=feet+1 && open==0) break;
                open=0;
            }
            colors[z*16+x]=pixel;
        }
    }
    private static int shade(int color,double shade){
        return 0xFF000000|((int)Math.min(255,((color>>16)&255)*shade)<<16)|((int)Math.min(255,((color>>8)&255)*shade)<<8)|(int)Math.min(255,(color&255)*shade);
    }
    public static void save(){
        if(path==null||!dirty)return;var snapshot=tiles.copy();var destination=path;dirty=false;
        pendingWrites.put(destination,snapshot);
        writing=writing.handle((ignored,failure)->null).thenRunAsync(()->{
            try{
                snapshot.save(destination);
                pendingWrites.remove(destination,snapshot);
            }catch(java.io.IOException e){PrimitiveSurvival.LOGGER.warn("Map cache could not save",e);}
        });
    }
    private static void tick(Minecraft client){
        if(client.level==null||client.player==null)return;
        if(!ready())return;
        while(OPEN.consumeClick())if(client.gui.screen()==null)client.gui.setScreen(new WorldMapScreen());
        if(level!=client.level){level=client.level;scan=0;miniReady=false;}
        ticks++;
        // Four already-loaded chunks every two ticks; no server requests and bounded work.
        if(!miniReady || ticks%2==0){
            for(int i=0;i<4;i++){
                int n=scan++%OFFSETS.size(),cx=(client.player.blockPosition().getX()>>4)+OFFSETS.get(n)[0],cz=(client.player.blockPosition().getZ()>>4)+OFFSETS.get(n)[1];
                var chunk=client.level.getChunkSource().getChunk(cx,cz,ChunkStatus.FULL,false);if(chunk==null)continue;
                var colors=new int[256];var pos=new BlockPos.MutableBlockPos();
                if(isNether()) cavern(chunk,cx,cz,client.player.getBlockY(),colors);
                else for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                    int y=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x,z),north=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x,Math.max(0,z-1));
                    if(y<chunk.getMinY()){colors[z*16+x]=0xFF171426;continue;}
                    pos.set(cx*16+x,y,cz*16+z);var state=chunk.getBlockState(pos);
                    int color=state.getMapColor(client.level,pos).col;
                    if(color==0)color=0x6B705A;
                    if(state.is(net.minecraft.tags.BlockTags.LEAVES)||state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK))color=0x588342;
                    double shade=Math.clamp(1+(north-y)*.05,.65,1.25);
                    colors[z*16+x]=shade(color,shade);
                }
                int storageX=projection==null?cx:(int)projection.foldX(cx*16)>>4;
                tiles.put(storageX,cz,colors);dirty=true;
            }
        }
        if(!miniReady || ticks%10==0){updateMini(client);miniReady=true;}
        if(ticks%600==0)save();
    }
    public static int color(double x,double z,boolean overview){
        if(projection!=null){
            if(z< -projection.height()/2.0||z>=projection.height()/2.0)return MapTiles.UNKNOWN;
            x=projection.foldX(x);
        }
        if(!overview||projection==null){int found=tiles.sample((int)Math.floor(x),(int)Math.floor(z));if(found!=MapTiles.UNKNOWN)return found;}
        if(atlas==null||projection==null)return MapTiles.UNKNOWN;
        int px=Math.floorMod((int)Math.floor((x/projection.width()+.5)*atlas.getWidth()),atlas.getWidth());
        int pz=Math.clamp((int)Math.floor((z/projection.height()+.5)*atlas.getHeight()),0,atlas.getHeight()-1);
        return atlas.getPixel(px,pz);
    }
    private static DynamicTexture texture(Identifier id,int width,int height){
        var texture=new DynamicTexture(id.toString(),width,height,true);Minecraft.getInstance().getTextureManager().register(id,texture);return texture;
    }
    private static void updateMini(Minecraft client){
        if(mini==null)mini=texture(MINI,128,128);
        raster(mini,client.player.getX(),client.player.getZ(),128,128,false);
    }
    private static void raster(DynamicTexture texture,double x,double z,double spanX,double spanZ,boolean overview){
        var pixels=texture.getPixels();int w=pixels.getWidth(),h=pixels.getHeight();
        for(int py=0;py<h;py++)for(int px=0;px<w;px++)pixels.setPixel(px,py,color(x+(px+.5-w*.5)*spanX/w,z+(py+.5-h*.5)*spanZ/h,overview));
        texture.upload();
    }
    public static void drawFull(GuiGraphicsExtractor g,int x,int y,int w,int h,double centerX,double centerZ,double scale){
        if(full==null)full=texture(FULL,512,256);
        if(centerX!=lastX||centerZ!=lastZ||w*scale!=lastSpanX||h*scale!=lastSpanZ||lastRevision!=ticks/10){
            raster(full,centerX,centerZ,w*scale,h*scale,scale>=16);
            lastX=centerX;lastZ=centerZ;lastSpanX=w*scale;lastSpanZ=h*scale;lastRevision=ticks/10;
        }
        g.blit(RenderPipelines.GUI_TEXTURED,FULL,x,y,0,0,w,h,512,256,512,256);
        MapMarkers.draw(g,x,y,w,h,centerX,centerZ,scale,16);
        marker(g,x,y,w,h,centerX,centerZ,scale);
    }
    private static void hud(GuiGraphicsExtractor g){
        var c=Minecraft.getInstance();if(c.player==null||c.level==null||mini==null||!miniReady||!ready()||c.gui.screen() instanceof WorldMapScreen)return;
        int size=Math.min(96,g.guiHeight()/3),x=g.guiWidth()-size-8,y=8;
        g.fill(x-2,y-2,x+size+2,y+size+16,0xDD25211B);
        g.blit(RenderPipelines.GUI_TEXTURED,MINI,x,y,0,0,size,size,128,128,128,128);
        MapMarkers.draw(g,x,y,size,size,c.player.getX(),c.player.getZ(),128.0/size,12);
        marker(g,x,y,size,size,c.player.getX(),c.player.getZ(),128.0/size);
        g.text(c.font,"N",x+size/2-3,y+2,0xFFFFFFFF,true);
        g.text(c.font,location(c.player.getX(),c.player.getZ()),x,y+size+4,0xFFFFFFFF,true);
    }
    private static void marker(GuiGraphicsExtractor g,int x,int y,int w,int h,double centerX,double centerZ,double scale){
        var p=Minecraft.getInstance().player;if(p==null)return;
        double dx=projection==null?p.getX()-centerX:projection.shortestDeltaX(centerX,p.getX());
        int px=x+w/2+(int)(dx/scale),pz=y+h/2+(int)((p.getZ()-centerZ)/scale);
        if(px<x+3||pz<y+3||px>=x+w-3||pz>=y+h-3)return;
        g.fill(px-3,pz-3,px+4,pz+4,0xFF161616);g.fill(px-1,pz-1,px+2,pz+2,0xFFFFE06A);
        double yaw=Math.toRadians(p.getYRot());for(int d=2;d<=6;d++){int ax=px-(int)Math.round(Math.sin(yaw)*d),az=pz+(int)Math.round(Math.cos(yaw)*d);if(ax>=x&&az>=y&&ax<x+w&&az<y+h)g.fill(ax,az,ax+1,az+1,0xFFFFE06A);}
    }
    public static String location(double x,double z){
        if(projection==null)return "X "+(int)x+"  Z "+(int)z;
        var geo=projection.toGeographic(x,Math.clamp(z,-projection.height()/2.0,projection.height()/2.0));return String.format(Locale.ROOT,"%.1f°  %.1f°",geo.latitude(),geo.longitude());
    }
    private WorldMaps(){}
    private static final java.util.List<int[]> OFFSETS=offsets();
    private static java.util.List<int[]> offsets(){
        var list=new ArrayList<int[]>();for(int z=-4;z<=4;z++)for(int x=-4;x<=4;x++)list.add(new int[]{x,z});
        list.sort(Comparator.comparingInt(p->p[0]*p[0]+p[1]*p[1]));return List.copyOf(list);
    }
}
