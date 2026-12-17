package dev.primitivesurvival.world;

import com.google.gson.*;
import com.mojang.serialization.MapCodec;
import java.util.*;
import dev.primitivesurvival.PrimitiveSurvival;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.resource.v1.*;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.Feature;

public final class Geology {
    public static final Map<String, Block> ROCKS = new LinkedHashMap<>();
    public static final Map<String, Block> ORES = new LinkedHashMap<>();
    private static volatile List<GeologyPlan.Ore> oreRules = List.of();
    private static volatile Map<String,Integer> pocketCaps=Map.of();
    private static volatile Set<Block> gemBlocks=Set.of(),pocketBlocks=Set.of();
    private static volatile Map<String,Double> exposureRadii=Map.of();
    private static volatile Map<String,Integer> minimumCover=Map.of();
    private record Rules(List<GeologyPlan.Ore> veins,Map<String,Integer> caps,Set<String> gems,Map<String,Double> exposures,Map<String,Integer> covers) {}
    private static final String[] NAMES = {"chert", "shale", "hornfels", "obsidian", "quartzite", "granite", "basalt", "limestone", "sandstone"};
    public static Block register(String name, float strength) {
        var id = Identifier.parse("primitive_survival:" + name);
        var block = Registry.register(BuiltInRegistries.BLOCK, id, new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
            .setId(ResourceKey.create(Registries.BLOCK, id)).strength(name.equals("obsidian")?dev.primitivesurvival.MiningRules.obsidianHardness():strength,strength).sound(name.equals("obsidian")?SoundType.GLASS:SoundType.STONE).requiresCorrectToolForDrops()));
        Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
        return block;
    }
    public static void initialize() {
        for(int i = 0; i < NAMES.length; i++) ROCKS.put(NAMES[i], register(NAMES[i], switch(i) { case 1,7,8 -> 1.5F; case 3 -> 5F; default -> 3F; }));
        ORES.put("hematite_ore", register("hematite_ore", 4));
        ORES.put("copper_vein", register("copper_vein", 3));
        for(String mineral:List.of("cassiterite","galena","sphalerite","halite","cinnabar","ruby","sapphire","garnet","opal"))
            ORES.put(mineral+"_ore",mineral.equals("halite")?register(mineral+"_ore",1.5F):registerOre(mineral+"_ore",3));
        ORES.put("quartz_vein",registerOre("quartz_vein",3));
        ORES.put("fine_sandstone",register("fine_sandstone",1.5F));
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:geology"), new SimpleReloadListener<Rules>() {
            @Override protected Rules prepare(PreparableReloadListener.SharedState state) {
                var rules = new ArrayList<GeologyPlan.Ore>();
                var caps=new HashMap<String,Integer>();
                var gems=new HashSet<String>();
                var exposures=new HashMap<String,Double>();
                var covers=new HashMap<String,Integer>();
                state.resourceManager().listResources("geology", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
                    try(var reader = resource.openAsReader()) {
                        var data = JsonParser.parseReader(reader).getAsJsonObject();
                        for(var element : data.getAsJsonArray("veins")) {
                            var v = element.getAsJsonObject();
                            var rule = new GeologyPlan.Ore(v.get("block").getAsString(), v.get("min_y").getAsInt(), v.get("max_y").getAsInt(),
                                v.get("attempts").getAsInt(), v.get("length").getAsInt(), v.get("radius").getAsInt(), v.get("rarity").getAsInt(),
                                integer(v,"province_size",128),v.has("vertical_radius")?v.get("vertical_radius").getAsDouble():
                                    v.get("block").getAsString().matches(".*(halite_ore|fine_sandstone)")?1/Math.sqrt(2):v.get("radius").getAsInt(),
                                integer(v,"surface_rarity",0),integer(v,"surface_radius",1),integer(v,"surface_depth",1));
                            if(rule.minimum() < -59 || rule.maximum() > 200 || rule.minimum() > rule.maximum() || rule.attempts() < 1 || rule.attempts() > 8 ||
                                rule.provinceSize()<128||rule.provinceSize()>1024||(rule.provinceSize()&(rule.provinceSize()-1))!=0||
                                rule.length() < 16 || rule.length() > Math.max(160,rule.provinceSize()) || rule.radius() < 1 || rule.radius() > rule.provinceSize()/8 || rule.rarity() < 1 ||
                                !Double.isFinite(rule.verticalRadius())||rule.verticalRadius()<=0||rule.verticalRadius()>32||
                                rule.surfaceRarity()<0||rule.surfaceRarity()>4096||rule.surfaceRadius()<1||rule.surfaceRadius()>3||rule.surfaceDepth()<1||rule.surfaceDepth()>8||
                                !BuiltInRegistries.BLOCK.containsKey(Identifier.parse(rule.id()))) throw new IllegalArgumentException("Invalid vein " + rule);
                            rules.add(rule);
                            int cover=integer(v,"min_cover",0);if(cover<0||cover>64)throw new IllegalArgumentException("Invalid minimum cover "+cover);
                            if(cover>0)covers.put(rule.id(),cover);
                            int cap=integer(v,"max_blocks",0);if(cap<0||cap>64)throw new IllegalArgumentException("Invalid pocket cap "+cap);
                            if(cap>0)caps.put(rule.id(),cap);
                            if(v.has("gem")&&v.get("gem").getAsBoolean()){if(cap!=2)throw new IllegalArgumentException("Gems must have cap2");gems.add(rule.id());}
                            if(v.has("exposure_vertical_radius")){double radius=v.get("exposure_vertical_radius").getAsDouble();if(!Double.isFinite(radius)||radius<rule.verticalRadius()||radius>32)throw new IllegalArgumentException("Invalid exposed radius");exposures.put(rule.id(),radius);}
                        }
                    } catch(Exception e) { throw new IllegalArgumentException("Geology data " + id, e); }
                });
                return new Rules(List.copyOf(rules),Map.copyOf(caps),Set.copyOf(gems),Map.copyOf(exposures),Map.copyOf(covers));
            }
            @Override protected void apply(Rules rules, PreparableReloadListener.SharedState state) {
                oreRules=rules.veins;pocketCaps=rules.caps;exposureRadii=rules.exposures;minimumCover=rules.covers;
                pocketBlocks=rules.caps.keySet().stream().map(id->BuiltInRegistries.BLOCK.getValue(Identifier.parse(id))).collect(java.util.stream.Collectors.toUnmodifiableSet());
                gemBlocks=rules.gems.stream().map(id->BuiltInRegistries.BLOCK.getValue(Identifier.parse(id))).collect(java.util.stream.Collectors.toUnmodifiableSet());
            }
        });
        BiomeModifications.create(Identifier.parse("primitive_survival:geology")).add(ModificationPhase.REMOVALS, BiomeSelectors.foundInOverworld(), context -> {
            var settings = context.getGenerationSettings();
            // Preserve dirt/gravel, structures, terrain, caves, carvers and Nether ore generation.
            for(var feature : List.copyOf(settings.getFeatures(GenerationStep.Decoration.UNDERGROUND_ORES))) {
                var key = feature.unwrapKey().orElse(null); if(key == null || !key.identifier().getNamespace().equals("minecraft")) continue;
                String path = key.identifier().getPath();
                if(path.startsWith("ore_") && !path.equals("ore_dirt") && !path.equals("ore_gravel")) settings.removeFeature(key);
            }
        });
        Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.parse("primitive_survival:geology"), GeologyFeature.CODEC);
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
            ResourceKey.create(Registries.PLACED_FEATURE, Identifier.parse("primitive_survival:geology")));
    }
    private static int integer(JsonObject data,String key,int fallback){return data.has(key)?data.get(key).getAsInt():fallback;}
    public static Block rock(int index){return index==GeologyPlan.STONE?Blocks.STONE:ROCKS.get(NAMES[index]);}
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty ORE_HOST=net.minecraft.world.level.block.state.properties.IntegerProperty.create("host",0,9);
    private static Block registerOre(String name,float strength){
        var id=Identifier.parse("primitive_survival:"+name);
        int primary=switch(name){case "cassiterite_ore","quartz_vein"->GeologyPlan.GRANITE;case "galena_ore","sphalerite_ore"->GeologyPlan.LIMESTONE;case "cinnabar_ore","sapphire_ore"->GeologyPlan.BASALT;case "opal_ore"->GeologyPlan.SANDSTONE;default->GeologyPlan.HORNFELS;};
        var block=Registry.register(BuiltInRegistries.BLOCK,id,new HostedOre(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
            .setId(ResourceKey.create(Registries.BLOCK,id)).strength(strength).requiresCorrectToolForDrops(),primary));
        Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(block,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()));return block;
    }
    public static final class HostedOre extends Block {
        HostedOre(BlockBehaviour.Properties properties,int primary){super(properties);registerDefaultState(stateDefinition.any().setValue(ORE_HOST,primary));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(ORE_HOST);}
    }
    public static Block regionalRock(long seed,int x,int y,int z){return rock(GeologyPlan.column(seed,x,z,Volcanoes.settings()).at(y));}
    public static boolean host(BlockState state) { return state.isSolid()&&state.getFluidState().isEmpty()&&(state.is(BlockTags.BASE_STONE_OVERWORLD) || ROCKS.containsValue(state.getBlock())); }
    /** Natural evaporite never replaces or directly touches source, flowing or waterlogged water. */
    public static boolean dryDeposit(String id,net.minecraft.world.level.BlockGetter world,BlockPos pos){
        if(!id.equals("primitive_survival:halite_ore"))return true;
        if(world.getFluidState(pos).is(FluidTags.WATER))return false;
        for(var direction:Direction.values())if(world.getFluidState(pos.relative(direction)).is(FluidTags.WATER))return false;
        return true;
    }
    public static List<GeologyPlan.Ore> rules() { return oreRules; }
    public static boolean naturalCover(String id,WorldGenLevel world,BlockPos pos){
        int cover=minimumCover.getOrDefault(id,0);
        return cover==0||pos.getY()<=world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,pos.getX(),pos.getZ())-1-cover;
    }
    public static GeologyPlan.Column column(WorldGenLevel world,ChunkGenerator generator,int x,int z){
        var map=dev.primitivesurvival.world.earth.EarthWorld.projection(generator);
        if(map==null)return GeologyPlan.column(world.getSeed(),x,z,Volcanoes.settings());
        return GeologyPlan.column(world.getSeed(),x,z,Volcanoes.settings(),map.width(),
            dev.primitivesurvival.world.earth.EarthWorld.volcanoZone(map,x,z).type()!=VolcanicPlan.Type.NONE);
    }
    public static final class GeologyFeature implements Feature {
        public static final MapCodec<GeologyFeature> CODEC = MapCodec.unit(new GeologyFeature());
        @Override public MapCodec<? extends Feature> codec() { return CODEC; }
        @Override public boolean place(WorldGenLevel world, ChunkGenerator generator, RandomSource random, BlockPos origin) {
            int x0 = Math.floorDiv(origin.getX(),16)*16, z0 = Math.floorDiv(origin.getZ(),16)*16;
            var chunk = world.getChunk(x0 >> 4,z0 >> 4);
            var builtStone=dev.primitivesurvival.tribes.CampClearings.protectedStone(world,chunk.getPos());
            var pos = new BlockPos.MutableBlockPos();
            var columns=new GeologyPlan.Column[16][16];
            var deposits=new LinkedHashMap<BlockPos,BlockState>();
            boolean realistic=dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(world);
            for(int x = x0; x < x0 + 16; x++) for(int z = z0; z < z0 + 16; z++) {
                var column=column(world,generator,x,z);columns[x-x0][z-z0]=column;
                int top = Math.min(world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z) - 2, world.getMaxY());
                for(int y = world.getMinY(); y <= top + 1; y++) {
                    pos.set(x,y,z);
                    if(builtStone.contains(pos))continue;
                    // Only newly generated deposits are subject to the founding profile.
                    // This feature never reruns on saved, player-placed storage blocks.
                    var natural=chunk.getBlockState(pos);
                    if((realistic && depositType(natural)==Blocks.REDSTONE_ORE) || natural.is(Blocks.RAW_IRON_BLOCK)
                            || natural.is(Blocks.RAW_COPPER_BLOCK) || natural.is(Blocks.RAW_GOLD_BLOCK)){
                        chunk.setBlockState(pos,rock(column.at(y)).defaultBlockState(),2);
                        continue;
                    }
                    if(y<world.getMinY()+5||y>top)continue;
                    // Native noise veins can predate this feature. Include their existing ore
                    // in the same size budget, otherwise giant copper/iron bodies bypass it.
                    var existing=chunk.getBlockState(pos);
                    if(pocketBlocks.contains(existing.getBlock())&&pocketCaps.containsKey(BuiltInRegistries.BLOCK.getKey(existing.getBlock()).toString())){
                        if(naturalCover(BuiltInRegistries.BLOCK.getKey(existing.getBlock()).toString(),world,pos))deposits.put(pos.immutable(),existing);
                        chunk.setBlockState(pos,rock(column.at(y)).defaultBlockState(),2);continue;
                    }
                    if(!host(chunk.getBlockState(pos))) continue;
                    int material=column.at(y);
                    // Ordinary deep stone survives; named geological beds/intrusions still extend below Y0.
                    if(material==GeologyPlan.STONE&&chunk.getBlockState(pos).is(Blocks.DEEPSLATE))continue;
                    var target=rock(material).defaultBlockState();if(!chunk.getBlockState(pos).equals(target))chunk.setBlockState(pos,target,2);
                }
            }
            var map=dev.primitivesurvival.world.earth.EarthWorld.projection(generator);
            for(var vein : GeologyPlan.veins(world.getSeed(),x0,z0,oreRules,map==null?0:map.width())) {
                if(realistic && vein.id().equals("minecraft:redstone_ore"))continue;
                var ore = BuiltInRegistries.BLOCK.getValue(Identifier.parse(vein.id())).defaultBlockState();
                var visible=new GeologyPlan.Vein(vein.id(),vein.ax(),vein.ay(),vein.az(),vein.bx(),vein.by(),vein.bz(),vein.radius(),exposureRadii.getOrDefault(vein.id(),vein.verticalRadius()));
                boolean extended=visible.verticalRadius()>vein.verticalRadius();
                int ymin = Math.max(world.getMinY() + 5, (int)Math.floor(Math.min(vein.ay(),vein.by()) - visible.verticalRadius()));
                int ymax = Math.min(world.getMaxY(), (int)Math.ceil(Math.max(vein.ay(),vein.by()) + visible.verticalRadius()));
                for(int x = x0; x < x0 + 16; x++) for(int z = z0; z < z0 + 16; z++) for(int y = ymin; y <= ymax; y++) {
                    if(!vein.contains(x,y,z)&&!(extended&&visible.contains(x,y,z)&&exposed(world,new BlockPos(x,y,z)))) continue;
                    pos.set(x,y,z);int material=columns[x-x0][z-z0].at(y);
                    if(builtStone.contains(pos))continue;
                    if(!deposits.containsKey(pos)&&host(chunk.getBlockState(pos))&&GeologyPlan.oreHost(vein.id(),material)&&dryDeposit(vein.id(),world,pos)&&naturalCover(vein.id(),world,pos)){
                        var placed=ore.hasProperty(ORE_HOST)?ore.setValue(ORE_HOST,material):ore;
                        deposits.put(pos.immutable(),placed);
                    }
                }
            }
            // Expose small mineral lenses by replacing existing land solids only. Never add a
            // mound, fill air/water, move a heightmap or excavate a cave. Deep ore bands stay intact.
            for(var outcrop:GeologyPlan.outcrops(world.getSeed(),x0,z0,oreRules,map==null?0:map.width())){
                if(realistic && outcrop.id().equals("minecraft:redstone_ore"))continue;
                if(minimumCover.getOrDefault(outcrop.id(),0)>0)continue;
                var ore=BuiltInRegistries.BLOCK.getValue(Identifier.parse(outcrop.id())).defaultBlockState();
                for(int x=Math.max(x0,outcrop.x()-outcrop.radius());x<=Math.min(x0+15,outcrop.x()+outcrop.radius());x++)
                    for(int z=Math.max(z0,outcrop.z()-outcrop.radius());z<=Math.min(z0+15,outcrop.z()+outcrop.radius());z++){
                        if(!outcrop.contains(x,z))continue;
                        int y=world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)-1;
                        pos.set(x,y,z);
                        if(!surfaceHost(chunk.getBlockState(pos))||!world.getBlockState(pos.above()).isAir())continue;
                        var column=columns[x-x0][z-z0];
                        if(!GeologyPlan.oreHost(outcrop.id(),column.at(y)))continue;
                        int depth=outcrop.depthAt(x,z);
                        for(int d=0;d<depth;d++){
                            pos.set(x,y-d,z);int material=column.at(y-d);
                            if(builtStone.contains(pos)||deposits.containsKey(pos)||!surfaceHost(chunk.getBlockState(pos))||!GeologyPlan.oreHost(outcrop.id(),material)||!dryDeposit(outcrop.id(),world,pos))continue;
                            deposits.put(pos.immutable(),ore.hasProperty(ORE_HOST)?ore.setValue(ORE_HOST,material):ore);
                        }
                    }
            }
            placePockets(world,chunk,deposits,map==null?0:map.width());
            return true;
        }
        private static boolean exposed(net.minecraft.world.level.BlockGetter world,BlockPos pos){for(var face:Direction.values()){var other=world.getBlockState(pos.relative(face));if(!other.isSolid()&&other.getFluidState().isEmpty())return true;}return false;}
        // Select the host variant only after the shared vein has been sampled and capped.
        private static BlockState hostVariant(net.minecraft.world.level.chunk.ChunkAccess chunk,BlockPos at,BlockState ore) {
            return ore.is(Blocks.REDSTONE_ORE) && chunk.getBlockState(at).is(Blocks.DEEPSLATE)
                ? Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState() : ore;
        }
        private synchronized void placePockets(WorldGenLevel world,net.minecraft.world.level.chunk.ChunkAccess chunk,Map<BlockPos,BlockState> deposits,int period){
            var groups=new LinkedHashMap<String,List<OrePocketPlan.Point>>();var limits=new HashMap<String,Integer>();
            for(var entry:deposits.entrySet()){
                var at=entry.getKey();String id=BuiltInRegistries.BLOCK.getKey(entry.getValue().getBlock()).toString();int cap=pocketCaps.getOrDefault(id,0);
                if(cap==0){chunk.setBlockState(at,hostVariant(chunk,at,entry.getValue()),2);continue;}
                // Surface and underground share one pocket. Different species can retain
                // separate visible pockets in a cell, but may never merge into a larger gem pile.
                String group=id+":"+Math.floorDiv(at.getY(),16);
                boolean exposed=false;for(var face:Direction.values()){var other=world.getBlockState(at.relative(face));if(!other.isSolid()&&other.getFluidState().isEmpty()){exposed=true;break;}}
                groups.computeIfAbsent(group,k->new ArrayList<>()).add(new OrePocketPlan.Point(at.getX(),at.getY(),at.getZ(),exposed));limits.put(group,cap);
            }
            // A buried cell must not exhaust a neighboring visible cell's connected budget.
            // Process exposure-bearing groups first, before any hidden pockets.
            var ordered=groups.entrySet().stream().sorted(Comparator.comparing((Map.Entry<String,List<OrePocketPlan.Point>> e)->e.getValue().stream().noneMatch(OrePocketPlan.Point::exposed))).toList();
            for(var group:ordered){
                var candidates=group.getValue();var first=candidates.getFirst();boolean gem=gemBlocks.contains(deposits.get(new BlockPos(first.x(),first.y(),first.z())).getBlock());
                var state=deposits.get(new BlockPos(first.x(),first.y(),first.z()));int maximum=limits.get(group.getKey());
                candidates=candidates.stream().filter(p->pocketFits(world,new BlockPos(p.x(),p.y(),p.z()),state,maximum,gem)).toList();
                for(var point:OrePocketPlan.select(candidates,maximum,world.getSeed()^group.getKey().hashCode(),period)){
                    var at=new BlockPos(point.x(),point.y(),point.z());
                    var ore=deposits.get(at);
                    if(pocketFits(world,at,ore,maximum,gem))chunk.setBlockState(at,hostVariant(chunk,at,ore),2);
                }
            }
        }
        private static boolean surfaceHost(BlockState state){return state.getFluidState().isEmpty()&&state.isSolid()&&
            (host(state)||state.is(BlockTags.DIRT)||state.is(Blocks.SAND)||state.is(Blocks.RED_SAND)||state.is(Blocks.GRAVEL));}
    }
    private static Block depositType(BlockState state) {
        return state.is(Blocks.DEEPSLATE_REDSTONE_ORE) ? Blocks.REDSTONE_ORE : state.getBlock();
    }
    /** Check the final connected component, including earlier cells/chunks and other gem species. */
    public static boolean pocketFits(net.minecraft.world.level.BlockGetter world,BlockPos at,BlockState state,int maximum,boolean gem){
        var seen=new HashSet<BlockPos>();seen.add(at);var queue=new ArrayDeque<BlockPos>();queue.add(at);
        while(!queue.isEmpty()){
            var p=queue.remove();
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){
                int distance=Math.abs(dx)+Math.abs(dy)+Math.abs(dz);if(distance==0||!gem&&distance!=1)continue;
                var next=p.offset(dx,dy,dz);if(seen.contains(next))continue;var other=world.getBlockState(next);
                if(gem?!gemBlocks.contains(other.getBlock()):depositType(other)!=depositType(state))continue;
                seen.add(next);if(seen.size()>maximum)return false;queue.add(next);
            }
        }return true;
    }
}
