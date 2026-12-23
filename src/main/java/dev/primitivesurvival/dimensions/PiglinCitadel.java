package dev.primitivesurvival.dimensions;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

import static java.lang.Math.*;
import static net.minecraft.world.level.block.Blocks.*;

/** One serialized, chunk-clipped plan. All four gates, towers and stairs share the same datums. */
public final class PiglinCitadel extends StructurePiece {
    private static final StructurePieceType TYPE=(context,tag)->new PiglinCitadel(tag);
    private static final BlockState BRICK=POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState RAW=BLACKSTONE.defaultBlockState();
    private static final BlockState TRIM=POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState CARVED=CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState GOLD=GILDED_BLACKSTONE.defaultBlockState();
    private static final BlockState MAGMA=MAGMA_BLOCK.defaultBlockState();
    static final int RADIUS=32;
    static final int HEIGHT=28;

    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE,Identifier.parse("primitive_survival:piglin_citadel"),TYPE);
    }

    public static Structure.GenerationStub start(Structure.GenerationContext context) {
        // Keep the native bastion start biome and location. Prefer a natural cavern above the lava sea.
        var origin=context.chunkPos().getMiddleBlockPosition(33);
        int[] score=new int[81];
        for(int x=-20;x<=20;x+=20) for(int z=-20;z<=20;z+=20) {
            var column=context.chunkGenerator().getBaseColumn(origin.getX()+x,origin.getZ()+z,
                context.heightAccessor(),context.randomState());
            for(int y=35;y<=80;y++) {
                if(column.getBlock(y-1).isSolidRender()) score[y]+=3;
                for(int h=1;h<=24;h++) if(column.getBlock(y+h).isAir()) score[y]++;
            }
        }
        int floor=35;
        for(int y=36;y<=80;y++) if(score[y]>score[floor]) floor=y;
        var base=origin.atY(floor);
        return new Structure.GenerationStub(origin,builder->builder.addPiece(new PiglinCitadel(base)));
    }

    private PiglinCitadel(BlockPos base) {
        super(TYPE,0,new BoundingBox(base.getX()-RADIUS,base.getY()-3,base.getZ()-RADIUS,
            base.getX()+RADIUS,base.getY()+HEIGHT,base.getZ()+RADIUS));
    }
    private PiglinCitadel(CompoundTag tag) { super(TYPE,tag); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag) {}
    public BlockPos base() { return boundingBox.getCenter().atY(boundingBox.minY()+3); }

    private static BlockState stair(Direction direction) {
        return POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,direction);
    }
    private static boolean arch(int lateral,int y) {
        return lateral<=2 && y<=5-max(0,lateral-1);
    }

    // Four square towers. The upper gallery opens on both adjoining wall walks.
    private static BlockState tower(int u,int y,int v,int side) {
        int edge=max(abs(u),abs(v)), t=min(abs(u),abs(v));
        if(y>17) return null;
        if(y==16 || y==17) return edge==5 && (y==16 || t%2==1) ? (t==5 ? CARVED : BRICK) : null;
        // The lower stairwell belongs outside the through lanes (u,v = -1,0).
        // Its old ceiling doubled as the main walk and caught the player's trailing edge.
        boolean lower=(u==2 || u==3) && v>=-4 && v<=3;
        boolean upper=(u==-3 || u==-2) && v>=-3 && v<=3;
        if(lower && y==v+5) return stair(side>0?Direction.SOUTH:Direction.NORTH);
        if(upper && y==12-v) return stair(side>0?Direction.NORTH:Direction.SOUTH);
        if(lower && y==v+4 || upper && y==11-v) return BRICK;
        if(y==15 && !(upper && v<=1)) return TRIM;
        if(y==8 && !(lower && v>=-1)) return BRICK;
        if(edge<5) return null;
        // A recessed approach links the courtyard doorway to both lanes of the first flight.
        if(v==-5 && u>=-3 && u<=3 && y<=4) return null;
        if((u==-5 || v==-5) && t<=1 && (y<=4 || y>=9 && y<=12)) return null;
        if(t==4 && (y==3 || y==11)) return MAGMA;
        if(y==7 || y==14 || y==15) return TRIM;
        if(t==5) return y==5 || y==12 ? CARVED : RAW;
        if(t==2 && (y==3 || y==4 || y==11 || y==12)) return null;
        return t==0 ? TRIM : BRICK;
    }

    private static BlockState curtain(int d,int t,int y) {
        // Raised gate with a projecting snout and two inset eyes.
        if(t<=5 && d>=20 && d<=26) {
            // Carry the walk straight across the gate, with a parapet on each edge.
            if(y>=8 && d>=21 && d<=23) return y==8 ? TRIM : null;
            if(y>=9 && (d==20 || d==24)) return y==9 || y==10 && t%2==0 ? BRICK : null;
            if(y>12) return null;
            if(y>=11) return (d==20 || d==26 || t==5) && (y==11 || (t+d)%2==1) ? BRICK : null;
            if(y==10) return TRIM;
            if(d==26 && t<5 && y<10) {
                if(t<=2 && (y==6 || y==7)) return t==1 && y==6 ? RAW : TRIM;
                if(t==3 && y==8) return GOLD;
                if(t>=2 && y==9) return CARVED;
                return null;
            }
            if(y<=5 && (arch(t,y) || d>=21 && d<=23)) return null;
            if(y==3 && t==4 && (d==20 || d==25)) return MAGMA;
            if(t==5 || y==8) return TRIM;
            return BRICK;
        }
        if(d==25 && (t%5==0 || t==16) && y<=8) return y==6 ? CARVED : RAW;
        if(d<20 || d>24) return null;
        if(y==8) return TRIM;
        if(y>=9) {
            if(d!=24 && d!=20) return null;
            if(y==9 && t%5==0) return MAGMA;
            return y==9 || y==10 && (t%2==0 || t%5==0) ? BRICK : null;
        }
        if(d>=21 && d<=23) return y==7 ? (d==22 && t%4==0 ? MAGMA : TRIM) : null;
        if(d==20 && (t%5!=0 || t==10) && y<=5) return null;
        if(d==24 && t%5==2 && y>=3 && y<=4) return null;
        return t%5==0 || y==7 ? TRIM : BRICK;
    }

    private static BlockState keep(int x,int y,int z,int d,int t) {
        // Two switchback flights join the audience hall, treasury and roof.
        if(d<10) {
            if(y<=3 && d<=3-y) return GOLD_BLOCK.defaultBlockState();
            boolean lower=(abs(x)==6 || abs(x)==7) && z>=-4 && z<=3;
            boolean upper=(abs(x)==8 || abs(x)==9) && z>=-4 && z<=3;
            if(lower && y==z+5) return stair(Direction.SOUTH);
            if(upper && y==12-z) return stair(Direction.NORTH);
            if(lower && y==z+4 || upper && y==11-z) return BRICK;
            // Leave four full air blocks over the high half of each tread, including the
            // last step under each floor. The next rise starts before the player clears it.
            if(y==8 && !(lower && z>=-1)) return BRICK;
            if(y==16 && !(upper && z<=0)) return TRIM;
            if(d==5 && t==5 && y<16) return y%8==3 ? MAGMA : y%8==6 ? CARVED : RAW;
            if(y>=18 && y<=23 && d==7 && t==7) return RAW;
            if(y==17 && d==7 && t==7) return CARVED;
            if(y>=24 && y<=27 && d<=8-(y-24)*2) return y%2==0 ? TRIM : BRICK;
            return null;
        }
        if(y>=17) {
            if(y==17 && t==8) return MAGMA;
            return y==17 || y==18 && t%2==0 ? (t==10 ? CARVED : BRICK) : null;
        }
        if(arch(t,y)) return null;
        if(t==10 || t==4) return y==7 || y==15 ? CARVED : RAW;
        if(y==8 || y==16 || y==7 || y==15) return TRIM;
        if(t==7 && (y>=3 && y<=5 || y>=11 && y<=13)) return null;
        if(y>=10 && y<=14 && t==abs(y-12)) return t==0 ? GOLD : CARVED;
        return BRICK;
    }

    static boolean farm(int x,int z) {
        return abs(x)>=9 && abs(x)<=11 && abs(z)>=13 && abs(z)<=17;
    }

    /** Local building coordinates, with the courtyard at y=0. Null denotes intentional air. */
    public static BlockState masonry(int x,int y,int z) {
        int a=abs(x), b=abs(z), d=max(a,b), t=min(a,b);
        boolean corner=t>=17 && d<=27;
        // Four recessed soul-sand beds with a flush rim and corner posts beside the paths.
        if(a>=8 && a<=12 && b>=12 && b<=18) {
            if(y==0)return farm(x,z) ? SOUL_SAND.defaultBlockState() : TRIM;
            if(y==1 && farm(x,z))return NETHER_WART.defaultBlockState()
                .setValue(net.minecraft.world.level.block.NetherWartBlock.AGE,(a+2*b)%4);
            if(y==1 && (a==8 || a==12) && (b==12 || b==18))return CARVED;
        }
        if(y<=0) {
            if(d==27 && t==4) return TRIM;
            if(y==0 && (a==19 || a==20) && b==18) return BRICK;
            if(d>24 && !corner && !(t<=5 && d<=26) && !(t<=3 || d==25 && t%5==0)) return null;
            if(y<0) return y==-1 ? TRIM : RAW;
            return t==3 || d==19 || d==11 || t==0 ? TRIM : BRICK;
        }
        if(corner) return tower(a-22,y,b-22,z);
        if(d<=10) return keep(x,y,z,d,t);
        if(d>=20 && d<=26) return curtain(d,t,y);
        if(d==27 && t==4) return y==1 ? SOUL_SAND.defaultBlockState() : y==2 ? SOUL_FIRE.defaultBlockState() : null;
        if(d>26 && t==3 && y==1) return d%4==0 ? MAGMA : BRICK;
        if(d==11 && (t==4 || t==8) && y<=16) return y%8==3 ? MAGMA : y%8==7 ? CARVED : RAW;
        if(d==11 && y==7 && t<4) return TRIM;
        return null;
    }

    @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
            RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos reference) {
        var base=base();
        CitadelSite.mark(level.getChunk(chunk.x(),chunk.z()),base);
        var pos=new BlockPos.MutableBlockPos();
        for(int wx=max(clip.minX(),boundingBox.minX());wx<=min(clip.maxX(),boundingBox.maxX());wx++)
            for(int wz=max(clip.minZ(),boundingBox.minZ());wz<=min(clip.maxZ(),boundingBox.maxZ());wz++) {
                int x=wx-base.getX(),z=wz-base.getZ();
                boolean footprint=masonry(x,0,z)!=null;
                // Close exposed lava pockets in the natural ceiling before clearing the courtyard.
                for(int y=base.getY()+HEIGHT+2;y<=min(127,level.getMaxY());y++) {
                    pos.set(wx,y,wz);
                    if(level.getBlockState(pos).is(LAVA)) level.setBlock(pos,NETHERRACK.defaultBlockState(),2);
                }
                // Seat the perimeter and intermediate piers on actual terrain, including over lava.
                if(footprint && (abs(x)%8<=1 || abs(z)%8<=1 || abs(x)>=23 || abs(z)>=23)) {
                    for(int y=base.getY()-4;y>level.getMinY()+1;y--) {
                        pos.set(wx,y,wz);
                        if(level.getBlockState(pos).isSolidRender()) break;
                        level.setBlock(pos,RAW,2);
                    }
                }
                for(int y=footprint ? -3 : 1;y<=HEIGHT+1;y++) {
                    pos.set(wx,base.getY()+y,wz);
                    var block=masonry(x,y,z);
                    if(block!=null) level.setBlock(pos,block,2);
                    else if(!level.isEmptyBlock(pos)) level.setBlock(pos,AIR.defaultBlockState(),2);
                }
            }
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            createChest(level,clip,random,base.offset(22*sx,1,22*sz),
                sx==sz ? BuiltInLootTables.BASTION_BRIDGE : BuiltInLootTables.BASTION_HOGLIN_STABLE,null);
            sentry(level,clip,base.offset(sx*22,9,sz*22),false);
            sentry(level,clip,base.offset(sx*14,1,sz*7),false);
            sentry(level,clip,base.offset(sx*7,1,sz*15),false);
            sentry(level,clip,base.offset(sx*22,9,sz*12),false);
            sentry(level,clip,base.offset(sx*12,9,sz*22),false);
        }
        for(int side:new int[]{-1,1}) {
            createChest(level,clip,random,base.offset(0,9,side*7),
                side>0 ? BuiltInLootTables.BASTION_TREASURE : BuiltInLootTables.BASTION_OTHER,null);
            sentry(level,clip,base.offset(4*side,1,0),true);
            sentry(level,clip,base.offset(0,9,4*side),true);
        }
    }

    private static void sentry(WorldGenLevel level,BoundingBox clip,BlockPos pos,boolean brute) {
        if(!clip.isInside(pos)) return;
        Mob mob=(brute ? EntityTypes.PIGLIN_BRUTE : EntityTypes.PIGLIN).create(level.getLevel(),EntitySpawnReason.STRUCTURE);
        if(mob==null) return;
        mob.setPos(Vec3.atBottomCenterOf(pos));
        mob.setBaby(false);
        mob.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),EntitySpawnReason.STRUCTURE,null);
        if(!brute && mob.getMainHandItem().isEmpty())
            mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new net.minecraft.world.item.ItemStack(dev.primitivesurvival.combat.MetalWeapons.goldSword()));
        mob.setHomeTo(pos,8);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
    }
}
