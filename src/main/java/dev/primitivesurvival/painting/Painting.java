package dev.primitivesurvival.painting;

import com.google.gson.*;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.*;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;

/** Server validates brush, reach, line of sight, block tag, colour supply and each consumed pixel. */
public final class Painting {
    public static final TagKey<Block> SURFACES=TagKey.create(Registries.BLOCK,PaintBoxes.id("paintable"));
    public static final AttachmentType<PaintedChunk> DATA=AttachmentRegistry.create(PaintBoxes.id("painted_faces"),b->b.persistent(PaintedChunk.CODEC));
    public static Item BRUSH;
    private record Session(String dimension,BlockPos pos,Direction face,String block,int opened){}
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    private static final Map<UUID,Integer> QUERIES=new HashMap<>();
    private static final Map<UUID,Integer> BUDGET=new HashMap<>();
    public record Request(String json) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(PaintBoxes.id("paint_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of((b,p)->b.writeUtf(p.json,16384),b->new Request(b.readUtf(16384)));
        @Override public Type<Request> type(){return TYPE;}
    }
    public record Sync(String json) implements CustomPacketPayload {
        public static final Type<Sync> TYPE=new Type<>(PaintBoxes.id("paint_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,p)->b.writeUtf(p.json,32767),b->new Sync(b.readUtf(32767)));
        @Override public Type<Sync> type(){return TYPE;}
    }
    public static void send(ServerPlayer p,JsonObject json){ServerPlayNetworking.send(p,new Sync(json.toString()));}
    private static JsonObject face(BlockPos pos,Direction dir,PaintedChunk.Face face){var j=new JsonObject();j.addProperty("pos",pos.asLong());j.addProperty("face",dir.ordinal());j.addProperty("block",face.block());var a=new JsonArray();face.pixels().forEach(a::add);j.add("pixels",a);return j;}
    private static String block(ServerLevel world,BlockPos pos){return BuiltInRegistries.BLOCK.getKey(world.getBlockState(pos).getBlock()).toString();}
    public static PaintedChunk.Face face(ServerLevel world,BlockPos pos,Direction dir){var chunk=world.getChunkAt(pos);var saved=chunk.getAttachedOrElse(DATA,PaintedChunk.EMPTY).faces().get(PaintedChunk.key(pos,dir));return saved!=null&&saved.block().equals(block(world,pos))?saved:new PaintedChunk.Face(block(world,pos),PaintedChunk.blank());}
    private static boolean brush(ServerPlayer p){return p.getMainHandItem().is(BRUSH)||p.getOffhandItem().is(BRUSH);}
    private static boolean allowed(ServerPlayer p,BlockPos pos){return p.isAlive()&&!p.isSpectator()&&p.mayBuild()&&brush(p)&&p.level().hasChunkAt(pos)&&p.isWithinBlockInteractionRange(pos,0)&&p.level().getBlockState(pos).is(SURFACES)&&p.level().mayInteract(p,pos);}
    public static boolean dryFace(net.minecraft.world.level.Level world,BlockPos pos,Direction face){
        if(world.getFluidState(pos.relative(face)).is(net.minecraft.tags.FluidTags.WATER))return false;
        var water=world.getFluidState(pos);if(!water.is(net.minecraft.tags.FluidTags.WATER))return true;
        var shape=world.getBlockState(pos).getShape(world,pos);
        return face==Direction.UP&&!shape.isEmpty()&&water.getHeight(world,pos)<shape.bounds().maxY;
    }
    public static void palette(ServerPlayer p){var values=new TreeMap<Integer,Integer>();for(var box:PaintBoxes.carried(p))for(var paint:PaintBoxes.contents(box)){var colour=Paints.colour(paint);if(colour!=null)values.merge(colour.rgb(),colour.remaining(),Integer::sum);}var j=new JsonObject();var a=new JsonArray();values.forEach((rgb,left)->{var entry=new JsonObject();entry.addProperty("rgb",rgb);entry.addProperty("remaining",left);a.add(entry);});j.add("palette",a);send(p,j);}
    public static void open(ServerPlayer p,BlockPos pos,Direction dir){if(!allowed(p,pos)||!dryFace(p.level(),pos,dir))return;
        SESSIONS.put(p.getUUID(),new Session(p.level().dimension().identifier().toString(),pos.immutable(),dir,block(p.level(),pos),p.tickCount));var j=face(pos,dir,face(p.level(),pos,dir));j.addProperty("open",true);send(p,j);palette(p);
    }
    public static void stroke(ServerPlayer p,JsonObject j){
        var session=SESSIONS.get(p.getUUID());if(session==null||!session.dimension.equals(p.level().dimension().identifier().toString())||!allowed(p,session.pos)||!dryFace(p.level(),session.pos,session.face)||!session.block.equals(block(p.level(),session.pos)))return;
        var eye=p.getEyePosition();var center=Vec3.atCenterOf(session.pos).add(Vec3.atLowerCornerOf(session.face.getUnitVec3i()).scale(.501));
        var hit=p.level().clip(new net.minecraft.world.level.ClipContext(eye,center,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p));if(hit.getType()==HitResult.Type.BLOCK&&!hit.getBlockPos().equals(session.pos))return;
        int used=BUDGET.getOrDefault(p.getUUID(),0);var incoming=j.getAsJsonArray("stroke");if(incoming.size()>256||used+incoming.size()>512)return;BUDGET.put(p.getUUID(),used+incoming.size());
        int rgb=j.get("colour").getAsInt();if(rgb< -1||rgb>0xffffff)return;
        var before=face(p.level(),session.pos,session.face);var pixels=new ArrayList<>(before.pixels());var unique=new LinkedHashSet<Integer>();for(var v:incoming){int n=v.getAsInt();if(n<0||n>=256)return;unique.add(n);}
        int required=(int)unique.stream().filter(n->pixels.get(n)!=rgb).count();int available=rgb<0?required:PaintBoxes.spend(p,rgb,required);
        var changes=new JsonArray();for(int n:unique){if(pixels.get(n)==rgb)continue;if(available--<=0)break;pixels.set(n,rgb);changes.add(n);}
        if(changes.isEmpty()){send(p,face(session.pos,session.face,before));palette(p);return;}
        var next=new PaintedChunk.Face(session.block,pixels);var chunk=p.level().getChunkAt(session.pos);var faces=new HashMap<>(chunk.getAttachedOrElse(DATA,PaintedChunk.EMPTY).faces());String key=PaintedChunk.key(session.pos,session.face);if(next.empty())faces.remove(key);else faces.put(key,next);
        if(faces.isEmpty())chunk.removeAttached(DATA);else chunk.setAttached(DATA,new PaintedChunk(faces));chunk.markUnsaved();
        var update=new JsonObject();update.addProperty("pos",session.pos.asLong());update.addProperty("face",session.face.ordinal());update.addProperty("block",session.block);update.addProperty("colour",rgb);update.add("delta",changes);
        for(var viewer:PlayerLookup.tracking(p.level(),ChunkPos.containing(session.pos)))send(viewer,update);if(!PlayerLookup.tracking(p.level(),ChunkPos.containing(session.pos)).contains(p))send(p,update);
        if(unique.stream().anyMatch(n->pixels.get(n)!=rgb))send(p,face(session.pos,session.face,next));
        palette(p);p.inventoryMenu.broadcastChanges();
    }
    public static void remove(net.minecraft.world.level.chunk.LevelChunk chunk,BlockPos pos){
        if(!(chunk.getLevel() instanceof ServerLevel world))return;var data=chunk.getAttached(DATA);if(data==null)return;
        var faces=new HashMap<>(data.faces());boolean changed=false;for(var dir:Direction.values())changed|=faces.remove(PaintedChunk.key(pos,dir))!=null;if(!changed)return;
        if(faces.isEmpty())chunk.removeAttached(DATA);else chunk.setAttached(DATA,new PaintedChunk(faces));chunk.markUnsaved();
        var j=new JsonObject();j.addProperty("pos",pos.asLong());j.addProperty("face",0);j.addProperty("clear",true);for(var p:PlayerLookup.tracking(world,chunk.getPos()))send(p,j);
    }
    public static void initialize(){
        var id=PaintBoxes.id("paintbrush");BRUSH=Registry.register(BuiltInRegistries.ITEM,id,new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1)){
            @Override public InteractionResult useOn(UseOnContext context){if(!context.getLevel().getBlockState(context.getClickedPos()).is(SURFACES))return InteractionResult.PASS;if(context.getPlayer() instanceof ServerPlayer p)open(p,context.getClickedPos(),context.getClickedFace());return InteractionResult.SUCCESS;}
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player,world,hand,hit)->{if(!player.getItemInHand(hand).is(BRUSH)||!world.getBlockState(hit.getBlockPos()).is(SURFACES))return InteractionResult.PASS;if(player instanceof ServerPlayer p)open(p,hit.getBlockPos(),hit.getDirection());return InteractionResult.SUCCESS;});
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE,Request.CODEC);PayloadTypeRegistry.clientboundPlay().register(Sync.TYPE,Sync.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(payload,context)->{try{var j=JsonParser.parseString(payload.json).getAsJsonObject();var p=context.player();if(j.has("close")){SESSIONS.remove(p.getUUID());return;}if(j.has("stroke")){stroke(p,j);return;}
            if(j.has("chunk")){int queries=QUERIES.merge(p.getUUID(),1,Integer::sum);if(queries>8)return;var pos=ChunkPos.unpack(j.get("chunk").getAsLong());if(Math.abs(pos.x()-p.chunkPosition().x())>p.level().getServer().getPlayerList().getViewDistance()+1||Math.abs(pos.z()-p.chunkPosition().z())>p.level().getServer().getPlayerList().getViewDistance()+1)return;var chunk=p.level().getChunkSource().getChunkNow(pos.x(),pos.z());if(chunk==null)return;
                for(var entry:chunk.getAttachedOrElse(DATA,PaintedChunk.EMPTY).faces().entrySet()){var parts=entry.getKey().split("/");var bp=BlockPos.of(Long.parseLong(parts[0]));if(!entry.getValue().block().equals(block(p.level(),bp)))continue;send(p,face(bp,Direction.values()[Integer.parseInt(parts[1])],entry.getValue()));}
            }}catch(RuntimeException ignored){/* Malformed requests never mutate an inventory. */}});
        ServerTickEvents.END_SERVER_TICK.register(server->{BUDGET.clear();QUERIES.clear();});ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{SESSIONS.remove(handler.player.getUUID());BUDGET.remove(handler.player.getUUID());QUERIES.remove(handler.player.getUUID());});
    }
    private Painting(){}
}
