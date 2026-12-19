package dev.primitivesurvival.metallurgy;

import com.google.gson.*;
import com.mojang.serialization.MapCodec;
import java.util.*;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A single surface find. No ticking block entity, crater, underground ore or terrain replacement. */
public final class MeteoricIron {
    public static final IntegerProperty BURIAL=IntegerProperty.create("burial",2,4);
    public static final TagKey<Biome> HABITATS=TagKey.create(Registries.BIOME,id("has_meteoric_iron"));
    public static final TagKey<Block> GROUND=TagKey.create(Registries.BLOCK,id("meteoric_iron_ground"));
    public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    public static MeteorBlock BLOCK;
    public static BlockEntityType<Deposit> TYPE;
    private static JsonObject data;
    public static Identifier id(String name){return Identifier.parse("primitive_survival:"+name);}
    public static JsonObject data(){return data;}
    private static Item add(String name,Item.Properties properties){var id=id(name);var item=Registry.register(BuiltInRegistries.ITEM,id,new Item(properties.setId(ResourceKey.create(Registries.ITEM,id)).rarity(Rarity.EPIC)));ITEMS.put(name,item);return item;}
    public static void initialize(){
        try(var input=MeteoricIron.class.getResourceAsStream("/data/primitive_survival/equipment/meteoric_iron.json");var reader=new java.io.InputStreamReader(Objects.requireNonNull(input),java.nio.charset.StandardCharsets.UTF_8)){data=JsonParser.parseReader(reader).getAsJsonObject();}catch(java.io.IOException e){throw new IllegalStateException(e);}
        var raw=id("meteoric_iron");BLOCK=Registry.register(BuiltInRegistries.BLOCK,raw,new MeteorBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK,raw)).strength(.15F).noOcclusion().sound(SoundType.METAL)));
        var item=Registry.register(BuiltInRegistries.ITEM,raw,new BlockItem(BLOCK,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,raw)).useBlockDescriptionPrefix().rarity(Rarity.EPIC)));ITEMS.put("meteoric_iron",item);
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,raw,FabricBlockEntityTypeBuilder.create(Deposit::new,BLOCK).build());
        add("meteoric_iron_chunk",new Item.Properties());
        add("meteoric_iron_knife_blade",new Item.Properties());add("meteoric_iron_longsword_blade",new Item.Properties());
        var knife=data.getAsJsonObject("knife");add("meteoric_iron_knife",new Item.Properties().sword(ToolMaterial.IRON,knife.get("base_damage").getAsFloat(),knife.get("speed_delta").getAsFloat()).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new net.minecraft.world.item.component.AttackRange(0,3.5F,0,5.5F,0,1)).durability(knife.get("durability").getAsInt()).repairable(ITEMS.get("meteoric_iron_chunk")));
        var armor=data.getAsJsonObject("armor");
        var material=new ArmorMaterial(armor.get("durability_factor").getAsInt(),Map.of(ArmorType.HELMET,armor.get("helmet_defense").getAsInt(),ArmorType.CHESTPLATE,armor.get("chest_defense").getAsInt()),armor.get("enchantability").getAsInt(),SoundEvents.ARMOR_EQUIP_IRON,armor.get("toughness").getAsFloat(),armor.get("knockback_resistance").getAsFloat(),TagKey.create(Registries.ITEM,id("repairs_meteoric_iron_armor")),ResourceKey.create(EquipmentAssets.ROOT_ID,id("meteoric_iron")));
        add("meteoric_iron_greaves",dev.primitivesurvival.equipment.PlateArmor.greaves("meteoric_iron",material,armor));
        add("meteoric_iron_helmet",new Item.Properties().humanoidArmor(material,ArmorType.HELMET));add("meteoric_iron_chestplate",new Item.Properties().humanoidArmor(material,ArmorType.CHESTPLATE));
        Registry.register(BuiltInRegistries.FEATURE_TYPE,id("meteoric_iron"),MeteorFeature.CODEC);
        BiomeModifications.addFeature(context->context.hasTag(HABITATS),GenerationStep.Decoration.VEGETAL_DECORATION,ResourceKey.create(Registries.PLACED_FEATURE,id("meteoric_iron")));
    }
    public static final class MeteorBlock extends BaseEntityBlock {
        public MeteorBlock(BlockBehaviour.Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(BURIAL,3));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BURIAL);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Deposit(pos,state);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){double y=-.8*s.getValue(BURIAL);return Shapes.or(Block.box(5,y,5,11,y+8,11),Block.box(4,y+1,6,12,y+5,10),Block.box(7,y+2,4,11,y+7,12));}
        @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p){return w.getFluidState(p).isEmpty()&&w.getFluidState(p.below()).isEmpty()&&w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);}
        @Override protected BlockState updateShape(BlockState s,LevelReader w,ScheduledTickAccess ticks,BlockPos p,Direction d,BlockPos other,BlockState n,RandomSource r){return d==Direction.DOWN&&!s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():super.updateShape(s,w,ticks,p,d,other,n,r);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level w,BlockPos pos,Player p,BlockHitResult hit){
            if(!w.isClientSide()&&w.getBlockEntity(pos) instanceof Deposit deposit&&deposit.remaining>0){
                int count=deposit.remaining;deposit.remaining=0;deposit.setChanged();w.removeBlock(pos,false);
                var stack=new ItemStack(ITEMS.get("meteoric_iron"),count);if(!p.getInventory().add(stack))Block.popResource(w,pos,stack);p.getInventory().setChanged();w.playSound(null,pos,SoundEvents.STONE_BREAK,net.minecraft.sounds.SoundSource.BLOCKS,.6F,.7F);
            }return InteractionResult.SUCCESS;
        }
    }
    public static final class Deposit extends BlockEntity {
        public int remaining=1;
        public Deposit(BlockPos p,BlockState s){super(TYPE,p,s);}
        @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);out.putInt("Remaining",remaining);}
        @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);remaining=Math.clamp(in.getIntOr("Remaining",1),0,1);}
    }
    public static final class MeteorFeature implements Feature {
        public static final MapCodec<MeteorFeature> CODEC=MapCodec.unit(new MeteorFeature());
        @Override public MapCodec<? extends Feature> codec(){return CODEC;}
        @Override public boolean place(WorldGenLevel w,ChunkGenerator generator,RandomSource random,BlockPos at){
            if(!w.getBiome(at).is(HABITATS)||!w.isEmptyBlock(at)||!w.getBlockState(at.below()).is(GROUND)||at.getY()!=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,at.getX(),at.getZ())||!BLOCK.defaultBlockState().canSurvive(w,at))return false;
            return w.setBlock(at,BLOCK.defaultBlockState().setValue(BURIAL,2+random.nextInt(3)),2);
        }
    }
    private MeteoricIron(){}
}
