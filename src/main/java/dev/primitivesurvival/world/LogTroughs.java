package dev.primitivesurvival.world;
import com.google.gson.*;
import com.mojang.serialization.MapCodec;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.PotBrews;
import dev.primitivesurvival.crafting.ToolFunctions;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
/** One shared cauldron-sized water reserve across one, two or three horizontal log sections. */
public final class LogTroughs {
    public static final Map<Block,Trough> BY_LOG=new LinkedHashMap<>();
    public enum Part implements StringRepresentable {SINGLE,LEFT,MIDDLE,RIGHT;public String getSerializedName(){return name().toLowerCase(Locale.ROOT);}boolean left(){return this==MIDDLE||this==RIGHT;}boolean right(){return this==LEFT||this==MIDDLE;}}
    public static final EnumProperty<Direction.Axis> AXIS=BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Part> PART=EnumProperty.create("part",Part.class);
    public static final IntegerProperty LEVEL=IntegerProperty.create("level",0,3);
    public static final IntegerProperty SPAN=IntegerProperty.create("span",1,3);
    public static void registerUse(){UseBlockCallback.EVENT.register(LogTroughs::carve);}
    public static Block regionalWood(String biome,String culture){
        String name=biome.toLowerCase(Locale.ROOT);if(name.contains("mangrove"))return Blocks.MANGROVE_LOG;if(name.contains("cherry"))return Blocks.CHERRY_LOG;if(name.contains("birch"))return Blocks.BIRCH_LOG;if(name.contains("dark_forest")||name.contains("pale_garden"))return Blocks.DARK_OAK_LOG;if(name.contains("jungle"))return Blocks.JUNGLE_LOG;if(name.contains("savanna"))return Blocks.ACACIA_LOG;if(name.contains("taiga")||name.contains("snow")||name.contains("frozen")||name.contains("grove"))return Blocks.SPRUCE_LOG;if(name.contains("forest")||name.contains("plains")||name.contains("meadow")||name.contains("swamp")||name.contains("river")||name.contains("beach")||name.contains("badlands"))return Blocks.OAK_LOG;
        var wood=BuiltInRegistries.BLOCK.getValue(Identifier.parse(TribeData.culture(culture).timber()));return BY_LOG.containsKey(wood)?wood:Blocks.OAK_LOG;
    }
    public static void initialize(){
        try(var in=LogTroughs.class.getResourceAsStream("/data/primitive_survival/world/log_troughs.json");var r=new java.io.InputStreamReader(Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)){
            for(var row:JsonParser.parseReader(r).getAsJsonArray()){var j=row.getAsJsonObject();var source=BuiltInRegistries.BLOCK.getValue(Identifier.parse(j.get("source").getAsString()));var id=Identifier.parse(j.get("id").getAsString());var block=Registry.register(BuiltInRegistries.BLOCK,id,new Trough(source,BlockBehaviour.Properties.ofFullCopy(source).mapColor(source.defaultBlockState().getMapColor(null,BlockPos.ZERO)).setId(ResourceKey.create(Registries.BLOCK,id)).noOcclusion()));BY_LOG.put(source,block);Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(block,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()){@Override public void appendHoverText(ItemStack s,TooltipContext c,TooltipDisplay d,java.util.function.Consumer<Component> out,TooltipFlag f){out.accept(Component.translatable("primitive.trough.carve"));}});}
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register((w,chunk,fresh)->{for(var section:chunk.getSections())if(section.maybeHas(s->s.getBlock() instanceof Trough)){PENDING.computeIfAbsent(w,k->java.util.concurrent.ConcurrentHashMap.newKeySet()).add(chunk);break;}});
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server->PENDING.forEach((w,chunks)->{for(var chunk:List.copyOf(chunks)){chunks.remove(chunk);if(w.hasChunk(chunk.getPos().x(),chunk.getPos().z()))normalize(w,chunk);}}));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server->PENDING.clear());
    }
    private static final Map<ServerLevel,Set<net.minecraft.world.level.chunk.LevelChunk>> PENDING=new java.util.concurrent.ConcurrentHashMap<>();
    private static void normalize(ServerLevel w,net.minecraft.world.level.chunk.LevelChunk chunk){
            for(int section=0;section<chunk.getSections().length;section++){
                var data=chunk.getSections()[section];if(!data.maybeHas(s->s.getBlock() instanceof Trough))continue;
                for(int x=0;x<16;x++)for(int y=0;y<16;y++)for(int z=0;z<16;z++)if(data.getBlockState(x,y,z).getBlock() instanceof Trough){
                    var at=new BlockPos(chunk.getPos().getMinBlockX()+x,w.getMinY()+section*16+y,chunk.getPos().getMinBlockZ()+z);var points=group(w,at);boolean complete=true;
                    for(var p:points){var s=w.getBlockState(p);var d=forward(s);if(s.getValue(PART).left()&&!w.hasChunkAt(p.relative(d.getOpposite()))||s.getValue(PART).right()&&!w.hasChunkAt(p.relative(d)))complete=false;}
                    if(complete)for(var p:points){var s=w.getBlockState(p);if(s.getValue(SPAN)!=points.size())w.setBlock(p,s.setValue(SPAN,points.size()),2);}
                }
            }
    }
    private static Direction forward(BlockState s){return s.getValue(AXIS)==Direction.Axis.X?Direction.EAST:Direction.SOUTH;}
    private static boolean compatible(BlockState a,BlockState b){return a.getBlock() instanceof Trough&&b.getBlock() instanceof Trough&&a.getValue(AXIS)==b.getValue(AXIS);}
    private static BlockState state(LevelReader w,BlockPos at,BlockPos oldAt,BlockState old){return at.equals(oldAt)?old:w.hasChunkAt(at)?w.getBlockState(at):Blocks.AIR.defaultBlockState();}
    private static List<BlockPos> group(LevelReader w,BlockPos at,BlockState original){
        var result=new ArrayList<BlockPos>();var direction=forward(original);var first=at;var current=original;
        for(int i=0;i<2&&current.getValue(PART).left();i++){var before=first.relative(direction.getOpposite());var s=state(w,before,at,original);if(!compatible(original,s)||!s.getValue(PART).right())break;first=before;current=s;}
        for(int i=0;i<3;i++){var s=state(w,first,at,original);if(!compatible(original,s))break;result.add(first.immutable());if(!s.getValue(PART).right())break;var next=first.relative(direction);var b=state(w,next,at,original);if(!compatible(s,b)||!b.getValue(PART).left())break;first=next;}
        return result;
    }
    public static List<BlockPos> group(LevelReader w,BlockPos at){var s=w.getBlockState(at);return s.getBlock() instanceof Trough?group(w,at,s):List.of();}
    public static void water(Level w,BlockPos at,int amount){var points=group(w,at);for(var p:points)w.setBlock(p,w.getBlockState(p).setValue(LEVEL,Math.clamp(amount,0,3)).setValue(SPAN,points.size()),3);}
    private static void write(Level w,List<BlockPos> points,int amount){for(int i=0;i<points.size();i++){var p=points.get(i);var s=w.getBlockState(p);if(!(s.getBlock() instanceof Trough))continue;w.setBlock(p,s.setValue(PART,points.size()==1?Part.SINGLE:i==0?Part.LEFT:i==points.size()-1?Part.RIGHT:Part.MIDDLE).setValue(LEVEL,amount).setValue(SPAN,points.size()),3);}}
    private static int available(LevelReader w,BlockPos at,Direction.Axis axis){var s=w.getBlockState(at);if(!(s.getBlock() instanceof Trough))return 0;if(s.getValue(PART)==Part.SINGLE)return 1;return s.getValue(AXIS)==axis&&group(w,at).size()<3?group(w,at).size():0;}
    public static Direction.Axis alignment(LevelReader w,BlockPos at,Direction.Axis preferred){int score=0;var result=preferred;for(var axis:List.of(preferred,preferred==Direction.Axis.X?Direction.Axis.Z:Direction.Axis.X)){var d=axis==Direction.Axis.X?Direction.EAST:Direction.SOUTH;int n=available(w,at.relative(d),axis)+available(w,at.relative(d.getOpposite()),axis);if(n>score){score=n;result=axis;}}return result;}
    private static void alignSingles(Level w,BlockPos at){var d=forward(w.getBlockState(at));for(var side:List.of(d,d.getOpposite())){var p=at.relative(side);var s=w.getBlockState(p);if(s.getBlock() instanceof Trough&&s.getValue(PART)==Part.SINGLE&&s.getValue(AXIS)!=d.getAxis())w.setBlock(p,s.setValue(AXIS,d.getAxis()),3);}}
    private static void join(Level w,BlockPos at){
        var s=w.getBlockState(at);var d=forward(s);var a=w.getBlockState(at.relative(d.getOpposite()));var b=w.getBlockState(at.relative(d));var left=compatible(s,a)?group(w,at.relative(d.getOpposite())):List.<BlockPos>of();var right=compatible(s,b)?group(w,at.relative(d)):List.<BlockPos>of();if(left.contains(at)||right.contains(at))return;
        var all=new ArrayList<BlockPos>();int amount=s.getValue(LEVEL);if(left.size()+1+right.size()<=3){all.addAll(left);if(!left.isEmpty())amount+=a.getValue(LEVEL);all.add(at);all.addAll(right);if(!right.isEmpty())amount+=b.getValue(LEVEL);}else if(left.size()+1<=3){all.addAll(left);if(!left.isEmpty())amount+=a.getValue(LEVEL);all.add(at);}else if(right.size()+1<=3){all.add(at);all.addAll(right);if(!right.isEmpty())amount+=b.getValue(LEVEL);}else return;write(w,all,Math.min(3,amount));
    }
    public static InteractionResult carve(Player player,Level w,InteractionHand hand,BlockHitResult hit){
        var at=hit.getBlockPos();var s=w.getBlockState(at);var target=BY_LOG.get(s.getBlock());var axe=player.getItemInHand(hand);
        if(target==null||!s.hasProperty(RotatedPillarBlock.AXIS)||s.getValue(RotatedPillarBlock.AXIS)==Direction.Axis.Y||!ToolFunctions.of(axe).contains("axe")||!MetalEquipmentValue.weapon(axe))return InteractionResult.PASS;
        if(!w.mayInteract(player,at)||!player.mayUseItemAt(at,hit.getDirection(),axe))return InteractionResult.FAIL;
        var hammer=MolarReputation.hammer(player);if(hammer.isEmpty()){if(player instanceof ServerPlayer p)p.sendOverlayMessage(Component.translatable("primitive.trough.need_hammer"));return InteractionResult.FAIL;}
        if(player instanceof ServerPlayer p){w.setBlock(at,target.defaultBlockState().setValue(AXIS,s.getValue(RotatedPillarBlock.AXIS)),3);if(!p.hasInfiniteMaterials())axe.hurtAndBreak(1,p,hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);MolarReputation.wear(p,hammer);w.playSound(null,at,SoundEvents.WOOD_BREAK,SoundSource.BLOCKS,1,1);}return InteractionResult.SUCCESS;
    }
    public static final class Trough extends Block {
        public final Block source;
        Trough(Block source,Properties properties){super(properties);this.source=source;registerDefaultState(defaultBlockState().setValue(AXIS,Direction.Axis.X).setValue(PART,Part.SINGLE).setValue(LEVEL,0).setValue(SPAN,1));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(AXIS,PART,LEVEL,SPAN);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(AXIS,alignment(c.getLevel(),c.getClickedPos(),c.getHorizontalDirection().getAxis()));}
        @Override protected BlockState rotate(BlockState s,Rotation r){var d=r.rotate(forward(s));var part=s.getValue(PART);if(d.getAxisDirection()==Direction.AxisDirection.NEGATIVE)part=part==Part.LEFT?Part.RIGHT:part==Part.RIGHT?Part.LEFT:part;return s.setValue(AXIS,d.getAxis()).setValue(PART,part);}
        @Override protected BlockState mirror(BlockState s,Mirror m){var d=m.mirror(forward(s));var part=s.getValue(PART);if(d.getAxisDirection()==Direction.AxisDirection.NEGATIVE)part=part==Part.LEFT?Part.RIGHT:part==Part.RIGHT?Part.LEFT:part;return s.setValue(PART,part);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){var shape=Shapes.or(Block.box(0,0,0,16,3,16),Block.box(0,3,0,16,16,2),Block.box(0,3,14,16,16,16));if(!s.getValue(PART).left())shape=Shapes.or(shape,Block.box(0,3,2,2,16,14));if(!s.getValue(PART).right())shape=Shapes.or(shape,Block.box(14,3,2,16,16,14));if(s.getValue(AXIS)==Direction.Axis.X)return shape;var out=new ArrayList<AABB>();shape.forAllBoxes((a,b,d,e,f,g)->out.add(new AABB(d,b,a,g,f,e)));return Shapes.or(Shapes.empty(),out.stream().map(Shapes::create).toArray(VoxelShape[]::new));}
        @Override protected void onPlace(BlockState s,Level w,BlockPos p,BlockState old,boolean moved){if(!w.isClientSide()&&old.getBlock()!=this&&s.getValue(PART)==Part.SINGLE){var axis=alignment(w,p,s.getValue(AXIS));if(axis!=s.getValue(AXIS))w.setBlock(p,s.setValue(AXIS,axis),3);alignSingles(w,p);join(w,p);}}
        @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel w,BlockPos p,boolean moved){var all=group(w,p,s);all.remove(p);if(all.isEmpty())return;var d=forward(s);var pieces=new ArrayList<List<BlockPos>>();for(var point:all){if(pieces.isEmpty()||!pieces.getLast().getLast().relative(d).equals(point))pieces.add(new ArrayList<>());pieces.getLast().add(point);}int amount=s.getValue(LEVEL);for(int i=0;i<pieces.size();i++){int share=i==pieces.size()-1?amount:amount*pieces.get(i).size()/all.size();write(w,pieces.get(i),share);amount-=share;}}
        @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
        @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos p,Direction d){return s.getValue(LEVEL);}
        @Override public void handlePrecipitation(BlockState s,Level w,BlockPos p,Biome.Precipitation rain){if(!w.isClientSide()&&rain==Biome.Precipitation.RAIN&&w.getRandom().nextFloat()<.05F&&s.getValue(LEVEL)<3)water(w,p,s.getValue(LEVEL)+1);}
        @Override protected VoxelShape getEntityInsideCollisionShape(BlockState s,BlockGetter w,BlockPos p,Entity e){return s.getValue(LEVEL)==0?Shapes.empty():Block.box(2,3,2,14,2+s.getValue(LEVEL)*4,14);}
        @Override protected void entityInside(BlockState s,Level w,BlockPos p,Entity e,InsideBlockEffectApplier effects,boolean precise){if(s.getValue(LEVEL)==0)return;if(w instanceof ServerLevel server)effects.runBefore(InsideBlockEffectType.EXTINGUISH,entity->{if(entity.isOnFire()&&entity.mayInteract(server,p))water(w,p,Math.max(0,w.getBlockState(p).getValue(LEVEL)-1));});effects.apply(InsideBlockEffectType.EXTINGUISH);}
        @Override protected InteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos at,Player p,InteractionHand hand,BlockHitResult hit){
            int before=s.getValue(LEVEL),after=before;ItemStack result=ItemStack.EMPTY;SoundEvent sound=SoundEvents.BOTTLE_EMPTY;
            if(PotBrews.pot(held)&&PotBrews.content(held).stage().equals("water")&&before<3){after++;result=new ItemStack(ModItems.FIRED_POT);}
            else if(held.is(ModItems.FIRED_POT)&&before>0){after--;result=PotBrews.create("water");sound=SoundEvents.BOTTLE_FILL;}
            else if(held.is(dev.primitivesurvival.food.Stews.WATER_BOWL)&&before<3){after++;result=new ItemStack(ModItems.FIRED_BOWL);}
            else if(held.is(ModItems.FIRED_BOWL)&&before>0){after--;result=new ItemStack(dev.primitivesurvival.food.Stews.WATER_BOWL);sound=SoundEvents.BOTTLE_FILL;}
            else if(held.is(Items.WATER_BUCKET)&&before<3){after=3;result=new ItemStack(Items.BUCKET);sound=SoundEvents.BUCKET_EMPTY;}
            else if(held.is(Items.BUCKET)&&before==3){after=0;result=new ItemStack(Items.WATER_BUCKET);sound=SoundEvents.BUCKET_FILL;}
            else if(held.is(Items.POTION)&&held.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,net.minecraft.world.item.alchemy.PotionContents.EMPTY).is(net.minecraft.world.item.alchemy.Potions.WATER)&&before<3){after++;result=new ItemStack(Items.GLASS_BOTTLE);}
            else if(held.is(Items.GLASS_BOTTLE)&&before>0){after--;result=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.WATER);sound=SoundEvents.BOTTLE_FILL;}
            if(result.isEmpty())return InteractionResult.PASS;if(p.isSpectator()||!w.mayInteract(p,at)||!p.mayUseItemAt(at,hit.getDirection(),held))return InteractionResult.FAIL;if(!w.isClientSide()){water(w,at,after);p.setItemInHand(hand,ItemUtils.createFilledResult(held,p,result));w.playSound(null,at,sound,SoundSource.BLOCKS,1,1);}return InteractionResult.SUCCESS;
        }
    }
}
