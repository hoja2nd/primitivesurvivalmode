package dev.primitivesurvival.world;

import com.google.gson.*;
import com.mojang.serialization.MapCodec;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Surface decoration only. Lakes never use vanilla lava fluid and cannot spread or schedule fluid ticks. */
public final class Volcanoes {
    public static Block STATIC_LAVA,GEYSER;
    private static volatile VolcanicPlan.Settings settings=VolcanicPlan.Settings.DEFAULT;
    public static VolcanicPlan.Settings settings(){return settings;}
    public static VolcanicPlan.Zone zone(WorldGenLevel world,ChunkGenerator generator,int x,int z){
        var map=dev.primitivesurvival.world.earth.EarthWorld.projection(generator);
        return map==null?VolcanicPlan.zone(world.getSeed(),x,z,settings()):dev.primitivesurvival.world.earth.EarthWorld.volcanoZone(map,x,z);
    }
    private static Identifier id(String name){return Identifier.parse("primitive_survival:"+name);}
    public static void initialize(){
        STATIC_LAVA=Registry.register(BuiltInRegistries.BLOCK,id("static_lava"),new StaticLava(BlockBehaviour.Properties.of()
            .setId(ResourceKey.create(Registries.BLOCK,id("static_lava"))).strength(-1,3600000).noCollision().noOcclusion().noLootTable().lightLevel(s->15)));
        GEYSER=Registry.register(BuiltInRegistries.BLOCK,id("geyser"),new Geyser(BlockBehaviour.Properties.ofFullCopy(Blocks.SULFUR)
            .setId(ResourceKey.create(Registries.BLOCK,id("geyser"))).overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE,id("blocks/geyser"))))));
        Registry.register(BuiltInRegistries.ITEM,id("geyser"),new BlockItem(GEYSER,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id("geyser"))).useBlockDescriptionPrefix()));
        loadSettings();
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server,manager,success)->{if(success)loadSettings();});
        Registry.register(BuiltInRegistries.FEATURE_TYPE,id("volcanic_decoration"),VolcanicFeature.CODEC);
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
            ResourceKey.create(Registries.PLACED_FEATURE,id("volcanic_decoration")));
    }
    private static void loadSettings(){
        Path path=FabricLoader.getInstance().getConfigDir().resolve("primitive-survival-worldgen.json");
        try{
            Files.createDirectories(path.getParent());if(!Files.exists(path))Files.writeString(path,new GsonBuilder().setPrettyPrinting().create().toJson(VolcanicPlan.Settings.DEFAULT));
            var v=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            var next=new VolcanicPlan.Settings(v.get("dormantChance").getAsDouble(),v.get("activeChance").getAsDouble(),v.get("dormantDensity").getAsDouble(),v.get("activeDensity").getAsDouble(),v.get("minimumHeight").getAsInt(),v.get("minimumRockFraction").getAsDouble());
            settings=next;
        }catch(Exception e){throw new IllegalArgumentException("Invalid world generation configuration "+path,e);}
    }
    private static boolean rock(BlockState s){return Geology.host(s)||s.is(Blocks.GRAVEL)||s.is(Blocks.TUFF)||s.is(Blocks.SULFUR);}
    private static boolean cap(BlockState s){return rock(s)||s.is(BlockTags.DIRT)||s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.SNOW_BLOCK);}
    public static BlockPos surface(WorldGenLevel world,int x,int z){
        int y=world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z)-1;
        var p=new BlockPos.MutableBlockPos(x,y,z);for(int depth=0;depth<10&&p.getY()>world.getMinY();depth++,p.move(Direction.DOWN))if(world.getBlockState(p).isSolid()&&!world.getBlockState(p).is(BlockTags.LOGS))return p.immutable();
        return new BlockPos(x,y,z);
    }
    public static double exposure(WorldGenLevel world,int x,int z){
        int count=0;for(int dx=-4;dx<=4;dx+=4)for(int dz=-4;dz<=4;dz+=4){var p=surface(world,x+dx,z+dz);var s=world.getBlockState(p);if(s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.SNOW))s=world.getBlockState(p.below());if(rock(s))count++;}return count/9.0;
    }
    public static final class VolcanicFeature implements Feature {
        public static final MapCodec<VolcanicFeature> CODEC=MapCodec.unit(new VolcanicFeature());
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin){
            int x0=Math.floorDiv(origin.getX(),16)*16,z0=Math.floorDiv(origin.getZ(),16)*16,x=x0+8,z=z0+8;
            var config=settings();var zone=zone(world,generator,x,z);
            if(zone.type()==VolcanicPlan.Type.NONE&&zone(world,generator,x0,z0).type()==VolcanicPlan.Type.NONE&&zone(world,generator,x0+15,z0).type()==VolcanicPlan.Type.NONE&&zone(world,generator,x0,z0+15).type()==VolcanicPlan.Type.NONE&&zone(world,generator,x0+15,z0+15).type()==VolcanicPlan.Type.NONE)return false;
            var center=surface(world,x,z);var type=zone.type();
            for(int dx=0;dx<16;dx++)for(int dz=0;dz<16;dz++){
                int xx=x0+dx,zz=z0+dz;var local=zone(world,generator,xx,zz);if(local.weight()<=.15)continue;
                var at=surface(world,xx,zz);if(at.getY()<config.minimumHeight()||!cap(world.getBlockState(at)))continue;
                var top=world.getBlockState(at);if(!rock(top)&&!(top.is(Blocks.SNOW_BLOCK)&&rock(world.getBlockState(at.below()))))continue;
                if(VolcanicPlan.eligible(local,at.getY(),exposure(world,xx,zz),config)==VolcanicPlan.Type.NONE)continue;
                // Retain vegetation on dormant slopes; active rocky surfaces are deliberately exposed.
                double patch=GeologyPlan.noise(world.getSeed()^120,xx,zz,13);
                if(local.type()==VolcanicPlan.Type.DORMANT&&patch>.72)continue;
                Block material=local.type()==VolcanicPlan.Type.ACTIVE?(patch>.78?Blocks.SULFUR:patch<.17?Geology.ROCKS.get("obsidian"):Geology.ROCKS.get("basalt")):
                    patch<.24?Blocks.TUFF:Geology.ROCKS.get("basalt");
                for(int depth=0;depth<2;depth++){var p=at.below(depth);if(cap(world.getBlockState(p)))world.setBlock(p,material.defaultBlockState(),2);}
                if(local.type()==VolcanicPlan.Type.ACTIVE){var above=at.above();var s=world.getBlockState(above);if(s.canBeReplaced()&&s.getFluidState().isEmpty()&&!s.isAir())world.setBlock(above,Blocks.AIR.defaultBlockState(),2);}
            }
            var map=dev.primitivesurvival.world.earth.EarthWorld.projection(generator);
            boolean corePlaced=false;
            if(map!=null&&config.activeDensity()>0)for(var core:dev.primitivesurvival.world.earth.EarthWorld.activeCores(map,x0>>4,z0>>4))corePlaced|=coreLake(world,x0,z0,core);
            if(corePlaced)return true;
            // A compact real volcano occupies only a few chunks. Give eligible active sites
            // recognizable core ornaments; the sparse per-chunk roll alone often made them empty.
            String primary="";
            if(dev.primitivesurvival.world.earth.EarthProjection.EARTH.equals(map)&&type==VolcanicPlan.Type.ACTIVE&&config.activeDensity()>0){
                int dx=(x0>>4)-Math.floorDiv(zone.centerX(),16),dz=(z0>>4)-Math.floorDiv(zone.centerZ(),16);
                if(dx==0&&dz==0)primary="lava";
                else if(dx==1&&dz==0)primary="sulfur";
                else if(dx==0&&dz==1)primary="geyser";
                else if(Math.abs(x-zone.centerX())<=16&&Math.abs(z-zone.centerZ())<=16)primary="lava";
            }
            if(primary.isEmpty()&&!VolcanicPlan.decorate(world.getSeed(),x0>>4,z0>>4,type,config))return true;
            String ornament=primary.isEmpty()?VolcanicPlan.ornament(world.getSeed(),x0>>4,z0>>4,type):primary;
            int radius=2+Math.floorMod(GeologyPlan.hash(world.getSeed()^121,x0,0,z0),3);
            // Rocky summits rarely have a flat patch at the chunk center. Search small terraces
            // within this chunk, then fall back to a smaller bowl instead of rejecting the whole site.
            int step=dev.primitivesurvival.world.earth.EarthWorld.projection(generator)==null?4:2;
            for(int size=radius;size>=(!primary.isEmpty()||ornament.equals("geyser")?1:2);size--)for(int dx=2;dx<=14;dx+=step)for(int dz=2;dz<=14;dz+=step){
                var at=surface(world,x0+dx,z0+dz);
                if(VolcanicPlan.eligible(zone(world,generator,at.getX(),at.getZ()),at.getY(),exposure(world,at.getX(),at.getZ()),config)!=type||!cap(world.getBlockState(at)))continue;
                if(basin(world,at,size,ornament,primary.isEmpty()?3:6))return true;
                // A steam vent needs a solid geothermal cap, not a level pond. Keep steep sites
                // intact and use a small fumarole when a contained water bowl cannot fit.
                if(size==1&&ornament.equals("geyser")&&vent(world,at))return true;
            }
            return true;
        }
    }
    /** Compact Earth summit bowls, separate from unchanged random mountain ornaments. */
    private static BlockPos coreSurface(WorldGenLevel world,int x,int z){
        // The motion heightmap can still describe pre-decoration relief in image chunks.
        // Read the actual top crust; never mistake a deep tunnel floor for the summit.
        var type=world instanceof net.minecraft.server.level.WorldGenRegion?Heightmap.Types.WORLD_SURFACE_WG:Heightmap.Types.WORLD_SURFACE;
        var at=new BlockPos.MutableBlockPos(x,world.getHeight(type,x,z)-1,z);
        for(int depth=0;depth<16&&at.getY()>world.getMinY();depth++,at.move(Direction.DOWN))if(world.getBlockState(at).isSolid()&&!world.getBlockState(at).is(BlockTags.LOGS))return at.immutable();
        return at.immutable();
    }
    private static boolean coreLake(WorldGenLevel world,int x0,int z0,VolcanicPlan.Zone core){
        var candidates=new ArrayList<BlockPos>();
        for(int dx=1;dx<=14;dx++)for(int dz=1;dz<=14;dz++){
            int x=x0+dx,z=z0+dz;
            if(Math.hypot(x-core.centerX(),z-core.centerZ())<=12)candidates.add(coreSurface(world,x,z));
        }
        candidates.sort(Comparator.comparingDouble(p->Math.hypot(p.getX()-core.centerX(),p.getZ()-core.centerZ())));
        // The compact DEM uses 128/224 of the old vertical span. The same highland threshold scales with it.
        int minimum=64+(int)Math.round((settings().minimumHeight()-64)*128./224);
        for(int radius=5;radius>=3;radius--)for(var at:candidates){
            // Keep each bowl in its decorating chunk: neighbouring terrain/features
            // must not later cut across a partially generated lake.
            if(at.getX()-radius-1<x0||at.getX()+radius+1>=x0+16||at.getZ()-radius-1<z0||at.getZ()+radius+1>=z0+16)continue;
            if(at.getY()<minimum||!cap(world.getBlockState(at))||!world.getFluidState(at.above()).isEmpty())continue;
            if(basin(world,at,radius,"lava",5,true))return true;
        }
        return false;
    }
    public static boolean vent(WorldGenLevel world,BlockPos at){
        if(!world.ensureCanWrite(at)||!cap(world.getBlockState(at))||!cap(world.getBlockState(at.below()))||!world.getFluidState(at.above()).isEmpty())return false;
        var above=world.getBlockState(at.above());if(!above.isAir()&&!above.canBeReplaced())return false;
        world.setBlock(at,GEYSER.defaultBlockState(),2);
        if(!above.isAir())world.setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);
        for(var direction:Direction.Plane.HORIZONTAL){var p=at.relative(direction);if(world.ensureCanWrite(p)&&cap(world.getBlockState(p))&&cap(world.getBlockState(p.below())))world.setBlock(p,Blocks.SULFUR.defaultBlockState(),2);}
        return true;
    }
    /** Closed solid bowl, built only in the top crust. Existing cave air/water is never filled. */
    public static boolean basin(WorldGenLevel world,BlockPos center,int radius,String ornament){
        return basin(world,center,radius,ornament,3);
    }
    private static boolean basin(WorldGenLevel world,BlockPos center,int radius,String ornament,int reliefLimit){
        return basin(world,center,radius,ornament,reliefLimit,false);
    }
    private static boolean basin(WorldGenLevel world,BlockPos center,int radius,String ornament,int reliefLimit,boolean sulfurRim){
        // A shallow bowl can follow a mildly uneven existing surface without cutting into a cave.
        int minimum=Integer.MAX_VALUE,maximum=Integer.MIN_VALUE;
        for(int dx=-radius-1;dx<=radius+1;dx++)for(int dz=-radius-1;dz<=radius+1;dz++)if(dx*dx+dz*dz<=(radius+1)*(radius+1)){
            int height=(sulfurRim?coreSurface(world,center.getX()+dx,center.getZ()+dz):surface(world,center.getX()+dx,center.getZ()+dz)).getY();minimum=Math.min(minimum,height);maximum=Math.max(maximum,height);
        }
        if(maximum-minimum>reliefLimit)return false;center=new BlockPos(center.getX(),minimum+1,center.getZ());
        List<BlockPos> inside=new ArrayList<>(),rim=new ArrayList<>();
        for(int dx=-radius-1;dx<=radius+1;dx++)for(int dz=-radius-1;dz<=radius+1;dz++){
            int distance=dx*dx+dz*dz;if(distance>(radius+1)*(radius+1))continue;
            var p=center.offset(dx,0,dz);if(!world.ensureCanWrite(p)||!cap(world.getBlockState(p.below()))||!cap(world.getBlockState(p.below(2))))return false;
            for(int y=p.getY();y<=maximum+1;y++){var s=world.getBlockState(new BlockPos(p.getX(),y,p.getZ()));if(!s.getFluidState().isEmpty()||(!s.isAir()&&!cap(s)&&!s.canBeReplaced()))return false;}
            if(distance<=radius*radius)inside.add(p);else rim.add(p);
        }
        Block lining=ornament.equals("sulfur")||ornament.equals("spring")||ornament.equals("geyser")?Blocks.SULFUR:Geology.ROCKS.get("basalt");
        // Cardinal neighbors of each liquid cell are guaranteed inside or in the solid rim.
        int rimIndex=Math.floorMod(GeologyPlan.hash(world.getSeed()^125,center.getX(),0,center.getZ()),4);
        for(var p:rim){
            Block rimBlock=sulfurRim&&rimIndex++%4!=0?Blocks.SULFUR:lining;
            world.setBlock(p,rimBlock.defaultBlockState(),2);world.setBlock(p.below(),lining.defaultBlockState(),2);
            if(sulfurRim)for(int y=p.getY()+1;y<=maximum+1;y++)world.setBlock(new BlockPos(p.getX(),y,p.getZ()),Blocks.AIR.defaultBlockState(),2);
        }
        for(var p:inside){world.setBlock(p.below(),lining.defaultBlockState(),2);world.setBlock(p,ornament.equals("lava")?STATIC_LAVA.defaultBlockState():Blocks.WATER.defaultBlockState(),2);for(int y=p.getY()+1;y<=maximum+1;y++)world.setBlock(new BlockPos(p.getX(),y,p.getZ()),Blocks.AIR.defaultBlockState(),2);}
        if(ornament.equals("geyser"))world.setBlock(center,GEYSER.defaultBlockState(),2);
        // Core lakes replace the chunk ornament, so retain a geothermal vent on
        // their solid sulfur rim instead of silently losing the site's geyser.
        if(sulfurRim&&!rim.isEmpty())world.setBlock(rim.get(Math.floorMod(GeologyPlan.hash(world.getSeed()^126,center.getX(),0,center.getZ()),rim.size())),GEYSER.defaultBlockState(),2);
        return true;
    }
    public static final class StaticLava extends Block {
        StaticLava(BlockBehaviour.Properties properties){super(properties);}
        @Override protected void entityInside(BlockState state,Level world,BlockPos pos,Entity entity,InsideBlockEffectApplier effects,boolean moving){if(!world.isClientSide()){entity.lavaIgnite();entity.lavaHurt();}}
    }
    public static final class Geyser extends Block {
        Geyser(BlockBehaviour.Properties properties){super(properties);}
        @Override public void animateTick(BlockState state,Level world,BlockPos pos,RandomSource random){
            if(world.getNearestPlayer(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,24,false)==null)return;
            if(random.nextInt(5)==0)world.addParticle(ParticleTypes.CLOUD,pos.getX()+.5,pos.getY()+1.05,pos.getZ()+.5,0,.055,0);
            if(random.nextInt(120)==0)world.playLocalSound(pos,SoundEvents.LAVA_AMBIENT,SoundSource.BLOCKS,.12F,1.5F,false);
        }
    }
}
