package dev.primitivesurvival.client;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.*;
import dev.primitivesurvival.painting.*;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.*;

/** Sparse cache contains loaded painted faces only. Network deltas rebuild only the changed mesh. */
public final class PaintingClient {
    public record Key(BlockPos pos,Direction face){}
    public static final Map<Key,PaintedChunk.Face> FACES=new java.util.concurrent.ConcurrentHashMap<>();
    private record Quad(float[] xyz,int rgb){}
    private record Mesh(Key key,PaintedChunk.Face source,List<Quad> quads){}
    private record Draw(Mesh mesh,int light){}
    private static final net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey<List<Draw>> FRAME=net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey.create();
    private static final Map<Key,Mesh> MESHES=new java.util.concurrent.ConcurrentHashMap<>();
    private static final Queue<Long> REQUESTS=new ArrayDeque<>();
    private static String dimension="";
    public static final Map<Integer,Integer> PALETTE=new LinkedHashMap<>();
    public static void request(JsonObject json){ClientPlayNetworking.send(new Painting.Request(json.toString()));}
    public static void set(Key key,PaintedChunk.Face face){if(face.empty()){FACES.remove(key);MESHES.remove(key);}else{FACES.put(key,face);MESHES.remove(key);}}
    public static void receive(String json){var j=JsonParser.parseString(json).getAsJsonObject();var mc=Minecraft.getInstance();
        if(j.has("palette")){PALETTE.clear();for(var e:j.getAsJsonArray("palette")){var p=e.getAsJsonObject();PALETTE.put(p.get("rgb").getAsInt(),p.get("remaining").getAsInt());}return;}
        var key=new Key(BlockPos.of(j.get("pos").getAsLong()),Direction.values()[j.get("face").getAsInt()]);
        if(j.has("clear")){for(var dir:Direction.values())set(new Key(key.pos,dir),new PaintedChunk.Face("",PaintedChunk.blank()));return;}
        List<Integer> pixels;
        if(j.has("pixels"))pixels=j.getAsJsonArray("pixels").asList().stream().map(JsonElement::getAsInt).toList();
        else{pixels=new ArrayList<>(FACES.getOrDefault(key,new PaintedChunk.Face(j.get("block").getAsString(),PaintedChunk.blank())).pixels());for(var v:j.getAsJsonArray("delta"))pixels.set(v.getAsInt(),j.get("colour").getAsInt());}
        var face=new PaintedChunk.Face(j.get("block").getAsString(),pixels);set(key,face);
        if(j.has("open"))mc.gui.setScreen(new PaintingScreen(key,face));else if(mc.gui.screen() instanceof PaintingScreen screen)screen.update(key,face);
    }
    public static void initialize(){
        ClientPlayNetworking.registerGlobalReceiver(Painting.Sync.TYPE,(p,c)->receive(p.json()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->clear());
        ClientChunkEvents.CHUNK_LOAD.register((level,chunk)->REQUESTS.add(chunk.getPos().pack()));
        ClientChunkEvents.CHUNK_UNLOAD.register((level,chunk)->{var cp=chunk.getPos();FACES.keySet().removeIf(k->ChunkPos.containing(k.pos).equals(cp));MESHES.keySet().removeIf(k->ChunkPos.containing(k.pos).equals(cp));});
        ClientTickEvents.END_CLIENT_TICK.register(mc->{if(mc.level==null)return;String now=mc.level.dimension().identifier().toString();if(!dimension.equals(now)){FACES.clear();MESHES.clear();PALETTE.clear();dimension=now;}for(int i=0;i<2&&!REQUESTS.isEmpty();i++){var j=new JsonObject();j.addProperty("chunk",REQUESTS.remove());request(j);}});
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents.END_EXTRACTION.register(context->{
            var level=context.level();var camera=context.levelState().cameraRenderState.pos;var draws=new ArrayList<Draw>();
            for(var entry:FACES.entrySet()){var key=entry.getKey();if(camera.distanceToSqr(Vec3.atCenterOf(key.pos))>64*64||!level.hasChunkAt(key.pos)||!context.levelState().cameraRenderState.cullFrustum.isVisible(new AABB(key.pos)))continue;
                var state=level.getBlockState(key.pos);if(!BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().equals(entry.getValue().block()))continue;
                if(Vec3.atLowerCornerOf(key.face.getUnitVec3i()).dot(camera.subtract(Vec3.atCenterOf(key.pos)))<0)continue;
                var face=entry.getValue();var mesh=MESHES.compute(key,(k,old)->old!=null&&old.source==face?old:mesh(k,face,state.getShape(level,k.pos)));draws.add(new Draw(mesh,net.minecraft.util.LightCoordsUtil.getLightCoords(level,key.pos.relative(key.face))));
            }context.levelState().setData(FRAME,List.copyOf(draws));
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(context->{
            var camera=context.levelState().cameraRenderState.pos;for(var draw:context.levelState().getDataOrDefault(FRAME,List.of())){var mesh=draw.mesh;var key=mesh.key;var dir=key.face;
                var pose=context.poseStack();pose.pushPose();pose.translate(key.pos.getX()-camera.x,key.pos.getY()-camera.y,key.pos.getZ()-camera.z);
                context.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.entityCutout(PaintBoxes.id("textures/misc/paint_pixel.png")),(matrix,buffer)->{
                    for(var q:mesh.quads)for(int n=0;n<4;n++)buffer.addVertex(matrix,q.xyz[n*3],q.xyz[n*3+1],q.xyz[n*3+2]).setColor(0xff000000|q.rgb).setUv(0,0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(draw.light).setNormal(dir.getStepX(),dir.getStepY(),dir.getStepZ());
                });pose.popPose();
            }
        });
    }

    private static Mesh mesh(Key key,PaintedChunk.Face face,net.minecraft.world.phys.shapes.VoxelShape shape){
        var result=new ArrayList<Quad>();if(shape.isEmpty())return new Mesh(key,face,List.of());
        var bounds=shape.bounds();
        for(int y=0;y<16;y++)for(int x=0;x<16;){int rgb=face.pixels().get(y*16+x);if(rgb<0){x++;continue;}int end=x+1;while(end<16&&face.pixels().get(y*16+end)==rgb)end++;
            // Non-cube surfaces use their actual bounds; large pottery keeps its inset sides.
            float[] xyz=new float[12];double[][] uv={{x/16.0,y/16.0},{end/16.0,y/16.0},{end/16.0,(y+1)/16.0},{x/16.0,(y+1)/16.0}};
            for(int n=0;n<4;n++){var p=point(key.face,uv[n][0],uv[n][1],bounds);xyz[n*3]=(float)p.x;xyz[n*3+1]=(float)p.y;xyz[n*3+2]=(float)p.z;}result.add(new Quad(xyz,rgb));x=end;
        }return new Mesh(key,face,List.copyOf(result));
    }
    private static Vec3 point(Direction d,double u,double v,AABB b){double e=.001;return switch(d){case NORTH->new Vec3(b.maxX-u*b.getXsize(),b.maxY-v*b.getYsize(),b.minZ-e);case SOUTH->new Vec3(b.minX+u*b.getXsize(),b.maxY-v*b.getYsize(),b.maxZ+e);case WEST->new Vec3(b.minX-e,b.maxY-v*b.getYsize(),b.minZ+u*b.getZsize());case EAST->new Vec3(b.maxX+e,b.maxY-v*b.getYsize(),b.maxZ-u*b.getZsize());case UP->new Vec3(b.minX+u*b.getXsize(),b.maxY+e,b.minZ+v*b.getZsize());case DOWN->new Vec3(b.minX+u*b.getXsize(),b.minY-e,b.maxZ-v*b.getZsize());};}
    public static void clear(){FACES.clear();MESHES.clear();REQUESTS.clear();PALETTE.clear();dimension="";}
    private PaintingClient(){}
}
