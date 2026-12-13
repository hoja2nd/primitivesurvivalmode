package dev.primitivesurvival.tribes;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** Native starts/pieces handle the whole settlement across chunk borders before trees. */
public final class CampStructure extends Structure {
    public static final MapCodec<CampStructure> CODEC=simpleCodec(CampStructure::new);
    public static StructureType<CampStructure> TYPE;
    public static StructurePieceType PIECE;
    public CampStructure(StructureSettings settings){super(settings);}
    public static void initialize(){
        TYPE=Registry.register(BuiltInRegistries.STRUCTURE_TYPE,Identifier.parse("primitive_survival:settlement"),()->CODEC);
        PIECE=Registry.register(BuiltInRegistries.STRUCTURE_PIECE,Identifier.parse("primitive_survival:settlement"),CampPiece::new);
    }
    public static String culture(String biome,long seed){
        if(Math.floorMod(seed,5)==0)return "neanderthal";
        if(biome.contains("taiga")||biome.equals("grove")||biome.equals("snowy_plains"))return "pale";
        if(biome.contains("peak")||biome.contains("slope")||biome.contains("hill")||biome.contains("windswept")||biome.contains("grove"))return "arid";
        if(biome.contains("river")||biome.contains("swamp")||biome.contains("beach"))return "river";
        if(biome.contains("plains")||biome.contains("savanna")||biome.contains("meadow"))return "steppe";
        return "woodland";
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        int x=c.chunkPos().getMiddleBlockX(),z=c.chunkPos().getMiddleBlockZ();long seed=BetaCampFeature.cellSeed(c.seed(),c.chunkPos().x(),c.chunkPos().z());
        int y=height(c,x,z);String biome=c.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x),QuartPos.fromBlock(y),QuartPos.fromBlock(z)).unwrapKey().orElseThrow().identifier().getPath();
        String culture=culture(biome,seed);Optional<CampPlan> chosen=Optional.empty();
        for(int[] offset:new int[][]{{0,0},{8,0},{-8,0},{0,8},{0,-8}}){var candidate=site(c,x+offset[0],z+offset[1],culture,seed);if(candidate.isPresent()){if(chosen.isEmpty())chosen=candidate;if(!culture.equals("neanderthal")||candidate.get().rockBacking){chosen=candidate;break;}}}
        return chosen.map(plan->new GenerationStub(plan.home,b->b.addPiece(new CampPiece(plan))));
    }
    private static Optional<CampPlan> site(GenerationContext c,int x,int z,String culture,long seed){
        var home=new BlockPos(x,height(c,x,z),z);var draft=new CampPlan(home,culture,seed,false);var heights=new HashMap<String,Integer>();int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;
        // A natural yard can slope. Only individual houses need a small, dry foundation.
        for(int dx=-draft.radius-1;dx<=draft.radius+1;dx+=4)for(int dz=-draft.radius-1;dz<=draft.radius+1;dz+=4){int h=height(c,x+dx,z+dz);min=Math.min(min,h);max=Math.max(max,h);if(max-min>12)return Optional.empty();}
        var used=new HashSet<String>();for(var at:draft.blocks().keySet())used.add(CampPlan.column(at.getX(),at.getZ()));for(var group:draft.sites().places().values())for(var at:group)used.add(CampPlan.column(at.getX(),at.getZ()));
        if(!draft.barbarian){for(int dx=10;dx<=18;dx++)for(int dz=-5;dz<=5;dz++){var at=draft.flatAt(dx,0,dz);used.add(CampPlan.column(at.getX(),at.getZ()));}for(int dz=6;dz<=8;dz++){var at=draft.flatAt(14,0,dz);used.add(CampPlan.column(at.getX(),at.getZ()));}}
        for(String key:used){var split=key.split(",");int bx=Integer.parseInt(split[0]),bz=Integer.parseInt(split[1]);int h=height(c,bx,bz);if(!dry(c,bx,h,bz))return Optional.empty();heights.put(key,h);min=Math.min(min,h);max=Math.max(max,h);}
        if(max-min>12||max+9>c.heightAccessor().getMaxY())return Optional.empty();
        if(!draft.barbarian){int top=Integer.MIN_VALUE;for(int dx=10;dx<=18;dx++)for(int dz=-5;dz<=5;dz++){var at=draft.flatAt(dx,0,dz);top=Math.max(top,heights.get(CampPlan.column(at.getX(),at.getZ())));}for(int dz:new int[]{5,2,8}){var at=draft.flatAt(14,0,dz);if(top-heights.get(CampPlan.column(at.getX(),at.getZ()))>(dz==5?3:4))return Optional.empty();}}
        for(var building:draft.buildings){int half=draft.barbarian?2:building.use().equals("archive")?5:building.use().equals("laboratory")?4:3;int low=Integer.MAX_VALUE,high=Integer.MIN_VALUE;
            for(int dx=-half;dx<=half+(draft.barbarian?0:1);dx++)for(int dz=-half;dz<=half;dz++){var at=draft.buildingAt(building,dx,0,dz);int h=heights.getOrDefault(CampPlan.column(at.getX(),at.getZ()),height(c,at.getX(),at.getZ()));low=Math.min(low,h);high=Math.max(high,h);}
            if(high-low>5)return Optional.empty();
            var doorway=draft.buildingAt(building,0,0,half+1);int entranceHeight=height(c,doorway.getX(),doorway.getZ());var center=draft.buildingAt(building,0,0,0);int floor=Math.max(entranceHeight-1,Math.min(entranceHeight+1,height(c,center.getX(),center.getZ())));if(high-floor>2||floor-low>3)return Optional.empty();
            for(int dx=-half;dx<=half+(draft.barbarian?0:1);dx++)for(int dz=-half;dz<=half;dz++){var at=draft.buildingAt(building,dx,0,dz);heights.put(CampPlan.column(at.getX(),at.getZ()),floor);}
            // A single entrance step follows the local doorway level, never a camp-wide pad.
            var entrance=draft.buildingAt(building,0,0,half+1);int eh=height(c,entrance.getX(),entrance.getZ());if(Math.abs(floor-eh)>1)return Optional.empty();
        }
        for(int i=0;i<draft.jobs.size();i++){var at=draft.spawn(i);int h=height(c,at.getX(),at.getZ());if(!dry(c,at.getX(),h,at.getZ()))return Optional.empty();heights.put(CampPlan.column(at.getX(),at.getZ()),h);}
        for(int i=0;i<draft.animals;i++){var at=draft.animal(i);int h=height(c,at.getX(),at.getZ());if(!dry(c,at.getX(),h,at.getZ()))return Optional.empty();heights.put(CampPlan.column(at.getX(),at.getZ()),h);}
        boolean backing=false;if(draft.barbarian)for(var d:Direction.Plane.HORIZONTAL)if(height(c,x+d.getStepX()*(draft.radius+5),z+d.getStepZ()*(draft.radius+5))>=home.getY()+4)backing=true;
        String biome=c.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x),QuartPos.fromBlock(home.getY()),QuartPos.fromBlock(z)).unwrapKey().orElseThrow().identifier().getPath();
        return Optional.of(new CampPlan(home,culture,seed,backing,heights,true,dev.primitivesurvival.world.LogTroughs.regionalWood(biome,culture),true,true,true,true));
    }
    private static int height(GenerationContext c,int x,int z){return c.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());}
    private static boolean dry(GenerationContext c,int x,int y,int z){
        if(y<=c.heightAccessor().getMinY()+5)return false;
        var column=c.chunkGenerator().getBaseColumn(x,z,c.heightAccessor(),c.randomState());var below=column.getBlock(y-1);var above=column.getBlock(y);
        return below.getFluidState().isEmpty()&&above.getFluidState().isEmpty()&&!below.isAir();
    }
    @Override public StructureType<?> type(){return TYPE;}
}
