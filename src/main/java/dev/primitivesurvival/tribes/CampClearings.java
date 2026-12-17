package dev.primitivesurvival.tribes;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Structure starts exist before decoration: reject whole trees/rocks, without clipping their meshes. */
public final class CampClearings {
    private static final List<String> ROOMS=List.of("home","warehouse","workshop","barn","archive","laboratory");
    private record Area(BlockPos center,int radius){
        boolean intersects(BlockPos p,int padding){return Math.abs((long)p.getX()-center.getX())<=radius+padding&&Math.abs((long)p.getZ()-center.getZ())<=radius+padding&&Math.abs((long)p.getY()-center.getY())<=16;}
    }
    private static final Map<WorldGenRegion,List<Area>> REGIONS=Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<WorldGenRegion,List<CampPlan>> PLANS=Collections.synchronizedMap(new WeakHashMap<>());
    private static void collect(ChunkAccess chunk,Set<CampPlan> found){
        // DH's generation dependency cache can report a coordinate without a chunk object.
        if(chunk==null)return;
        for(var start:chunk.getAllStarts().values())for(var piece:start.getPieces())if(piece instanceof CampPiece camp)found.add(camp.plan());
    }
    private static List<CampPlan> plans(WorldGenRegion region){
        return PLANS.computeIfAbsent(region,r->{
            var found=new LinkedHashSet<CampPlan>();var center=r.getCenter();
            // Read only the dependency cache. EMPTY cannot ask for a later generation status.
            for(int x=center.x()-4;x<=center.x()+4;x++)for(int z=center.z()-4;z<=center.z()+4;z++)if(r.hasChunk(x,z))collect(r.getChunk(x,z,ChunkStatus.EMPTY,false),found);
            return List.copyOf(found);
        });
    }
    private static List<Area> areas(WorldGenRegion region){return REGIONS.computeIfAbsent(region,r->plans(r).stream().map(p->new Area(p.home,p.radius)).toList());}
    public static boolean indoors(WorldGenLevel world,BlockPos at){
        if(world instanceof WorldGenRegion region)return plans(region).stream().anyMatch(plan->plan.indoors(at));
        if(!(world instanceof ServerLevel server))return false;
        var chunk=server.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4);
        if(chunk==null)return false;
        for(var entry:chunk.getAllReferences().entrySet()){
            if(!(entry.getKey() instanceof CampStructure))continue;
            var references=entry.getValue().iterator();
            while(references.hasNext()){
                var center=ChunkPos.unpack(references.nextLong());
                var origin=server.getChunkSource().getChunkNow(center.x(),center.z());
                if(origin==null)continue;
                var start=origin.getStartForStructure(entry.getKey());
                if(start!=null)for(var piece:start.getPieces())if(piece instanceof CampPiece camp&&camp.plan().indoors(at))return true;
            }
        }
        // Older camps placed directly have no native structure start, but record their room centers.
        for(var camp:CampLedger.get(server).territoriesNear(server,net.minecraft.world.phys.Vec3.atCenterOf(at),0)){
            for(String room:ROOMS){
                int inner=camp.culture().equals("neanderthal")?1:room.equals("archive")?4:room.equals("laboratory")?3:2;
                for(var center:camp.sites().places().getOrDefault(room,List.of())){
                    int height=at.getY()-center.getY();
                    if(height>=0&&height<3&&Math.abs(at.getX()-center.getX())<=inner&&Math.abs(at.getZ()-center.getZ())<=inner)return true;
                }
            }
        }
        return false;
    }
    /** Only placed blueprint obsidian is protected; natural beds, caves and ore hosts are unchanged. */
    public static Set<BlockPos> protectedStone(WorldGenLevel world,net.minecraft.world.level.ChunkPos chunk){
        if(dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(world))return Set.of();
        var found=new LinkedHashSet<CampPlan>();var result=new HashSet<BlockPos>();
        if(world instanceof WorldGenRegion region)found.addAll(plans(region));
        else if(world instanceof ServerLevel w){
            for(int x=chunk.x()-4;x<=chunk.x()+4;x++)for(int z=chunk.z()-4;z<=chunk.z()+4;z++)collect(w.getChunkSource().getChunkNow(x,z),found);
            for(var camp:CampLedger.get(w).territoriesNear(w,new net.minecraft.world.phys.Vec3(chunk.getMiddleBlockX(),0,chunk.getMiddleBlockZ()),32))if(camp.culture().equals("pale"))for(var anchor:camp.sites().places().getOrDefault("laboratory_portal",List.of()))for(var p:CampPortalFrames.frame(camp.sites(),anchor))if(p.getX()>>4==chunk.x()&&p.getZ()>>4==chunk.z())result.add(p);
        }
        for(var plan:found)if(plan.culture.equals("pale"))for(var entry:plan.blocks().entrySet()){var p=entry.getKey();if(p.getX()>>4==chunk.x()&&p.getZ()>>4==chunk.z()&&entry.getValue().is(dev.primitivesurvival.world.Geology.ROCKS.get("obsidian")))result.add(p);}
        return Set.copyOf(result);
    }
    public static boolean blocked(WorldGenLevel world,BlockPos origin,int padding){
        if(world instanceof WorldGenRegion region)return areas(region).stream().anyMatch(a->a.intersects(origin,padding));
        if(!(world instanceof ServerLevel w))return false;
        // Sapling growth and already saved villages use the ledger's small spatial index.
        for(var camp:CampLedger.get(w).territoriesNear(w,net.minecraft.world.phys.Vec3.atCenterOf(origin),padding)){
            var fire=camp.sites().places().getOrDefault("fire",List.of());var center=fire.isEmpty()?camp.home():new BlockPos(2*fire.getFirst().getX()-camp.home().getX(),camp.home().getY(),2*fire.getFirst().getZ()-camp.home().getZ());
            if(new Area(center,camp.sites().radius()).intersects(origin,padding))return true;
        }
        // Fresh structure pieces can precede the first resident tick/ledger registration.
        var found=new LinkedHashSet<CampPlan>();int cx=origin.getX()>>4,cz=origin.getZ()>>4;
        for(int x=cx-4;x<=cx+4;x++)for(int z=cz-4;z<=cz+4;z++){var chunk=w.getChunkSource().getChunkNow(x,z);if(chunk!=null)collect(chunk,found);}
        return found.stream().anyMatch(p->new Area(p.home,p.radius).intersects(origin,padding));
    }
    /** New pieces only, before installing their architecture; old saved/player-built villages are untouched. */
    public static void prepare(WorldGenLevel w,CampPlan p,BoundingBox chunk){
        int low=Math.max(w.getMinY(),p.home.getY()-12),high=Math.min(w.getMaxY()-1,p.home.getY()+64);
        for(int x=Math.max(chunk.minX(),p.home.getX()-p.radius);x<=Math.min(chunk.maxX(),p.home.getX()+p.radius);x++)for(int z=Math.max(chunk.minZ(),p.home.getZ()-p.radius);z<=Math.min(chunk.maxZ(),p.home.getZ()+p.radius);z++)for(int y=low;y<=high;y++){
            var at=new BlockPos(x,y,z);var state=w.getBlockState(at);
            if(state.is(BlockTags.LOGS)||state.is(BlockTags.LEAVES)||state.is(net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE)||state.is(dev.primitivesurvival.world.Yews.BRANCHES)||state.is(net.minecraft.world.level.block.Blocks.VINE)&&p.indoors(at))w.setBlock(at,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);
        }
    }
    private CampClearings(){}
}
