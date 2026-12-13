package dev.primitivesurvival.metallurgy;

import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;

/** Shared local geometry and a small synchronized animation snapshot, never a fluid simulation. */
public record DistillationView(boolean bottle,int progress,int duration,int color,boolean running,int rate){
    public static final BooleanProperty BOTTLE=BooleanProperty.create("bottle");
    public static final int SPIRIT=0xFFDCE8E3,MERCURY=0xFFAAB5BC;
    public static final DistillationView EMPTY=new DistillationView(false,0,1,SPIRIT,false,1);
    /** Each native drop's flight ends at the next collected-drop boundary. */
    public int drops(){return Math.min(12,Math.max(1,duration/6));}
    public int collected(float work){return Math.clamp((int)Math.floor(work*drops()/duration),0,drops());}
    public float fill(float work){return (float)collected(work)/drops();}
    public float nextImpact(float work){return (float)(collected(work)+1)*duration/drops();}
    public static int turns(Direction direction){return switch(direction){case EAST->1;case SOUTH->2;case WEST->3;default->0;};}
    public static Vec3 point(BlockPos pos,Direction facing,double x,double y,double z){for(int i=0;i<turns(facing);i++){double old=x;x=1-z;z=old;}return new Vec3(pos.getX()+x,pos.getY()+y,pos.getZ()+z);}
    public static VoxelShape rotate(VoxelShape shape,Direction facing){
        var out=new VoxelShape[]{Shapes.empty()};shape.forAllBoxes((x0,y0,z0,x1,y1,z1)->{for(int i=0;i<turns(facing);i++){double a=x0,b=x1;x0=1-z1;x1=1-z0;z0=a;z1=b;}out[0]=Shapes.or(out[0],Shapes.box(x0,y0,z0,x1,y1,z1));});return out[0];
    }
    public static void smoke(Level level,BlockPos pos,BlockState state){
        if(!level.getBlockState(pos.below()).getValueOrElse(BlockStateProperties.LIT,false))return;
        var at=point(pos,state.getValue(BlockStateProperties.HORIZONTAL_FACING),5.0/16,1.02,8.0/16);
        level.addParticle(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,at.x,at.y,at.z,0,.035,0);
    }
    public int stamp(){return java.util.Objects.hash(bottle,progress/5,duration,color,running,rate);}
    public void save(net.minecraft.world.level.storage.ValueOutput out){out.putBoolean("ViewBottle",bottle);out.putInt("ViewProgress",progress);out.putInt("ViewDuration",duration);out.putInt("ViewColor",color);out.putBoolean("ViewRunning",running);out.putInt("ViewRate",rate);}
    public static DistillationView load(net.minecraft.world.level.storage.ValueInput in){return new DistillationView(in.getBooleanOr("ViewBottle",false),in.getIntOr("ViewProgress",0),Math.max(1,in.getIntOr("ViewDuration",1)),in.getIntOr("ViewColor",SPIRIT),in.getBooleanOr("ViewRunning",false),Math.clamp(in.getIntOr("ViewRate",1),1,2));}
    public static void bottleState(Level level,BlockPos pos,boolean present){var state=level.getBlockState(pos);if(state.hasProperty(BOTTLE)&&state.getValue(BOTTLE)!=present)level.setBlock(pos,state.setValue(BOTTLE,present),3);}
}
