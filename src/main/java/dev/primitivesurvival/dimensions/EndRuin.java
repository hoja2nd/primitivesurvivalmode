package dev.primitivesurvival.dimensions;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import static net.minecraft.world.level.block.Blocks.*;

/** A broken ring of masonry embedded in undisturbed rock around a single dormant frame. */
public final class EndRuin extends StructurePiece {
    private static final StructurePieceType TYPE=(context,tag)->new EndRuin(tag);
    private final long erosion;
    public static void register(){
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE,Identifier.parse("primitive_survival:end_ruin"),TYPE);
    }
    public static void generate(StructurePiecesBuilder pieces,Structure.GenerationContext context){
        var chunk=context.chunkPos();
        var random=context.random();
        random.setLargeFeatureSeed(context.seed(),chunk.x(),chunk.z());
        pieces.addPiece(new EndRuin(chunk.getMiddleBlockPosition(0),random.nextLong()));
        var generator=context.chunkGenerator();
        pieces.moveBelowSeaLevel(generator.getSeaLevel(),generator.getMinY(),random,10);
    }
    private EndRuin(BlockPos p,long seed){
        super(TYPE,0,new BoundingBox(p.getX()-7,-3,p.getZ()-7,p.getX()+7,6,p.getZ()+7));
        erosion=seed;
    }
    private EndRuin(CompoundTag tag){
        super(TYPE,tag);
        erosion=tag.getLongOr("Erosion",0L);
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){
        tag.putLong("Erosion",erosion);
    }
    public BlockPos center(){return boundingBox.getCenter().atY(boundingBox.minY()+3);}

    private static BlockState masonry(RandomSource r){
        return switch(r.nextInt(12)){
            case 0,1 -> MOSSY_STONE_BRICKS.defaultBlockState();
            case 2 -> STONE_BRICKS.defaultBlockState();
            default -> CRACKED_STONE_BRICKS.defaultBlockState();
        };
    }
    private static BlockState frame(int x,int z){
        Direction inward=x==-2?Direction.EAST:x==2?Direction.WEST:z==-2?Direction.SOUTH:Direction.NORTH;
        return END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING,inward)
            .setValue(EndPortalFrameBlock.HAS_EYE,false);
    }
    @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,
            RandomSource ignored,BoundingBox clip,ChunkPos chunk,BlockPos reference){
        var base=center();
        var r=RandomSource.create(erosion);
        double angle=r.nextDouble()*Math.PI*2;
        // Vary erosion by sector. Leave gaps between surviving buttresses and a buried outer fringe.
        for(int z=-7;z<=7;z++)for(int x=-7;x<=7;x++){
            int ax=Math.abs(x),az=Math.abs(z);
            double theta=Math.atan2(z,x)+angle;
            double radius=Math.hypot(x,z);
            double edge=5.5+0.75*Math.cos(theta*3)+0.45*Math.sin(theta*5)+r.nextDouble()*.8;
            if(radius>edge+.75)continue;
            boolean inner=Math.max(ax,az)<=2;
            boolean rim=inner&&Math.max(ax,az)==2&&Math.min(ax,az)<2;
            boolean pillar=ax==3&&az==3;
            boolean wall=(ax==4&&az<4||az==4&&ax<4)&&Math.sin(theta*3)>-.32;
            // One side has slumped into the rock. Opposite corners no longer form a room.
            double intact=Math.cos(theta);
            int height=pillar?(intact>0?3+r.nextInt(3):r.nextInt(2)):wall?1+r.nextInt(3):0;
            if(!inner&&height==0&&radius>3.4&&r.nextInt(4)==0)height=1;
            int ceiling=(int)Math.floor(5.8-radius*.49+r.nextDouble()*1.3);
            if(radius>edge-.45)height=Math.min(height,1);
            // The frame sits directly on two full floor blocks. Where a cavern cuts under
            // the floor, carry each of the twelve supports down to the existing terrain.
            int foundation=inner?2:1+r.nextInt(3);
            if(rim)fillColumnDown(level,CRACKED_STONE_BRICKS.defaultBlockState(),
                base.getX()+x,base.getY()-foundation-1,base.getZ()+z,clip);
            boolean buried=radius>edge-.45&&r.nextBoolean();
            for(int y=-foundation;y<=Math.max(height-1,ceiling);y++){
                BlockState state;
                if(y==0&&rim)state=frame(x,z);
                else if(y<height){
                    if(buried&&y>=-1)continue;
                    state=pillar&&y==1?CHISELED_STONE_BRICKS.defaultBlockState():masonry(r);
                    if(y==0&&height==1&&!inner&&r.nextBoolean())state=STONE_BRICK_SLAB.defaultBlockState();
                    if(y==-1&&!inner&&intact<0&&r.nextBoolean()){
                        var rock=level.getBlockState(base.offset(x,y,z));
                        if(rock.is(STONE)||rock.is(DEEPSLATE))state=rock;
                    }
                }else{
                    if(radius>edge-.75)continue;
                    state=CAVE_AIR;
                }
                var pos=base.offset(x,y,z);
                if(!clip.isInside(pos))continue;
                // Close wet seams along the edge without draining adjacent natural aquifers.
                if(state.isAir()&&(y==ceiling||!inner&&radius>edge-1.9)){
                    for(var side:Direction.values())if(!level.getFluidState(pos.relative(side)).isEmpty()){
                        state=CRACKED_STONE_BRICKS.defaultBlockState();
                        break;
                    }
                }
                level.setBlock(pos,state,2);
            }
        }
    }
}
