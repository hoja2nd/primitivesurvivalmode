package dev.primitivesurvival.tribes;

import com.mojang.serialization.MapCodec;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.chunk.ChunkGenerator;

/** One candidate per jittered region, no loaded-chunk scan and no modification of terrain noise. */
public final class BetaCampFeature implements Feature {
    public static final MapCodec<BetaCampFeature> CODEC=MapCodec.unit(new BetaCampFeature());
    @Override public MapCodec<? extends Feature> codec(){return CODEC;}
    public static long cellSeed(long seed,int x,int z){return seed^Mth.getSeed(new BlockPos(x,97,z))^0x51A7C0A2B9L;}
    public static boolean candidate(long seed,int cx,int cz){int spacing=TribeData.get().spacing(),rx=Math.floorDiv(cx,spacing),rz=Math.floorDiv(cz,spacing);var r=RandomSource.create(cellSeed(seed,rx,rz));int margin=spacing/4;return cx==rx*spacing+margin+r.nextInt(spacing-2*margin)&&cz==rz*spacing+margin+r.nextInt(spacing-2*margin);}
    public static String culture(String biome,long seed,int cx,int cz){
        if(Math.floorMod(cellSeed(seed,cx,cz),5)==0)return "neanderthal";
        if(biome.contains("desert")||biome.contains("badlands"))return "arid";
        if(biome.contains("savanna")||biome.contains("plains")||biome.contains("meadow"))return "steppe";
        if(biome.contains("river")||biome.contains("beach"))return "river";
        return (cellSeed(seed,cx,cz)&3)==1?"river":"woodland";
    }
    @Override public boolean place(WorldGenLevel world,ChunkGenerator generator,RandomSource random,BlockPos origin){
        return false; // Parsing/legacy fixture helper retained; natural generation uses CampStructure.
    }
    /** Also used by focused generation tests; normal worldgen must first pass the region filter. */
    public static boolean placeCamp(WorldGenLevel world,BlockPos horizontal,String culture,RandomSource random){
        int x=horizontal.getX(),z=horizontal.getZ(),min=Integer.MAX_VALUE,max=Integer.MIN_VALUE,turns=Math.floorMod(TribeData.CULTURES.indexOf(culture),4);
        for(int dx=-6;dx<=6;dx++)for(int dz=-4;dz<=4;dz++){
            var column=relative(horizontal,dx,0,dz,turns);int y=world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column.getX(),column.getZ());min=Math.min(min,y);max=Math.max(max,y);if(max-min>2)return false;
            var base=new BlockPos(column.getX(),y-1,column.getZ());var ground=world.getBlockState(base);
            if(!ground.getFluidState().isEmpty()||!ground.isFaceSturdy(world,base,Direction.UP)||ground.is(net.minecraft.tags.BlockTags.LEAVES)||!ground.is(net.minecraft.tags.BlockTags.DIRT)&&!ground.is(Blocks.GRASS_BLOCK)&&!ground.is(Blocks.PODZOL)&&!ground.is(Blocks.SAND)&&!ground.is(Blocks.RED_SAND))return false;
        }
        if(max+5>world.getMaxY())return false;
        var center=new BlockPos(x,max,z);
        for(int dx=-6;dx<=6;dx++)for(int dz=-4;dz<=4;dz++)for(int dy=0;dy<5;dy++){
            var s=world.getBlockState(relative(center,dx,dy,dz,turns));if(!s.isAir()&&(!s.canBeReplaced()||!s.getFluidState().isEmpty()))return false;
        }
        var c=TribeData.culture(culture);Block log=block(c.timber()),wall=block(c.wall()),roof=block(c.roof());
        // Two small shelters, with foundations following the existing surface, leave open walkways.
        for(int side:new int[]{-1,1}){
            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
                var at=relative(center,side*4+dx,-1,dz,turns);
                int ground=world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,at.getX(),at.getZ());
                for(int y=ground;y<=max-1;y++)world.setBlock(new BlockPos(at.getX(),y,at.getZ()),wall.defaultBlockState(),2);
                for(int dy=0;dy<3;dy++){
                    boolean edge=Math.abs(dx)==2||dz==-2;
                    if(edge&&!(dx==-side*2&&dz==0&&dy<2))world.setBlock(at.above(dy+1),(Math.abs(dx)==2&&Math.abs(dz)==2?log:wall).defaultBlockState(),2);
                }
                int height=culture.equals("steppe")?3-Math.abs(dx)/2:3;
                world.setBlock(at.above(height+1),roof.defaultBlockState(),2);
            }
        }
        var fire=relative(center,0,0,3,turns);for(var foot:List.of(center,fire)){int ground=world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,foot.getX(),foot.getZ());for(int y=ground;y<max;y++)world.setBlock(new BlockPos(foot.getX(),y,foot.getZ()),wall.defaultBlockState(),2);}
        world.setBlock(fire,Blocks.CAMPFIRE.defaultBlockState(),2);
        if(culture.equals("river"))for(int dz=-3;dz<=2;dz++)world.setBlock(relative(center,0,-1,dz,turns),wall.defaultBlockState(),2);
        if(culture.equals("steppe"))world.setBlock(relative(center,1,0,3,turns),Blocks.HAY_BLOCK.defaultBlockState(),2);
        if(culture.equals("arid"))world.setBlock(relative(center,1,0,3,turns),Blocks.CUT_SANDSTONE.defaultBlockState(),2);
        world.setBlock(center,CampStandard.BLOCK.defaultBlockState().setValue(CampStandard.CULTURE,TribeData.CULTURES.indexOf(culture)),2);
        UUID id=UUID.nameUUIDFromBytes((world.getSeed()+":"+world.getLevel().dimension().identifier()+":"+x+":"+z).getBytes(StandardCharsets.UTF_8));
        if(world.getBlockEntity(center) instanceof CampStandard.Marker marker)marker.configure(id,culture);
        for(int i=0;i<4;i++){
            var type=Tribes.TYPES.get(culture.equals("neanderthal")?"neanderthal":"tribesman");var npc=type.create(world.getLevel(),EntitySpawnReason.STRUCTURE);if(npc==null)continue;
            npc.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(relative(center,i%2==0?-1:1,0,-3+i/2*2,turns)));npc.configure(id,culture,center,i%3==0);world.addFreshEntity(npc);
        }
        return true;
    }
    private static BlockPos relative(BlockPos center,int x,int y,int z,int turns){return switch(turns){case 1->center.offset(-z,y,x);case 2->center.offset(-x,y,-z);case 3->center.offset(z,y,-x);default->center.offset(x,y,z);};}
    private static Block block(String id){return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));}
}
