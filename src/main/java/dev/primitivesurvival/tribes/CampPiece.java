package dev.primitivesurvival.tribes;

import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Each chunk is committed once; native chunk/entity persistence owns subsequent reloads. */
public final class CampPiece extends StructurePiece {
    private final CampPlan plan;
    private final boolean clearNature;
    private final Set<Long> placed=new HashSet<>();
    public CampPiece(CampPlan plan){super(CampStructure.PIECE,0,new BoundingBox(plan.home.getX()-plan.radius-3,plan.home.getY()-16,plan.home.getZ()-plan.radius-3,plan.home.getX()+plan.radius+3,plan.home.getY()+24,plan.home.getZ()+plan.radius+3));this.plan=plan;clearNature=true;setOrientation(null);}
    public CampPiece(StructurePieceSerializationContext context,CompoundTag tag){
        super(CampStructure.PIECE,tag);
        clearNature=tag.getBooleanOr("ClearNaturalObstacles",false);
        String culture=tag.getStringOr("Culture","woodland");
        var terrain=tag.read("Terrain",com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING,com.mojang.serialization.Codec.INT)).orElse(Map.of());
        var wood=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(tag.getStringOr("TroughWood",TribeData.culture(culture).timber())));
        plan=new CampPlan(BlockPos.of(tag.getLongOr("Home",0)),culture,tag.getLongOr("Seed",0),tag.getBooleanOr("Rock",false),terrain,wood,tag.getIntOr("ArchitectureVersion",5));
        placed.addAll(tag.read("Placed",com.mojang.serialization.Codec.LONG.listOf()).orElse(List.of()));
        setOrientation(null);
    }
    @Override protected synchronized void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){tag.putBoolean("ClearNaturalObstacles",clearNature);tag.putInt("ArchitectureVersion",plan.architectureVersion);tag.putLong("Home",plan.home.asLong());tag.putString("Culture",plan.culture);tag.putLong("Seed",plan.seed);tag.putBoolean("Rock",plan.rockBacking);tag.putString("TroughWood",net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(plan.troughWood).toString());if(!plan.terrain.isEmpty())tag.store("Terrain",com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING,com.mojang.serialization.Codec.INT),plan.terrain);tag.store("Placed",com.mojang.serialization.Codec.LONG.listOf(),List.copyOf(placed));}
    public CampPlan plan(){return plan;}
    public UUID id(WorldGenLevel world){return UUID.nameUUIDFromBytes((world.getSeed()+":"+world.getLevel().dimension().identifier()+":"+plan.home.getX()+":"+plan.home.getZ()).getBytes(StandardCharsets.UTF_8));}
    @Override public synchronized void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox box,ChunkPos chunk,BlockPos reference){
        if(placed.contains(chunk.pack()))return;
        var plan=this.plan.forWorld(world);
        if(clearNature)CampClearings.prepare(world,plan,box);
        // Only actual room floors receive short foundations. The yard, paths and boundary retain their terrain.
        for(var floor:plan.foundations())if(box.isInside(floor)){
            int ground=world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,floor.getX(),floor.getZ());
            while(ground>world.getMinY()+1){var state=world.getBlockState(new BlockPos(floor.getX(),ground-1,floor.getZ()));if(state.is(net.minecraft.tags.BlockTags.LOGS)||state.is(net.minecraft.tags.BlockTags.LEAVES)||state.canBeReplaced()||state.isAir())ground--;else break;}
            if(ground>=floor.getY()-3&&ground<=floor.getY()+1&&world.getFluidState(new BlockPos(floor.getX(),ground-1,floor.getZ())).isEmpty())for(int y=ground;y<floor.getY();y++)world.setBlock(new BlockPos(floor.getX(),y,floor.getZ()),Blocks.COBBLESTONE.defaultBlockState(),2);
        }
        for(var e:plan.blocks().entrySet())if(box.isInside(e.getKey())){if(e.getValue().is(Blocks.OAK_FENCE)&&plan.blocks().getOrDefault(e.getKey().below(),Blocks.AIR.defaultBlockState()).is(Blocks.OAK_FENCE)&&world.getBlockState(e.getKey().below(2)).is(Blocks.DIRT_PATH))continue;world.setBlock(e.getKey(),e.getValue(),2);var access=world.getChunk(e.getKey());if(access instanceof net.minecraft.world.level.chunk.ProtoChunk)access.markPosForPostProcessing(e.getKey());}
        for(var at:plan.sites().places().getOrDefault("lamp",List.of()))if(box.isInside(at)&&world.getBlockEntity(at) instanceof dev.primitivesurvival.fire.Lanterns.LanternEntity lamp){lamp.fuel=dev.primitivesurvival.fire.LightingRules.lanternLifetime();lamp.deadline=dev.primitivesurvival.fire.LightingClock.now()+lamp.fuel;lamp.setChanged();}
        UUID id=id(world);
        if(box.isInside(plan.marker())&&world.getBlockEntity(plan.marker()) instanceof CampStandard.Marker marker)marker.configure(id,plan.culture,plan.sites());
        for(var at:plan.sites().places().getOrDefault("stock",List.of()))if(box.isInside(at)&&world.getBlockEntity(at) instanceof Container inventory)seedStock(inventory,at);
        for(var at:plan.sites().places().getOrDefault("archive_tablet_shelf",List.of()))if(box.isInside(at)&&world.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity shelf){dev.primitivesurvival.records.PaleRecords.archive(shelf,plan.seed^at.asLong());var filled=world.getBlockState(at);for(var occupied:ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES)filled=filled.setValue(occupied,true);world.setBlock(at,filled,2);}
        for(var at:plan.sites().places().getOrDefault("laboratory_goods",List.of()))
            if(box.isInside(at)&&world.getBlockEntity(at) instanceof ChestBlockEntity chest)
                dev.primitivesurvival.records.PaleRecords.laboratory(chest,plan.seed^at.asLong());
        for(int i=0;i<plan.jobs.size();i++)if(box.isInside(plan.spawn(i))){
            var npc=Tribes.TYPES.get(plan.barbarian?"neanderthal":plan.culture.equals("pale")?"pale_tribesman":"tribesman").create(world.getLevel(),EntitySpawnReason.STRUCTURE);if(npc==null)throw new IllegalStateException("Missing tribe entity");
            npc.setUUID(UUID.nameUUIDFromBytes((id+":resident:"+i).getBytes(StandardCharsets.UTF_8)));npc.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(plan.spawn(i)));npc.configure(id,plan.culture,plan.marker(),plan.jobs.get(i).equals("hunter"));npc.job(plan.jobs.get(i));world.addFreshEntity(npc);
        }
        for(int i=0;i<plan.animals;i++){
            var spawn=plan.animal(i);
            if(!box.isInside(spawn))continue;
            EntityType<? extends Animal> type=plan.hasGoat&&i==plan.animals-1?EntityTypes.GOAT:switch(plan.culture){
                case "steppe"->i==0?EntityTypes.HORSE:i%2==0?EntityTypes.COW:EntityTypes.SHEEP;
                case "arid"->i==0?EntityTypes.DONKEY:EntityTypes.SHEEP;
                case "river"->i%2==0?EntityTypes.PIG:EntityTypes.COW;
                default->i%2==0?EntityTypes.COW:EntityTypes.PIG;
            };
            var animal=type.create(world.getLevel(),EntitySpawnReason.STRUCTURE);
            if(animal==null)throw new IllegalStateException("Missing camp livestock");
            animal.setUUID(UUID.nameUUIDFromBytes((id+":livestock:"+i).getBytes(StandardCharsets.UTF_8)));
            animal.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(spawn));
            if(animal instanceof Goat goat)goat.finalizeSpawn(world,world.getCurrentDifficultyAt(spawn),EntitySpawnReason.STRUCTURE,null);
            animal.setPersistenceRequired();
            CampLivestock.assign(animal,id,plan.sites().first("pen",plan.marker()));
            if(animal instanceof AbstractHorse horse)horse.setTamed(true);
            world.addFreshEntity(animal);
        }
        placed.add(chunk.pack());
    }
    private void seedStock(Container c,BlockPos at){
        if(plan.richStorage){String category=List.of("meat","stone","herbs","materials").stream().filter(k->plan.sites().places().getOrDefault("stock_"+k,List.of()).contains(at)).findFirst().orElse("");CampSupplies.fill(c,plan.seed^at.asLong(),plan.culture,plan.troughWood.asItem(),category);return;}
        var r=new Random(plan.seed^at.asLong());var goods=plan.barbarian?List.of(Items.BEEF,Items.LEATHER,Items.BONE,dev.primitivesurvival.ModItems.STONE_PEBBLE):List.of(dev.primitivesurvival.brewing.BrewingItems.EMMER,dev.primitivesurvival.ModItems.PLANT_FIBER,Items.BEEF,Items.LEATHER,dev.primitivesurvival.ModItems.FIRED_POT,dev.primitivesurvival.ModItems.ROPE);
        for(int i=0;i<Math.min(c.getContainerSize(),goods.size());i++)c.setItem(i,new ItemStack(goods.get(i),2+r.nextInt(7)));c.setChanged();
    }
}
