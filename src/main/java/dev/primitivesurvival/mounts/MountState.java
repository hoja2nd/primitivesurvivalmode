package dev.primitivesurvival.mounts;

import dev.primitivesurvival.ModItems;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.*;

/** All progress belongs to the horse and survives save/load; unloaded time never counts. */
public final class MountState {
    private static final Identifier SPEED=Identifier.parse("primitive_survival:mount_specialty");
    private final AbstractHorse horse;
    public final SimpleContainer reins=new SimpleContainer(1){@Override public void setChanged(){super.setChanged();sync();}};
    private long captureUntil;
    private UUID rider;
    private int elapsed,required,loadGrace,rearTicks,nextRear;
    private double heading;
    private int turnSide=1;
    private boolean installed;
    private ItemStack boundBola=ItemStack.EMPTY;
    public MountState(AbstractHorse horse){this.horse=horse;}
    private void sync(){((MountAccess)horse).primitive$mountVisual(rider!=null?2:captured()?1:0,reins.getItem(0).is(ModItems.ROPE));}
    public boolean captured(){return captureUntil>horse.level().getGameTime()&&!horse.isTamed();}
    public boolean busy(){return captured()||rider!=null;}
    public boolean riding(){return rider!=null;}
    public boolean galloping(){return rider!=null&&!horse.isTamed()&&horse.isAlive()&&horse.getFirstPassenger() instanceof ServerPlayer p&&rider.equals(p.getUUID())&&p.isAlive();}
    public boolean allowsRider(Player player){return horse.isTamed()||captured()||rider!=null&&rider.equals(player.getUUID())&&loadGrace>0;}
    public int elapsed(){return elapsed;}
    public int required(){return required;}
    public ItemStack binding(){return boundBola.copy();}
    public boolean capture(){return capture(ItemStack.EMPTY);}
    public boolean capture(ItemStack bola){
        if(horse.level().isClientSide()||!horse.isAlive()||horse.isTamed()||horse.isBaby()||horse.isVehicle()||busy())return false;
        releaseBinding();
        boundBola=bola.is(Mounts.BOLA)?bola.copyWithCount(1):ItemStack.EMPTY;
        captureUntil=horse.level().getGameTime()+MountRules.get().capture();horse.getNavigation().stop();horse.setDeltaMovement(horse.getDeltaMovement().multiply(.1,1,.1));sync();return true;
    }
    public void begin(Player player){
        if(!captured()||horse.getFirstPassenger()!=player)return;
        releaseBinding();
        captureUntil=0;rider=player.getUUID();elapsed=0;required=horse.getRandom().nextInt(MountRules.get().maximum()-MountRules.get().minimum()+1)+MountRules.get().minimum();
        // Old saves may retain the three-second bola effect when mounting immediately.
        if(BolaBindings.active(horse)){
            var slow=horse.getEffect(net.minecraft.world.effect.MobEffects.SLOWNESS);
            if(slow!=null&&slow.getAmplifier()==1&&slow.getDuration()<=60)horse.removeEffect(net.minecraft.world.effect.MobEffects.SLOWNESS);
            horse.removeAttached(BolaBindings.UNTIL);
        }
        horse.setEating(false);horse.getNavigation().stop();
        heading=Math.toRadians(horse.getYRot()+90);
        turnSide=horse.getRandom().nextBoolean()?1:-1;
        nextRear=140;rearTicks=horse.getType()==EntityTypes.CAMEL?0:20;
        if(rearTicks>0){horse.clearStanding();horse.makeMad();}
        sync();
    }
    public void install(GoalSelector selector){
        if(installed)return;installed=true;selector.removeAllGoals(g->g instanceof RunAroundLikeCrazyGoal);
        selector.addGoal(0,new Goal(){
            {setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));}
            @Override public boolean canUse(){return busy();}
            @Override public boolean canContinueToUse(){return busy();}
            @Override public boolean requiresUpdateEveryTick(){return true;}
            @Override public void start(){horse.getNavigation().stop();}
            @Override public void tick(){
                if(!galloping()){horse.getMoveControl().setWait();horse.setZza(0);horse.setXxa(0);return;}
                drive();
            }
            @Override public void stop(){horse.getMoveControl().setWait();horse.setZza(0);horse.setXxa(0);horse.setSprinting(false);}
        });
    }
    private void drive(){
        // Never wait for an A* route or a safe destination. Native travel still resolves all collisions.
        horse.setEating(false);horse.setSprinting(true);
        if(horse.horizontalCollision){
            if(horse.onGround())horse.getJumpControl().jump();
            heading+=Math.toRadians(6*turnSide);
        }else heading+=Math.toRadians(.08*turnSide*Math.sin(elapsed*.04));
        double x=Math.cos(heading),z=Math.sin(heading);
        horse.getMoveControl().setWantedPosition(horse.getX()+x*4,horse.getY(),horse.getZ()+z*4,MountRules.get().buck());
        horse.getLookControl().setLookAt(horse.getX()+x*8,horse.getEyeY(),horse.getZ()+z*8);
    }
    /** Legacy route diagnostic; continuous taming movement does not consult a path. */
    public boolean safe(Path path){
        if(path==null||!path.canReach())return false;
        for(int i=0;i<path.getNodeCount();i++){
            var n=path.getNode(i);if(i>0&&Math.abs(n.y-path.getNode(i-1).y)>1)return false;
            var step=path.getEntityPosAtNode(horse,i);
            var center=BlockPos.containing(step.x,step.y-1,step.z);
            if(!horse.level().hasChunkAt(center)||!horse.level().getBlockState(center).isFaceSturdy(horse.level(),center,Direction.UP))return false;
            double half=horse.getBbWidth()/2.0;
            int minX=net.minecraft.util.Mth.floor(step.x-half+1e-5),maxX=net.minecraft.util.Mth.floor(step.x+half-1e-5);
            int minZ=net.minecraft.util.Mth.floor(step.z-half+1e-5),maxZ=net.minecraft.util.Mth.floor(step.z+half-1e-5);
            // Wide-mob nodes are the footprint's corner, not its center. The old3x3
            // guard rejected dry stairs because an unused neighboring column was lower/wet.
            for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++){
                // The horse straddles different ground heights while stepping up or down a slope.
                // Each neighboring column still needs dry support within one block of this node.
                boolean supported=false;
                for(int dy=0;dy>=-2;dy--){
                    var p=new BlockPos(x,n.y+dy,z);if(!horse.level().hasChunkAt(p))return false;
                    var ground=horse.level().getBlockState(p);
                    if(!ground.getFluidState().isEmpty()||!horse.level().getFluidState(p.above()).isEmpty())return false;
                    if(ground.isFaceSturdy(horse.level(),p,Direction.UP)){supported=true;break;}
                }
                if(!supported)return false;
            }
        }return true;
    }
    public void tick(){
        if(!captured()&&rider==null&&!boundBola.isEmpty())releaseBinding();
        if(horse instanceof net.minecraft.world.entity.animal.equine.AbstractChestedHorse old&&old.hasChest()){
            old.setChest(false);if(horse.level() instanceof ServerLevel world)horse.spawnAtLocation(world,new ItemStack(Items.CHEST));
        }
        var v=MountRules.get();var speed=horse.getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed!=null){double factor=horse.getType()==EntityTypes.HORSE?v.horse():horse.getType()==EntityTypes.DONKEY?v.donkey():horse.getType()==EntityTypes.MULE?v.mule():1;var old=speed.getModifier(SPEED);if(factor==1){if(old!=null)speed.removeModifier(SPEED);}else if(old==null||old.amount()!=factor-1){speed.removeModifier(SPEED);speed.addTransientModifier(new AttributeModifier(SPEED,factor-1,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));}}
        if(horse.isTamed()){if(busy())fail();sync();return;}
        if(rider!=null){
            var passenger=horse.getFirstPassenger();
            if(passenger==null&&loadGrace-->0)return;
            if(!(passenger instanceof ServerPlayer player)||!player.isAlive()||!rider.equals(player.getUUID())){fail();return;}
            if(rearTicks>0){if(--rearTicks==0)horse.clearStanding();}
            else if(elapsed>=nextRear&&horse.getType()!=EntityTypes.CAMEL&&horse.onGround()&&horse.getDeltaMovement().horizontalDistanceSqr()>.01){
                rearTicks=20;nextRear=elapsed+140;horse.clearStanding();horse.makeMad();
            }
            if(++elapsed>=required){horse.tameWithName(player);fail();horse.getNavigation().stop();horse.setDeltaMovement(0,horse.getDeltaMovement().y,0);horse.setEating(true);}
        }
        sync();
    }
    public void releaseBinding(){var item=boundBola;boundBola=ItemStack.EMPTY;if(!item.isEmpty()&&horse.level() instanceof ServerLevel world)horse.spawnAtLocation(world,item);}
    private void fail(){releaseBinding();horse.setSprinting(false);rider=null;captureUntil=0;elapsed=0;required=0;loadGrace=0;rearTicks=0;horse.clearStanding();horse.getNavigation().stop();horse.getMoveControl().setWait();horse.setZza(0);horse.setXxa(0);sync();}
    public void save(ValueOutput out){out.putLong("PrimitiveCaptureUntil",captureUntil);out.putInt("PrimitiveTameElapsed",elapsed);out.putInt("PrimitiveTameRequired",required);if(rider!=null)out.putString("PrimitiveTameRider",rider.toString());out.store("PrimitiveReins",ItemStack.OPTIONAL_CODEC,reins.getItem(0));out.store("PrimitiveBoundBola",ItemStack.OPTIONAL_CODEC,boundBola);
        out.putInt("PrimitiveRearTicks",rearTicks);out.putInt("PrimitiveNextRear",nextRear);out.putDouble("PrimitiveRunHeading",heading);out.putInt("PrimitiveTurnSide",turnSide);
        var cargo=((MountAccess)horse).primitive$cargo();var list=out.list("PrimitiveSaddleBags",net.minecraft.world.ItemStackWithSlot.CODEC);for(int i=0;i<cargo.getContainerSize();i++)if(!cargo.getItem(i).isEmpty())list.add(new net.minecraft.world.ItemStackWithSlot(i,cargo.getItem(i)));
    }
    public void load(ValueInput in){
        captureUntil=in.getLongOr("PrimitiveCaptureUntil",0);elapsed=Math.max(0,in.getIntOr("PrimitiveTameElapsed",0));required=Math.max(20,Math.min(2400,in.getIntOr("PrimitiveTameRequired",400)));
        boundBola=in.read("PrimitiveBoundBola",ItemStack.OPTIONAL_CODEC).filter(s->s.is(Mounts.BOLA)).map(s->s.copyWithCount(1)).orElse(ItemStack.EMPTY);
        try{String s=in.getStringOr("PrimitiveTameRider","");rider=s.isEmpty()?null:UUID.fromString(s);}catch(IllegalArgumentException e){rider=null;}
        rearTicks=rider==null?0:Math.clamp(in.getIntOr("PrimitiveRearTicks",0),0,20);
        nextRear=Math.clamp(in.getIntOr("PrimitiveNextRear",elapsed+140),elapsed,elapsed+140);
        if(rearTicks>0)horse.setStanding(rearTicks);
        heading=in.getDoubleOr("PrimitiveRunHeading",Math.toRadians(horse.getYRot()+90));
        if(!Double.isFinite(heading))heading=Math.toRadians(horse.getYRot()+90);
        turnSide=in.getIntOr("PrimitiveTurnSide",1)<0?-1:1;
        loadGrace=rider==null?0:20;var rope=in.read("PrimitiveReins",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);reins.setItem(0,rope.is(ModItems.ROPE)?rope.copyWithCount(1):ItemStack.EMPTY);sync();
        var cargo=((MountAccess)horse).primitive$cargo();for(var item:in.listOrEmpty("PrimitiveSaddleBags",net.minecraft.world.ItemStackWithSlot.CODEC))if(item.isValidInContainer(cargo.getContainerSize()))cargo.setItem(item.slot(),item.stack());
    }
}
