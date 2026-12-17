package dev.primitivesurvival.tribes;

import dev.primitivesurvival.equipment.FiberBed;
import dev.primitivesurvival.metallurgy.Facilities;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.item.DyeColor;

/** Deterministic, registry-backed blueprints. All rooms have a two-block-high reachable entrance. */
public final class CampPlan {
    private static final int HORIZONTAL_ROOF_AND_GOAT_VERSION=11;
    public record Building(int x,int z,String use){}
    public final BlockPos home;
    public final String culture;
    public final long seed;
    public final int radius,turns;
    public final boolean barbarian,rockBacking,centered,inward,roadFacing,richStorage,organizedStorage;
    private Building activeBuilding;
    public final List<Building> buildings;
    public final List<String> jobs;
    public final int animals;
    final int architectureVersion;
    final boolean hasGoat;
    public final Map<String,Integer> terrain;
    public final Block troughWood;
    private final Set<BlockPos> foundations=new LinkedHashSet<>();
    private final Set<BlockPos> indoor=new HashSet<>();
    private final Set<String> entranceColumns=new HashSet<>(),floorColumns=new HashSet<>();
    private final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
    private final Map<String,List<BlockPos>> sites=new LinkedHashMap<>();
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking){
        this(home,culture,seed,rockBacking,Map.of());
    }
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain){
        this(home,culture,seed,rockBacking,terrain,true,dev.primitivesurvival.world.LogTroughs.regionalWood("",culture),true,true,true,true);
    }
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,boolean centered){
        this(home,culture,seed,rockBacking,terrain,centered,dev.primitivesurvival.world.LogTroughs.regionalWood("",culture),false);
    }
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,boolean centered,Block troughWood){
        this(home,culture,seed,rockBacking,terrain,centered,troughWood,true);
    }
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,boolean centered,Block troughWood,boolean inward){
        this(home,culture,seed,rockBacking,terrain,centered,troughWood,inward,inward);
    }
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,boolean centered,Block troughWood,boolean inward,boolean roadFacing){
        this(home,culture,seed,rockBacking,terrain,centered,troughWood,inward,roadFacing,false);
    }
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,boolean centered,Block troughWood,boolean inward,boolean roadFacing,boolean richStorage){
        this(home,culture,seed,rockBacking,terrain,centered,troughWood,inward,roadFacing,richStorage,false);
    }
    public CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,boolean centered,Block troughWood,boolean inward,boolean roadFacing,boolean richStorage,boolean organizedStorage){
        this(home,culture,seed,rockBacking,terrain,troughWood,organizedStorage
            ? (culture.equals("river")||culture.equals("pale")?HORIZONTAL_ROOF_AND_GOAT_VERSION:10)
            : richStorage?9:roadFacing?8:inward?7:centered?6:5);
    }
    private final boolean historical;
    public CampPlan forWorld(net.minecraft.world.level.LevelAccessor level){
        if(!culture.equals("pale") || !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level))return this;
        return new CampPlan(home,culture,seed,rockBacking,terrain,troughWood,architectureVersion,true);
    }
    CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,Block troughWood,int architectureVersion){
        this(home,culture,seed,rockBacking,terrain,troughWood,architectureVersion,false);
    }
    private CampPlan(BlockPos home,String culture,long seed,boolean rockBacking,Map<String,Integer> terrain,Block troughWood,int architectureVersion,boolean historical){
        this.historical=historical;
        this.architectureVersion=architectureVersion;
        this.organizedStorage=architectureVersion>=10;
        this.richStorage=architectureVersion>=9;
        this.inward=architectureVersion>=7;this.roadFacing=architectureVersion>=8;
        this.troughWood=troughWood;
        this.centered=architectureVersion>=6;this.terrain=Map.copyOf(terrain);
        hasGoat=culture.equals("pale")&&architectureVersion>=HORIZONTAL_ROOF_AND_GOAT_VERSION;
        this.home=home.immutable();this.culture=culture;this.seed=seed;this.rockBacking=rockBacking;barbarian=culture.equals("neanderthal");
        var r=new Random(seed);turns=r.nextInt(4);radius=barbarian?13+r.nextInt(6):22+r.nextInt(3);
        var bs=new ArrayList<Building>();var roles=new ArrayList<String>();
        if(barbarian){
            bs.add(new Building(-8,-5,"home"));bs.add(new Building(8,-5,"home"));if(r.nextBoolean())bs.add(new Building(0,8,"home"));if(r.nextBoolean())bs.add(new Building(0,-10,"warehouse"));
            roles.add("leader");for(int i=0,n=2+r.nextInt(3);i<n;i++)roles.add("warrior");for(int i=0,n=1+r.nextInt(3);i<n;i++)roles.add("hunter");animals=0;
        }else{
            bs.add(new Building(-14,-13,"home"));bs.add(new Building(0,-14,"home"));bs.add(new Building(14,-13,"home"));bs.add(new Building(-13,12,culture.equals("pale")?"archive":"warehouse"));bs.add(new Building(13,12,culture.equals("pale")?"laboratory":"workshop"));
            if(r.nextBoolean())bs.add(new Building(0,14,"home"));if(r.nextBoolean())bs.add(new Building(-14,0,"barn"));
            roles.add("chief");for(int i=0,n=2+r.nextInt(2);i<n;i++)roles.add("guard");for(int i=0,n=1+r.nextInt(2);i<n;i++)roles.add("hunter");for(int i=0,n=3+r.nextInt(3);i<n;i++)roles.add(i==0?"craftsman":"resident");roles.add("merchant");animals=1+r.nextInt(4)+(hasGoat?1:0);
        }
        buildings=List.copyOf(bs);jobs=List.copyOf(roles);build(r);
    }
    public static String column(int x,int z){return x+","+z;}
    public BlockPos flatAt(int x,int y,int z){return switch(turns){case 1->home.offset(-z,y,x);case 2->home.offset(-x,y,-z);case 3->home.offset(z,y,-x);default->home.offset(x,y,z);};}
    public int buildingTurns(Building b){if(!inward)return 0;if(roadFacing)return b.z()<0?0:b.z()>0?2:b.x()<0?3:1;return Math.abs(b.x())>Math.abs(b.z())?(b.x()<0?3:1):(b.z()>0?2:0);}
    private BlockPos buildingFlatAt(Building b,int x,int y,int z){int dx=x-b.x(),dz=z-b.z();return switch(buildingTurns(b)){case 1->flatAt(b.x()-dz,y,b.z()+dx);case 2->flatAt(b.x()-dx,y,b.z()-dz);case 3->flatAt(b.x()+dz,y,b.z()-dx);default->flatAt(x,y,z);};}
    /** Relative coordinates in a building's own entrance-facing frame, including native terrain. */
    public BlockPos buildingAt(Building b,int x,int y,int z){var p=buildingFlatAt(b,b.x()+x,0,b.z()+z);return new BlockPos(p.getX(),terrain.getOrDefault(column(p.getX(),p.getZ()),home.getY())+y,p.getZ());}
    public BlockPos at(int x,int y,int z){var flat=activeBuilding==null?flatAt(x,0,z):buildingFlatAt(activeBuilding,x,0,z);return new BlockPos(flat.getX(),terrain.getOrDefault(column(flat.getX(),flat.getZ()),home.getY())+y,flat.getZ());}
    public Set<BlockPos> foundations(){return Set.copyOf(foundations);}
    public boolean indoors(BlockPos pos){return indoor.contains(pos);}
    private Rotation rotation(){return switch((turns+(activeBuilding==null?0:buildingTurns(activeBuilding)))%4){case 1->Rotation.CLOCKWISE_90;case 2->Rotation.CLOCKWISE_180;case 3->Rotation.COUNTERCLOCKWISE_90;default->Rotation.NONE;};}
    private void put(int x,int y,int z,BlockState state){
        if(culture.equals("pale")){Block replacement=state.is(Blocks.OAK_LOG)?Blocks.SPRUCE_LOG:state.is(Blocks.OAK_PLANKS)?Blocks.SPRUCE_PLANKS:state.is(Blocks.OAK_SLAB)?Blocks.SPRUCE_SLAB:state.is(Blocks.OAK_DOOR)?Blocks.SPRUCE_DOOR:state.is(Blocks.OAK_FENCE)?Blocks.SPRUCE_FENCE:state.is(Blocks.OAK_FENCE_GATE)?Blocks.SPRUCE_FENCE_GATE:null;if(replacement!=null)state=replacement.withPropertiesOf(state);}
        var pos=at(x,y,z);blocks.put(pos,state.rotate(rotation()));if(y==-1&&!state.isAir()&&!state.is(Blocks.DIRT_PATH)&&!(state.getBlock() instanceof dev.primitivesurvival.world.LogTroughs.Trough)){foundations.add(pos);floorColumns.add(column(pos.getX(),pos.getZ()));}}
    private void put(int x,int y,int z,Block block){put(x,y,z,block.defaultBlockState());}
    private void putAtHeight(int x,int y,int z,BlockState state){put(x,y-at(x,0,z).getY(),z,state);}
    private void site(String kind,int x,int y,int z){sites.computeIfAbsent(kind,k->new ArrayList<>()).add(at(x,y,z));}
    public CampSites sites(){return new CampSites(barbarian?(organizedStorage?4:richStorage?3:terrain.isEmpty()?1:2):organizedStorage?10:richStorage?9:roadFacing?8:inward?7:centered?6:5,radius,buildings.size(),sites,Map.of(),CampSites.Raid.EMPTY);}
    public Map<BlockPos,BlockState> blocks(){return Collections.unmodifiableMap(blocks);}
    public BlockPos spawn(int i){return at(-4+(i%4)*2,0,-6+(i/4)*2);}
    public BlockPos animal(int i){
        // Keep the original spawn slots and place the goat beyond the trough's trench.
        return hasGoat&&i==animals-1?at(13,0,2):at(13+i%2*2,0,-2+i/2*2);
    }
    public BlockPos marker(){return at(0,0,4);}
    private void penFence(int x,int z){
        put(x,0,z,Blocks.OAK_FENCE);
        var base=at(x,0,z);
        if(blocks.getOrDefault(base.below(),Blocks.AIR.defaultBlockState()).is(Blocks.DIRT_PATH))return;
        // A single low column needs one extra rail beside a one-block ground step.
        // Use only sampled terrain, never the camp's fallback height outside it.
        for(var direction:Direction.Plane.HORIZONTAL){
            var neighbour=base.relative(direction);
            var ground=terrain.get(column(neighbour.getX(),neighbour.getZ()));
            if(ground!=null&&ground==base.getY()+1&&!blocks.getOrDefault(new BlockPos(neighbour.getX(),ground-1,neighbour.getZ()),Blocks.AIR.defaultBlockState()).is(Blocks.DIRT_PATH)){put(x,1,z,Blocks.OAK_FENCE);break;}
        }
    }
    private void build(Random r){
        for(var b:buildings){activeBuilding=b;shelter(b);activeBuilding=null;}
        // A connected cross-shaped yard stays clear of all structures and pen fences.
        for(int i=-radius;i<=radius;i++)for(int width=-1;width<=1;width++){road(width,i);road(i,width);}
        put(0,0,0,Blocks.CAMPFIRE);site("fire",0,0,2);int flag=culture.equals("river")?3:culture.equals("arid")?1:TribeData.CULTURES.indexOf(culture);put(0,0,4,CampStandard.BLOCK.defaultBlockState().setValue(CampStandard.CULTURE,flag));
        site("trade",4,0,4);site("butchery",-5,0,4);put(-6,0,4,Blocks.OAK_SLAB);put(-6,0,5,Blocks.OAK_LOG);put(-5,0,6,barbarian||organizedStorage?Blocks.DECORATED_POT:Blocks.BARREL);stock("meat",-5,0,6);
        for(int x:new int[]{-radius+4,radius-4})for(int z:new int[]{-4,4})site("patrol",x,0,z);
        if(roadFacing)for(int x:new int[]{-7,7})for(int z:new int[]{-2,2})site("night_patrol",x,0,z);
        put(-4,0,4,Blocks.DECORATED_POT);if(organizedStorage)stock("herbs",-4,0,4);put(4,0,3,barbarian?Blocks.DECORATED_POT:Blocks.BARREL);stock("stone",4,0,3);
        if(organizedStorage&&barbarian){put(-4,0,6,Blocks.DECORATED_POT);stock("materials",-4,0,6);}
        for(int i=0;i<3;i++){put(-5+i,0,-3,Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));put(4+i,0,-3,Blocks.COBBLESTONE_SLAB);}
        if(barbarian){
            put(5,0,4,Blocks.COBBLESTONE_SLAB);site("workshop",5,0,5);
            for(int i=-radius;i<=radius;i++)if(Math.abs(i)>2){put(i,0,-radius,rockBacking?Blocks.COBBLESTONE:Blocks.OAK_LOG);if(i%3==0)put(i,1,-radius,Blocks.OAK_LOG);}
        }else{
            put(-3,0,0,Facilities.BLOCKS[Facilities.SMALL]);site("hearth",-3,0,1);
            if(!culture.equals("steppe")&&r.nextInt(3)==0)put(inward?7:11,0,inward?9:12,Facilities.BLOCKS[Facilities.LARGE]);
            Block fence=(culture.equals("woodland")||culture.equals("pale"))?Blocks.SPRUCE_FENCE:Blocks.OAK_FENCE;
            for(int i=-radius;i<=radius;i++)if(Math.abs(i)>2){put(i,0,-radius,fence);put(i,0,radius,fence);put(-radius,0,i,fence);put(radius,0,i,fence);}
            // Open central entrances prevent gates from becoming an impassable camp-wide choke point.
            for(int z=-5;z<=5;z++)for(int x=10;x<=18;x++)if((x==10||x==18||z==-5||z==5)&&!(x==14&&z==5))penFence(x,z);
            put(14,0,5,Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING,Direction.SOUTH));
            site("pen_gate",14,0,5);site("pen",14,0,0);put(16,0,-3,Blocks.HAY_BLOCK);waterTrough();
            site("pen_watch",14,0,7);sites.put("low_pen",List.of());
        }
        if(!sites.containsKey("warehouse"))site("warehouse",4,0,4);
        if(!sites.containsKey("workshop"))site("workshop",5,0,5);
        sites.put("property",blocks.entrySet().stream().filter(e->e.getValue().is(Blocks.BARREL)||e.getValue().is(Blocks.DECORATED_POT)||culture.equals("pale")&&(e.getValue().is(Blocks.CHEST)||e.getValue().getBlock() instanceof dev.primitivesurvival.records.RecordShelves.Shelf)).map(Map.Entry::getKey).toList());
        sites.put("fixtures",blocks.entrySet().stream().filter(e->!e.getValue().isAir()).map(Map.Entry::getKey).toList());
        sites.put("ground_fixtures",blocks.entrySet().stream().filter(e->e.getKey().getY()==terrain.getOrDefault(column(e.getKey().getX(),e.getKey().getZ()),home.getY())&&CampGrounding.fixture(e.getValue())&&!blocks.containsKey(e.getKey().below())).map(Map.Entry::getKey).toList());
        sites.put("workstations_removed",List.of());
        if(organizedStorage)sites.put("storage_access_repaired",List.of());
    }
    private void road(int x,int z){
        var pos=at(x,-1,z);
        if(organizedStorage&&(entranceColumns.contains(column(pos.getX(),pos.getZ()))||floorColumns.contains(column(pos.getX(),pos.getZ()))))return;
        if(!foundations.contains(pos))put(x,-1,z,Blocks.DIRT_PATH);
    }
    private void stock(String category,int x,int y,int z){
        var pos=at(x,y,z);if(!sites.getOrDefault("stock",List.of()).contains(pos))site("stock",x,y,z);
        if(organizedStorage){for(String key:List.of("meat","stone","herbs","materials")){var list=sites.get("stock_"+key);if(list!=null)list.remove(pos);}site("stock_"+category,x,y,z);}
    }
    private void storage(int x,int y,int z,Block block){
        var state=block.defaultBlockState();if(organizedStorage){if(block==Blocks.BARREL)state=state.setValue(BarrelBlock.FACING,Direction.SOUTH);else if(block==Blocks.CHEST)state=state.setValue(ChestBlock.FACING,Direction.SOUTH);}put(x,y,z,state);
    }
    private void archive(Building b,int half){
        // User F2 15:25:59: three-tier U-shaped shelving, empty middle and two entrance lamps.
        for(int x=-3;x<=4;x++)for(int y=0;y<3;y++)recordShelf(b.x+x,y,b.z-4,Direction.SOUTH,true);
        for(int z=-3;z<=4;z++)for(int y=0;y<3;y++){
            recordShelf(b.x-4,y,b.z+z,Direction.EAST,true);
            recordShelf(b.x+5,y,b.z+z,Direction.WEST,true);
        }
        for(int x:new int[]{-1,2})lampPost(b.x+x,b.z+4);
    }
    private void recordShelf(int x,int y,int z,Direction facing,boolean filled){
        var state=dev.primitivesurvival.records.RecordShelves.BLOCKS.get("spruce").defaultBlockState().setValue(ChiseledBookShelfBlock.FACING,facing);
        for(var occupied:ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES)state=state.setValue(occupied,filled);
        put(x,y,z,state);site("archive_shelf",x,y,z);if(filled)site("archive_tablet_shelf",x,y,z);
    }
    private void lampPost(int x,int z){put(x,0,z,Blocks.SPRUCE_FENCE.defaultBlockState().setValue(FenceBlock.SOUTH,true));put(x,1,z,dev.primitivesurvival.fire.Lanterns.STONE_BLOCK.defaultBlockState().setValue(dev.primitivesurvival.fire.Lanterns.LIT,true));site("lamp",x,1,z);}
    private void laboratory(Building b,int half){
        if(!historical){
            for(int x=-1;x<=2;x++)for(int y=0;y<=4;y++)if(x==-1||x==2||y==0||y==4)
                put(b.x+x,y,b.z-half+1,dev.primitivesurvival.world.Geology.ROCKS.get("obsidian"));
            site("laboratory_portal",b.x,0,b.z-half+1);
        }
        for(int z=-2;z<=3;z++)for(int y=0;y<4;y++)if(z==-2||z>=2||y>=2)recordShelf(b.x-3,y,b.z+z,Direction.EAST,true);
        put(b.x-2,0,b.z,dev.primitivesurvival.records.PaleRecords.TABLE);site("laboratory_research",b.x-2,0,b.z);
        var facing=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        put(b.x+4,0,b.z+1,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState().setValue(facing,Direction.WEST));put(b.x+4,1,b.z+1,dev.primitivesurvival.metallurgy.Distiller.BLOCK.defaultBlockState().setValue(facing,Direction.WEST));site("laboratory_distiller",b.x+4,1,b.z+1);
        put(b.x+4,0,b.z+3,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState().setValue(facing,Direction.WEST));put(b.x+4,1,b.z+3,dev.primitivesurvival.brewing.Brewing.STILL.defaultBlockState().setValue(dev.primitivesurvival.brewing.Brewing.MOUNTED,true).setValue(facing,Direction.WEST));site("laboratory_spirit_still",b.x+4,1,b.z+3);
        put(b.x+4,0,b.z-3,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,Direction.SOUTH));site("laboratory_goods",b.x+4,0,b.z-3);lampPost(b.x-1,b.z+3);
    }
    private void waterTrough(){
        var block=dev.primitivesurvival.world.LogTroughs.BY_LOG.getOrDefault(troughWood,dev.primitivesurvival.world.LogTroughs.BY_LOG.get(Blocks.OAK_LOG));
        int y=java.util.stream.IntStream.rangeClosed(12,14).map(x->at(x,0,-5).getY()).min().orElse(home.getY())-1;
        for(int x=12;x<=14;x++){
            int ground=at(x,-1,-3).getY();for(int fill=ground;fill<y;fill++)putAtHeight(x,fill,-3,Blocks.DIRT.defaultBlockState());
            putAtHeight(x,y,-3,block.defaultBlockState().setValue(dev.primitivesurvival.world.LogTroughs.AXIS,Direction.Axis.X).setValue(dev.primitivesurvival.world.LogTroughs.PART,x==12?dev.primitivesurvival.world.LogTroughs.Part.LEFT:x==14?dev.primitivesurvival.world.LogTroughs.Part.RIGHT:dev.primitivesurvival.world.LogTroughs.Part.MIDDLE).setValue(dev.primitivesurvival.world.LogTroughs.LEVEL,3).setValue(dev.primitivesurvival.world.LogTroughs.SPAN,3));
            for(int z=-3;z<=0;z++){int top=at(x,0,z).getY()+1;for(int clear=y+1;clear<=top;clear++)putAtHeight(x,clear,z,Blocks.AIR.defaultBlockState());if(z>-3&&at(x,-1,z).getY()>y)putAtHeight(x,y,z,Blocks.DIRT.defaultBlockState());}
            sites.computeIfAbsent("water_trough",k->new ArrayList<>()).add(new BlockPos(at(x,0,-3).getX(),y,at(x,0,-3).getZ()));
        }
    }
    private void shelter(Building b){
        boolean tent=barbarian||culture.equals("steppe");int half=barbarian?2:b.use.equals("archive")?5:b.use.equals("laboratory")?4:3;
        Block log=(culture.equals("woodland")||culture.equals("pale"))?Blocks.SPRUCE_LOG:Blocks.OAK_LOG;
        Block wall=switch(culture){case "arid","pale"->Blocks.COBBLESTONE;case "river"->Blocks.MUD_BRICKS;case "steppe","neanderthal"->Blocks.WOOL.pick(DyeColor.BROWN);default->Blocks.SPRUCE_PLANKS;};
        Block roof=switch(culture){case "arid"->Blocks.SPRUCE_STAIRS;case "river"->Blocks.HAY_BLOCK;case "steppe","neanderthal"->Blocks.WOOL.pick(DyeColor.BROWN);default->Blocks.SPRUCE_STAIRS;};
        var roofState=roof.defaultBlockState();
        boolean riverRoof=roof==Blocks.HAY_BLOCK&&architectureVersion>=HORIZONTAL_ROOF_AND_GOAT_VERSION;
        if(riverRoof){
            // Lay both tiers along the doorway-to-back axis before applying the building rotation.
            roofState=roofState.setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z);
        }
        Block accent=culture.equals("pale")?Blocks.STRIPPED_SPRUCE_LOG:Blocks.WOOL.pick(switch(culture){case "steppe"->DyeColor.RED;case "river"->DyeColor.YELLOW;case "arid"->DyeColor.LIGHT_BLUE;default->DyeColor.GREEN;});
        for(int x=-half;x<=half+(barbarian||!centered?0:1);x++)for(int z=-half;z<=half;z++){
            int across=barbarian||!centered?Math.abs(x):Math.min(Math.abs(x),Math.abs(x-1));
            if(tent&&across==half&&Math.abs(z)==half)continue;
            put(b.x+x,-1,b.z+z,barbarian?Blocks.GRAVEL:culture.equals("arid")?Blocks.STONE:Blocks.OAK_PLANKS);
            for(int y=0;y<4;y++)put(b.x+x,y,b.z+z,Blocks.AIR);
            boolean edge=across==half||Math.abs(z)==half;
            if(edge&&!(z==half&&(x==0||!barbarian&&x==1)))for(int y=0;y<(barbarian?2:3);y++){
                boolean corner=across==half&&Math.abs(z)==half;put(b.x+x,y,b.z+z,corner?log:wall);
            }
            int h=tent?Math.max(2,4-across):roof==Blocks.SPRUCE_STAIRS?3+half-across:3+(half-Math.max(across,Math.abs(z)))/2;
            if(!edge)for(int y=0;y<h;y++)indoor.add(at(b.x+x,y,b.z+z));
            if(riverRoof&&h>3)put(b.x+x,3,b.z+z,roofState);
            if(!tent&&(z==-half||z==half))for(int y=3;y<h;y++)put(b.x+x,y,b.z+z,wall);
            if(!tent&&roof==Blocks.SPRUCE_STAIRS)put(b.x+x,h,b.z+z,across==0?Blocks.SPRUCE_PLANKS.defaultBlockState():roofState.setValue(StairBlock.FACING,x<0?Direction.EAST:Direction.WEST));else put(b.x+x,h,b.z+z,roofState);
            if(tent&&z==-half&&Math.abs(x)<=1)put(b.x+x,h-1,b.z+z,log);
        }
        site(b.use,b.x,0,b.z);if(b.use.equals("home"))site("rest",b.x+1,0,b.z);
        if(!barbarian&&!tent){
            var door=Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);
            for(int x=0;x<=1;x++){
                var leaf=door.setValue(DoorBlock.HINGE,x==0?DoorHingeSide.RIGHT:DoorHingeSide.LEFT);
                put(b.x+x,0,b.z+half,leaf.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));put(b.x+x,1,b.z+half,leaf.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));put(b.x+x,2,b.z+half,wall);site("door",b.x+x,0,b.z+half);
            }
            put(b.x-1,2,b.z+half,accent);put(b.x+(centered?2:1),2,b.z+half,accent);
        }else {put(b.x-1,1,b.z+half,barbarian?Blocks.OAK_LOG:accent);if(!barbarian)for(int x=0;x<=1;x++)put(b.x+x,2,b.z+half,wall);}
        int stockX=b.x+half-1,stockZ=b.z-half+1;
        if(!b.use.equals("archive")){storage(stockX,0,stockZ,barbarian?Blocks.DECORATED_POT:Blocks.BARREL);stock(barbarian?"meat":"materials",stockX,0,stockZ);}
        if(b.use.equals("home")){
            var bed=FiberBed.BLOCK.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
            put(b.x-1,0,b.z,bed.setValue(BedBlock.PART,BedPart.FOOT));put(b.x-1,0,b.z-1,bed.setValue(BedBlock.PART,BedPart.HEAD));
            if(roadFacing)site("bed",b.x-1,0,b.z-1);
            put(b.x+1,0,b.z-half+1,Blocks.DECORATED_POT);
            if(richStorage&&(stockX!=b.x+1||stockZ!=b.z-half+1)||organizedStorage)stock("meat",b.x+1,0,b.z-half+1);
        }
        else if(b.use.equals("warehouse")){int z=b.z-(organizedStorage&&!barbarian?0:1);storage(b.x-1,0,z,barbarian?Blocks.DECORATED_POT:Blocks.CHEST);stock("stone",b.x-1,0,z);}
        else if(b.use.equals("archive"))archive(b,half);
        else if(b.use.equals("laboratory"))laboratory(b,half);
        else if(b.use.equals("barn"))put(b.x-1,0,b.z-1,Blocks.HAY_BLOCK);
        if(richStorage&&(b.use.equals("warehouse")||b.use.equals("workshop"))){
            if(barbarian){for(int x:new int[]{-1,1}){put(b.x+x,0,b.z,Blocks.DECORATED_POT);stock(x<0?"stone":"herbs",b.x+x,0,b.z);}}
            else for(int x:new int[]{-2,-1,0,1})for(int y=0;y<2;y++){storage(b.x+x,y,b.z-half+1,Blocks.BARREL);stock(x<0?"stone":"herbs",b.x+x,y,b.z-half+1);}
        }
        if(richStorage&&b.use.equals("barn")){
            for(int x:new int[]{-2,-1})for(int z=-2;z<=1;z++)put(b.x+x,0,b.z+z,Blocks.HAY_BLOCK);
            for(int z=-2;z<=0;z++)put(b.x-2,1,b.z+z,Blocks.HAY_BLOCK);
            if(organizedStorage)for(int z=-2;z<=-1;z++)put(b.x-1,1,b.z+z,Blocks.HAY_BLOCK);
            else for(int z=-1;z<=0;z++)put(b.x+2,0,b.z+z,Blocks.HAY_BLOCK);
        }
        if(!barbarian){if(!b.use.equals("archive")){put(stockX,1,stockZ,dev.primitivesurvival.fire.Lanterns.STONE_BLOCK.defaultBlockState().setValue(dev.primitivesurvival.fire.Lanterns.LIT,true));site("lamp",stockX,1,stockZ);}
            int floor=at(b.x,0,b.z+half).getY();for(int step=1;step<=2;step++)for(int x=0;x<2;x++){int standing=step==1?floor:Math.clamp(at(b.x+x,0,b.z+half+step).getY(),floor-1,floor+1);var pos=at(b.x+x,0,b.z+half+step);entranceColumns.add(column(pos.getX(),pos.getZ()));putAtHeight(b.x+x,standing-1,b.z+half+step,Blocks.OAK_PLANKS.defaultBlockState());for(int y=standing;y<Math.max(standing+2,organizedStorage?pos.getY()+2:standing+2);y++)putAtHeight(b.x+x,y,b.z+half+step,Blocks.AIR.defaultBlockState());}
        }
    }
}
