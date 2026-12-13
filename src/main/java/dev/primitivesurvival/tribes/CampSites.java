package dev.primitivesurvival.tribes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.BlockPos;

/** Coordinates and tombstones only. Actual property remains in native world containers/entities. */
public record CampSites(int version,int radius,int buildings,Map<String,List<BlockPos>> places,Map<String,Boolean> livestock,Raid raid){
    public record Raid(long after,long protectedUntil,long started,String target,List<String> members){
        public static final Raid EMPTY=new Raid(0,0,0,"",List.of());
        public static final Codec<Raid> CODEC=RecordCodecBuilder.create(i->i.group(Codec.LONG.fieldOf("after").forGetter(Raid::after),Codec.LONG.fieldOf("protected").forGetter(Raid::protectedUntil),Codec.LONG.fieldOf("started").forGetter(Raid::started),Codec.STRING.fieldOf("target").forGetter(Raid::target),Codec.STRING.listOf().fieldOf("members").forGetter(Raid::members)).apply(i,Raid::new));
    }
    public static final CampSites EMPTY=new CampSites(0,32,0,Map.of(),Map.of(),Raid.EMPTY);
    public static final Codec<CampSites> CODEC=RecordCodecBuilder.create(i->i.group(Codec.INT.fieldOf("version").forGetter(CampSites::version),Codec.INT.fieldOf("radius").forGetter(CampSites::radius),Codec.INT.fieldOf("buildings").forGetter(CampSites::buildings),Codec.unboundedMap(Codec.STRING,BlockPos.CODEC.listOf()).fieldOf("places").forGetter(CampSites::places),Codec.unboundedMap(Codec.STRING,Codec.BOOL).optionalFieldOf("livestock",Map.of()).forGetter(CampSites::livestock),Raid.CODEC.optionalFieldOf("raid",Raid.EMPTY).forGetter(CampSites::raid)).apply(i,CampSites::new));
    public CampSites {var copy=new LinkedHashMap<String,List<BlockPos>>();places.forEach((k,v)->copy.put(k,List.copyOf(v)));places=Map.copyOf(copy);livestock=Map.copyOf(livestock);}
    public BlockPos first(String kind,BlockPos fallback){var list=places.get(kind);return list==null||list.isEmpty()?fallback:list.getFirst();}
    public CampSites withRaid(Raid next){return new CampSites(version,radius,buildings,places,livestock,next);}
    public CampSites withAnimal(UUID id,boolean alive){var copy=new HashMap<>(livestock);copy.put(id.toString(),alive);return new CampSites(version,radius,buildings,places,copy,raid);}
}
