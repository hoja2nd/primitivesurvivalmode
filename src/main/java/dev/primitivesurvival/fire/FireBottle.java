package dev.primitivesurvival.fire;

import dev.primitivesurvival.world.SurfaceCoverBlock;
import dev.primitivesurvival.world.SurfaceResources;
import dev.primitivesurvival.world.TreeFire;
import java.util.ArrayList;
import net.minecraft.core.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.*;

public final class FireBottle extends ThrownBottle {
    public static Item BOTTLE,LIT;
    public static EntityType<FireBottle> TYPE;
    private static final DustParticleOptions SPARK = new DustParticleOptions(0xff6a00,1.25F);

    public static void initialize() {
        BottleWallFire.initialize();
        var id=Identifier.parse("primitive_survival:fire_bottle");
        BOTTLE=register(id,new Item.Properties(),false,()->LIT,FireBottle::new);
        LIT=register(Identifier.parse("primitive_survival:lit_fire_bottle"),new Item.Properties(),true,()->BOTTLE,FireBottle::new);
        TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.<FireBottle>of(
            FireBottle::new,MobCategory.MISC).sized(.25F,.25F).clientTrackingRange(6).updateInterval(2)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
    }

    public FireBottle(EntityType<? extends FireBottle> type,Level level) {super(type,level);}
    public FireBottle(ServerLevel level,LivingEntity owner,ItemStack stack) {super(TYPE,owner,level,stack);}
    @Override protected Item getDefaultItem(){return BOTTLE;}
    @Override protected Item litItem(){return LIT;}

    @Override protected boolean onLitHit(ServerLevel world,HitResult hit,Player player) {
        BlockPos center;
        Direction face=Direction.UP;
        if (hit instanceof BlockHitResult block) {
            if (!world.mayInteract(player,block.getBlockPos())) return false;
            face=block.getDirection();
            var struck=block.getBlockPos();
            if (removable(world.getBlockState(struck)) && face!=Direction.DOWN) {
                center=struck;
                face=Direction.UP;
            } else center=struck.relative(face);
        } else if (hit instanceof EntityHitResult entity) {
            var target=entity.getEntity();
            if (target instanceof Player other && !player.canHarmPlayer(other)) return false;
            center=target.blockPosition();
        } else return false;
        if (!world.mayInteract(player,center) || !world.getFluidState(center).isEmpty()) return false;
        boolean soul=SoulFireBlock.canSurviveOnBlock(world.getBlockState(center.relative(face.getOpposite()))) && !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(world);
        boolean ignited=false;
        if (hit instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity target
                && !target.fireImmune() && !target.isInWaterOrRain()) {
            boolean wasBurning=target.isOnFire();
            target.igniteForSeconds(4);
            ignited=!wasBurning && target.isOnFire();
        }
        var at=hit.getLocation();
        var cells=footprint(world,center,face,at,player);
        if (!cells.isEmpty() || ignited)
            world.sendParticles(soul ? ParticleTypes.SOUL_FIRE_FLAME : SPARK,at.x,at.y,at.z,24,.35,.3,.35,.04);
        // Draw without replacement. Only the positions vary, never the requested count.
        int placed=0;
        while (placed<9 && !cells.isEmpty()) {
            var cell=cells.remove(draw(cells,at,world.getRandom()));
            var pos=cell.pos();
            if (world.getBlockState(pos)!=cell.original() || !world.setBlockAndUpdate(pos,cell.state())) continue;
            if (SurfaceCoverBlock.burning(cell.state()))
                world.scheduleTick(pos,cell.state().getBlock(),SurfaceCoverBlock.BURN_TICKS);
            placed++;
            world.sendParticles(cell.soul() ? ParticleTypes.SOUL_FIRE_FLAME : SPARK,
                pos.getX()+.5,pos.getY()+.4,pos.getZ()+.5,5,.2,.25,.2,.02);
        }
        return ignited || placed>0;
    }

    private record Cell(BlockPos pos,BlockState original,BlockState state,boolean soul) {
        double weight(Vec3 impact) {
            return 1.0/(.5+Vec3.atCenterOf(pos).distanceToSqr(impact));
        }
    }

