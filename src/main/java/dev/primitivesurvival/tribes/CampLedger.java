package dev.primitivesurvival.tribes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.*;

/** Persistent world ledger; accessed only from the main server thread, never a worldgen worker. */
public final class CampLedger extends SavedData {
    public record Camp(String dimension,BlockPos home,String culture,boolean destroyed,Map<String,Boolean> members,List<String> hostiles,Map<String,Integer> sales,CampSites sites,Map<String,Integer> warnings){
        public Camp(String dimension,BlockPos home,String culture,boolean destroyed,Map<String,Boolean> members,List<String> hostiles,Map<String,Integer> sales,CampSites sites){this(dimension,home,culture,destroyed,members,hostiles,sales,sites,Map.of());}
        public static final Codec<Camp> CODEC=RecordCodecBuilder.create(i->i.group(
            Codec.STRING.fieldOf("dimension").forGetter(Camp::dimension),BlockPos.CODEC.fieldOf("home").forGetter(Camp::home),Codec.STRING.fieldOf("culture").forGetter(Camp::culture),Codec.BOOL.optionalFieldOf("destroyed",false).forGetter(Camp::destroyed),
            Codec.unboundedMap(Codec.STRING,Codec.BOOL).fieldOf("members").forGetter(Camp::members),Codec.STRING.listOf().fieldOf("hostiles").forGetter(Camp::hostiles),Codec.unboundedMap(Codec.STRING,Codec.INT).fieldOf("sales").forGetter(Camp::sales),CampSites.CODEC.optionalFieldOf("sites",CampSites.EMPTY).forGetter(Camp::sites),Codec.unboundedMap(Codec.STRING,Codec.INT).optionalFieldOf("warnings",Map.of()).forGetter(Camp::warnings)).apply(i,Camp::new));
    }
    public static final Codec<CampLedger> CODEC=Codec.unboundedMap(Codec.STRING,Camp.CODEC).xmap(CampLedger::new,v->v.camps);
    public static final SavedDataType<CampLedger> TYPE=new SavedDataType<>(Identifier.parse("primitive_survival:tribal_camps"),CampLedger::new,CODEC,null);
    private final Map<String,Camp> camps;
    private final Map<String,Map<Long,Set<String>>> territoryCells=new HashMap<>();
    public CampLedger(){this(Map.of());}
    private CampLedger(Map<String,Camp> camps){this.camps=new LinkedHashMap<>(camps);this.camps.forEach(this::indexTerritory);}
    private void indexTerritory(String id,Camp camp){
        if(camp.destroyed||camp.sites.version()==0)return;int r=camp.sites.radius()+4;var cells=territoryCells.computeIfAbsent(camp.dimension,k->new HashMap<>());
        for(int x=Math.floorDiv(camp.home.getX()-r,128);x<=Math.floorDiv(camp.home.getX()+r,128);x++)for(int z=Math.floorDiv(camp.home.getZ()-r,128);z<=Math.floorDiv(camp.home.getZ()+r,128);z++)cells.computeIfAbsent(net.minecraft.world.level.ChunkPos.pack(x,z),k->new LinkedHashSet<>()).add(id);
    }
    /** Local spatial lookup over persisted camps, with no entity scan or chunk requests. */
    public List<Camp> territoriesNear(ServerLevel world,net.minecraft.world.phys.Vec3 at,double padding){
        var cells=territoryCells.get(world.dimension().identifier().toString());if(cells==null)return List.of();var ids=new LinkedHashSet<String>();
        for(int x=Math.floorDiv((int)Math.floor(at.x-padding),128);x<=Math.floorDiv((int)Math.floor(at.x+padding),128);x++)for(int z=Math.floorDiv((int)Math.floor(at.z-padding),128);z<=Math.floorDiv((int)Math.floor(at.z+padding),128);z++)ids.addAll(cells.getOrDefault(net.minecraft.world.level.ChunkPos.pack(x,z),Set.of()));
        return ids.stream().map(camps::get).filter(c->c!=null&&!c.destroyed&&c.sites.version()>0).toList();
    }
    public static CampLedger get(ServerLevel world){return world.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);}
    /** Camp IDs are global. Coordinates are valid only in the dimension that owns them. */
    public boolean inDimension(UUID id,ServerLevel level){
        var camp=get(id);
        return camp!=null && camp.dimension().equals(level.dimension().identifier().toString());
    }
    public Camp get(UUID id){return camps.get(id.toString());}
    Camp livingMemberCamp(ServerLevel level, UUID member) {
        var dimension = level.dimension().identifier().toString();
        var key = member.toString();
        return camps.values().stream().filter(camp -> camp.dimension().equals(dimension)
            && Boolean.TRUE.equals(camp.members().get(key))).findFirst().orElse(null);
    }
    public void ensure(UUID id,ServerLevel world,BlockPos home,String culture){
        if(camps.containsKey(id.toString()))return;
        camps.put(id.toString(),new Camp(world.dimension().identifier().toString(),home.immutable(),culture,false,Map.of(),List.of(),Map.of(),CampSites.EMPTY));setDirty();
    }
    public boolean register(TribeNpc npc){
        // A travelling hire carries home coordinates but no authoritative home dimension.
        if(npc.hired() && get(npc.campId())==null)return false;
        ensure(npc.campId(),(ServerLevel)npc.level(),npc.getHomePosition(),npc.culture());var c=get(npc.campId());String key=npc.getUUID().toString();
        if(Boolean.FALSE.equals(c.members.get(key)))return false;
        if(!c.members.containsKey(key)){var m=new HashMap<>(c.members);m.put(key,true);put(npc.campId(),c,c.destroyed,m,c.hostiles,c.sales);}return true;
    }
    private void put(UUID id,Camp c,boolean destroyed,Map<String,Boolean> members,List<String> hostiles,Map<String,Integer> sales){camps.put(id.toString(),new Camp(c.dimension,c.home,c.culture,destroyed,Map.copyOf(members),List.copyOf(hostiles),Map.copyOf(sales),c.sites,c.warnings));setDirty();}
    public void sites(UUID id,CampSites sites){var c=get(id);if(c==null)return;var next=new Camp(c.dimension,c.home,c.culture,c.destroyed,c.members,c.hostiles,c.sales,sites,c.warnings);camps.put(id.toString(),next);if(c.sites.version()==0||c.sites.radius()!=sites.radius())indexTerritory(id.toString(),next);setDirty();}
    public void generated(UUID id,ServerLevel world,BlockPos home,String culture,CampSites sites){ensure(id,world,home,culture);if(inDimension(id,world)&&sites.version()>0&&get(id).sites.version()==0)sites(id,sites);}
    public void animal(UUID id,UUID animal,boolean alive){var c=get(id);if(c!=null)sites(id,c.sites.withAnimal(animal,alive));}
    public UUID propertyOwner(ServerLevel world,BlockPos at){
        var cells=territoryCells.get(world.dimension().identifier().toString());if(cells==null)return null;
        for(var id:cells.getOrDefault(net.minecraft.world.level.ChunkPos.pack(Math.floorDiv(at.getX(),128),Math.floorDiv(at.getZ(),128)),Set.of())){var c=camps.get(id);if(c!=null&&!c.destroyed&&!c.culture.equals("neanderthal")&&(c.sites.places().getOrDefault("property",List.of()).contains(at)||c.sites.places().getOrDefault("stock",List.of()).contains(at)))return UUID.fromString(id);}return null;
    }
    public int warning(UUID id,UUID player){var c=get(id);return c==null?0:c.warnings.getOrDefault(player.toString(),0);}
    public UUID fixtureOwner(ServerLevel world,BlockPos at,net.minecraft.world.level.block.state.BlockState state){
        if(state.getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock)return null;
        var stored=propertyOwner(world,at);if(stored!=null)return stored;
        var cells=territoryCells.get(world.dimension().identifier().toString());if(cells==null)return null;
        for(var id:cells.getOrDefault(net.minecraft.world.level.ChunkPos.pack(Math.floorDiv(at.getX(),128),Math.floorDiv(at.getZ(),128)),Set.of())){
            var camp=camps.get(id);if(camp==null||camp.destroyed||camp.culture.equals("neanderthal"))continue;
            if(camp.sites.places().getOrDefault("fixtures",List.of()).contains(at)||CampProperty.legacyFixture(camp,at,state))return UUID.fromString(id);
        }return null;
    }
    public void warning(UUID id,UUID player,int stage){var c=get(id);if(c==null)return;var next=new HashMap<>(c.warnings);next.put(player.toString(),stage);camps.put(id.toString(),new Camp(c.dimension,c.home,c.culture,c.destroyed,c.members,c.hostiles,c.sales,c.sites,Map.copyOf(next)));setDirty();}
    public boolean hostile(UUID id,UUID player){var c=get(id);return c!=null&&c.hostiles.contains(player.toString());}
    public void anger(UUID id,UUID player){var c=get(id);if(c==null||hostile(id,player))return;var h=new ArrayList<>(c.hostiles);h.add(player.toString());put(id,c,c.destroyed,c.members,h,c.sales);}
    public void died(UUID id,UUID member){var c=get(id);if(c==null)return;var m=new HashMap<>(c.members);m.put(member.toString(),false);put(id,c,c.destroyed,m,c.hostiles,c.sales);}
    public void destroy(UUID id){var c=get(id);if(c!=null&&!c.destroyed)put(id,c,true,c.members,c.hostiles,c.sales);}
    public void sold(UUID id,String offer){var c=get(id);if(c==null)return;var s=new HashMap<>(c.sales);s.merge(offer,1,(a,b)->Math.min(Integer.MAX_VALUE-1,a)+b);put(id,c,c.destroyed,c.members,c.hostiles,s);}
}