    private static int draw(ArrayList<Cell> cells,Vec3 impact,net.minecraft.util.RandomSource random) {
        double sum=0;
        for(var cell:cells)sum+=cell.weight(impact);
        double roll=random.nextDouble()*sum;
        for(int i=0;i<cells.size()-1;i++)if((roll-=cells.get(i).weight(impact))<0)return i;
        return cells.size()-1;
    }

    private static ArrayList<Cell> footprint(ServerLevel world,BlockPos center,Direction face,Vec3 at,Player player) {
        boolean wall=face.getAxis().isHorizontal();
        var horizontal=face.getAxis()==Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        var vertical=wall ? Direction.UP : Direction.SOUTH;
        var offset=at.subtract(Vec3.atCenterOf(center));
        int left=offset.dot(horizontal.getUnitVec3())<0 ? -2 : -1;
        int bottom=offset.dot(vertical.getUnitVec3())<0 ? -2 : -1;
        var best=new ArrayList<Cell>();
        // Prefer the nearest 4x4. Slide it along an edge only if fewer than nine cells fit.
        var checked=new boolean[7][7];
        var cache=new Cell[7][7];
        for(int distance=0;distance<=4;distance++) for(int u=-3;u<=0;u++) for(int v=-3;v<=0;v++) {
            if(Math.abs(u-left)+Math.abs(v-bottom)!=distance) continue;
            var cells=new ArrayList<Cell>(16);
            for(int x=u;x<u+4;x++) for(int y=v;y<v+4;y++) {
                if(!checked[x+3][y+3]) {
                    var pos=center.relative(horizontal,x).relative(vertical,y);
                    cache[x+3][y+3]=candidate(world,center,pos,face,player);
                    checked[x+3][y+3]=true;
                }
                var cell=cache[x+3][y+3];
                if(cell!=null) cells.add(cell);
            }
            if(cells.size()>=9) return cells;
            if(cells.size()>best.size()) best=cells;
        }
        return best;
    }

    private static boolean removable(BlockState state) {
        return state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)
            || state.is(SurfaceResources.DRY_PLANT) || state.is(Blocks.SHORT_DRY_GRASS)
            || state.is(Blocks.TALL_DRY_GRASS) || state.is(Blocks.DEAD_BUSH);
    }

    private static Cell candidate(ServerLevel world,BlockPos center,BlockPos pos,Direction face,Player player) {
        if (!world.hasChunkAt(pos)) return null;
        boolean wall=face.getAxis().isHorizontal();
        if (!wall && world.isEmptyBlock(pos)) {
            var lower=world.getBlockState(pos.below());
            if (lower.isAir() || removable(lower) || lower.getBlock() instanceof SurfaceCoverBlock) pos=pos.below();
        }
        // A rising staircase has its next tread one block above the impact support.
        if (face==Direction.UP && world.getBlockState(pos).getBlock() instanceof StairBlock
                && TreeFire.canIgnite(world.getBlockState(pos))) pos=pos.above();
        var original=world.getBlockState(pos);
        boolean covered=original.getBlock() instanceof SurfaceCoverBlock && !removable(original);
        if (!original.getFluidState().isEmpty() || SurfaceCoverBlock.burning(original)
                || !(original.isAir() || covered || removable(original))) return null;
        var base=wall ? pos.relative(face.getOpposite()) : pos.below();
        var support=world.getBlockState(base);
        boolean soul=SoulFireBlock.canSurviveOnBlock(support) && !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(world);
        // Partial wood faces (stairs, slabs and troughs) support fire by flammability.
        if (!support.getFluidState().isEmpty() || !soul && !support.isFaceSturdy(world,base,wall?face:Direction.UP)
                && !TreeFire.canIgnite(support)) return null;
        if (!world.mayInteract(player,pos) || !world.mayInteract(player,base)) return null;
        if (!pos.equals(center) && world.clip(new ClipContext(Vec3.atCenterOf(center),Vec3.atCenterOf(pos),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player) {
            @Override public net.minecraft.world.phys.shapes.VoxelShape getBlockShape(BlockState state,BlockGetter level,BlockPos at) {
                return removable(state) ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getBlockShape(state,level,at);
            }
        }).getType()!=HitResult.Type.MISS) return null;
        var state=covered ? original.setValue(SurfaceCoverBlock.FLAME,soul ? 2 : 1)
            : wall ? BottleWallFire.attached(face.getOpposite(),soul) : BaseFireBlock.getState(world,pos);
        return new Cell(pos,original,state,soul);
    }
}
